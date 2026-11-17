package br.com.pausa.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.pausa.PausaApplication
import br.com.pausa.core.*
import br.com.pausa.data.*
import br.com.pausa.anki.*
import android.net.Uri
import java.io.File
import java.util.UUID
import br.com.pausa.core.Profile
import br.com.pausa.core.FocusWindow
import br.com.pausa.monitor.MonitorRuntime
import br.com.pausa.monitor.PausaAccessibilityService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InstalledApp(val packageName: String, val label: String)

class PausaViewModel(application: Application) : AndroidViewModel(application) {
    private val graph = (application as PausaApplication).graph
    val hasBundledCorrection = graph.cascadeCorrection.hasBundledModel
    val course = graph.course
    val repository = graph.repository
    private val downloader = DeckDownloader()
    private var importJob: Job? = null
    val importStatus = MutableStateFlow(ImportStatus())
    val deckCards = MutableStateFlow<List<ImportedCardEntity>>(emptyList())
    private var importProfile: String? = null
    val mainLanguageSelection = graph.languagePreferences.selection
    fun selectMainLanguage(tag: String?) = graph.languagePreferences.select(tag)
    fun syncMainLanguage(language: MainLanguage) = viewModelScope.launch { repository.setMainLanguage(language) }

    val snapshot = repository.snapshot
    val monitor = MonitorRuntime.state
    val startupError = graph.startupError
    private val mutableApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps = mutableApps.asStateFlow()
    val permissionEnabled = MutableStateFlow(false)
    val busy = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)

    init { loadApps(); refresh() }

    private fun action(block: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try { block() }
            catch (error: Exception) {
                if (error is CancellationException) throw error
                message.value = when (error) {
                    is IllegalArgumentException, is IllegalStateException -> error.message ?: "Não foi possível concluir esta ação."
                    else -> "Não foi possível salvar. Tente novamente antes de sair desta tela."
                }
            } finally { busy.value = false }
        }
    }

    fun refresh() {
        val manager = getApplication<Application>().getSystemService(AccessibilityManager::class.java)
        permissionEnabled.value = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
            it.resolveInfo.serviceInfo.packageName == getApplication<Application>().packageName &&
                it.resolveInfo.serviceInfo.name == PausaAccessibilityService::class.java.name
        }
        viewModelScope.launch {
            try {
                repository.refresh()
                if (!permissionEnabled.value && snapshot.value?.current?.active == true) repository.setActive(false)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                message.value = "Não foi possível atualizar os dados locais."
            }
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            try {
                mutableApps.value = withContext(Dispatchers.IO) {
                    val context = getApplication<Application>()
                    val pm = context.packageManager
                    val protected = mutableSetOf(context.packageName, "com.android.systemui", "com.android.settings")
                    listOf(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                        Intent(Settings.ACTION_SETTINGS), Intent(Intent.ACTION_DIAL),
                    ).forEach { intent ->
                        pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).forEach { protected.add(it.activityInfo.packageName) }
                    }
                    pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                        .filter { it.activityInfo.packageName !in protected }
                        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
                        .distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                message.value = "Não foi possível listar os aplicativos. Volte e tente novamente."
            }
        }
    }

    fun saveLocalProfile(name: String, avatar: String) = action { repository.saveLocalProfile(name, avatar); message.value="Personalização salva neste aparelho." }
    fun setPreferences(goal: String, reduced: Boolean, listening: Boolean, speaking: Boolean) = action {
        repository.setPreferences(goal,reduced,listening,speaking); message.value="Preferências salvas neste aparelho."
    }
    fun completeOnboarding() = action { repository.completeOnboarding() }
    fun acceptDisclosure() = action { repository.acceptDisclosure() }
    fun switchProfile(profile: Profile) = action { repository.switchProfile(profile) }
    fun setMinutes(minutes: Int) = action { repository.setNormalMinutes(minutes) }
    fun toggleApp(app: InstalledApp) = action {
        check(app in apps.value) { "Aplicativo indisponível. Atualize a lista." }
        val selected = snapshot.value!!.current.selectedPackages.toMutableSet()
        if (!selected.add(app.packageName)) selected.remove(app.packageName)
        repository.setSelectedPackages(selected)
    }
    fun selectSuggestedApps() = action {
        val selected=snapshot.value!!.current.selectedPackages.toSet()+suggestedApps(apps.value).map {it.packageName}
        repository.setSelectedPackages(selected)
    }
    fun toggleControl() = action {
        val state = snapshot.value ?: return@action
        if (!state.current.active) {
            check(permissionEnabled.value && monitor.value.connected) { "Ative o serviço de acessibilidade do Acclivitas e volte para iniciar." }
            check(state.current.selectedPackages.all { pkg -> apps.value.any { it.packageName == pkg } }) {
                "Um aplicativo selecionado foi removido. Atualize a seleção."
            }
        }
        repository.setActive(!state.current.active)
    }
    fun startQuiz(originPackage: String? = null, countForBalance: Boolean? = null, onStarted: (String) -> Unit) = action {
        onStarted(repository.startQuiz(originPackage,countForBalance).id)
    }
    fun setFocus(window: FocusWindow) = action { repository.setFocus(window) }

    fun concludeQuiz(id: String, launch: (Intent) -> Unit) = action {
        if (!permissionEnabled.value || !monitor.value.connected) repository.setActive(false)
        val result = repository.claimReturn(id)
        result.packageName?.let { pkg ->
            val intent = getApplication<Application>().packageManager.getLaunchIntentForPackage(pkg)
            if (intent == null || intent.component?.packageName != pkg) {
                repository.recordReturnMessage(id, "O aplicativo de origem foi removido ou não pode ser aberto. O resultado continua disponível.")
                repository.recordMonitorEvent("Retorno indisponível: aplicativo de origem removido ou sem abertura.")
            } else try {
                launch(intent)
            } catch (_: android.content.ActivityNotFoundException) {
                repository.recordReturnMessage(id, "Não foi possível abrir o aplicativo de origem. O resultado continua disponível.")
                repository.recordMonitorEvent("Falha ao abrir o aplicativo de origem.")
            } catch (_: SecurityException) {
                repository.recordReturnMessage(id, "O Android impediu a abertura do aplicativo. O resultado continua disponível.")
                repository.recordMonitorEvent("Android impediu o retorno ao aplicativo de origem.")
            }
        }
    }
    fun startStudy(source: StudySource, origin: String? = null, countForBalance: Boolean = true, allowSpeaking: Boolean = true, onStarted: (String)->Unit, language:String?=null,courseId:String?=null) = action {
        onStarted(repository.startStudy(source,origin,countForBalance,allowSpeaking,language,courseId).id)
    }
    fun setEnglishCourse(courseId:String) = action {repository.setEnglishCourse(courseId)}
    fun recordHelp(attemptId:String,itemId:String) = action {repository.recordHelp(attemptId,itemId)}
    fun setLanguage(language:String) = action {repository.setCourseLanguage(language)}
    fun startApplication(taskId:String,onStarted:(String)->Unit) = action {onStarted(repository.startApplication(taskId).id)}
    fun saveApplication(id:String,response:String,modality:String,ratings:List<Int>,complete:Boolean,onSaved:()->Unit) = action {
        repository.saveApplication(id,response,modality,ratings,complete)
        message.value=if(complete) "Autoavaliação salva. Esta produção não concede bônus." else "Rascunho salvo neste aparelho."
        onSaved()
    }
    fun replaceListening(attemptId:String,itemId:String) = action {repository.replaceListening(attemptId,itemId)}
    fun replaceSpeech(attemptId: String, itemId: String) = action { repository.replaceSpeech(attemptId,itemId) }
    fun setExperience(themeMode: String, sounds: Boolean) = action { repository.setExperience(themeMode,sounds) }
    fun importLocalModel(uri: android.net.Uri) = action { message.value = graph.cascadeCorrection.import(uri) }

    fun submitAnswer(id: String, itemId: String, answer: StudyAnswer) = action { repository.submitAnswer(id,itemId,answer) }
    fun setLevel(level: String) = action { repository.setCourseLevel(level) }
    fun loadDeck(id: String) = action { deckCards.value=repository.deckCards(id) }
    fun setDeckMode(id: String, mode: EvaluationMode) = action { repository.setDeckMode(id,mode) }
    fun setCardAnswers(deck: String, card: String, variants: List<String>) = action {
        repository.setCardAnswers(deck,card,variants);deckCards.value=repository.deckCards(deck)
    }
    private fun beginImport(block: suspend ()->ImportPreview) {
        cancelImport()
        importProfile=snapshot.value?.current?.profile
        importStatus.value=ImportStatus(running=true,stage="Preparando baralho")
        importJob=viewModelScope.launch {
            try {
                val preview=block()
                importStatus.value=ImportStatus(preview=preview,stage="Confira o baralho")
            } catch(e: Exception) {
                if(e is CancellationException) throw e
                importStatus.value=ImportStatus(error=e.message?.take(250) ?: "Não foi possível preparar o baralho.")
            }
        }
    }
    private fun updateImport(stage: String, bytes: Long, total: Long?) {
        val old=importStatus.value
        if(old.stage!=stage || bytes-old.bytes>=256*1024 || bytes==total) importStatus.value=old.copy(stage=stage,bytes=bytes,total=total)
    }
    fun importFile(uri: Uri) = beginImport {
        withContext(Dispatchers.IO) {
            val resolver=getApplication<Application>().contentResolver
            val filename=runCatching {resolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use {
                if(it.moveToFirst()) it.getString(0) else null
            }}.getOrNull() ?: uri.lastPathSegment ?: "baralho.apkg"
            require(filename.endsWith(".apkg",true)) { "Selecione um arquivo .apkg. Coleções .colpkg não são suportadas." }
            val input=checkNotNull(resolver.openInputStream(uri)) { "Não foi possível abrir o arquivo." }
            val operation=currentCoroutineContext()
            ApkgImporter(getApplication<Application>().cacheDir).prepare(input,filename) { n,total -> if(operation.isActive) updateImport("Analisando arquivo",n,total) }
        }
    }
    fun downloadDeck(url: String, userAgent: String, cookie: String?) = beginImport {
        val file=File(getApplication<Application>().cacheDir,"anki-download-${UUID.randomUUID()}.apkg")
        try {
            val operation=currentCoroutineContext()
            downloader.download(url,file,userAgent,cookie) { n,total -> if(operation.isActive) updateImport("Baixando do AnkiWeb",n,total) }
            ApkgImporter(getApplication<Application>().cacheDir).prepare(file.inputStream(),"baralho.apkg") { n,total -> if(operation.isActive) updateImport("Analisando arquivo",n,total) }
        } finally { file.delete() }
    }
    fun cancelImport() {
        downloader.cancel();importJob?.cancel();importJob=null
        importStatus.value.preview?.close()
        importStatus.value=ImportStatus()
    }
    fun confirmImport(mode: EvaluationMode, answerField: String?, frontField: String?) = action {
        val preview=checkNotNull(importStatus.value.preview) { "Reabra o arquivo para importar." }
        check(importProfile==snapshot.value?.current?.profile) { "O modo de tempo mudou. Reabra a importação." }
        val prepared=withContext(Dispatchers.IO) {preview.items(mode,answerField,frontField)}
        val profile=requireNotNull(importProfile)
        try { withContext(Dispatchers.IO+NonCancellable) {
            val parent=File(getApplication<Application>().filesDir,"anki/$profile/${preview.sourceKey}/${UUID.randomUUID()}")
            check(parent.mkdirs())
            var published=false
            try {
                preview.media.values.forEach { check(it.renameTo(File(parent,it.name))) { "Não foi possível salvar as mídias." } }
                val prefix=parent.relativeTo(getApplication<Application>().filesDir).invariantSeparatorsPath
                val items=prepared.map { item -> item.copy(media=item.media.map { it.copy(path="$prefix/${it.path}") }) }
                repository.installDeck(preview.name,preview.sourceKey,mode,items,profile)
                published=true
            } finally { if(!published) parent.deleteRecursively();preview.close() }
        } } catch(error: Exception) {
            importStatus.value=ImportStatus(error="A importação não foi concluída. Reabra o arquivo para tentar novamente.")
            throw error
        }
        importStatus.value=ImportStatus(stage="Baralho importado")
        message.value="Baralho importado. Você pode estudar sem conexão."
    }
    override fun onCleared() { cancelImport();super.onCleared() }
    fun answer(id: String, questionId: String, option: Int) = action { repository.answer(id, questionId, option) }
    fun resetDemo() = action { repository.resetDemo() }
    fun clearData() = action {
        cancelImport();repository.clearData()
        withContext(Dispatchers.IO) { java.io.File(getApplication<Application>().filesDir,"anki").deleteRecursively() }
    }
}

data class ImportStatus(val running: Boolean = false, val stage: String = "", val bytes: Long = 0,
    val total: Long? = null, val preview: ImportPreview? = null, val error: String? = null)
