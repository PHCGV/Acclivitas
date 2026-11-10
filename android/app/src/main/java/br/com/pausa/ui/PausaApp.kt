package br.com.pausa.ui

import android.content.Intent
import android.app.TimePickerDialog
import androidx.core.net.toUri
import androidx.compose.ui.res.stringResource
import br.com.pausa.R
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.pausa.core.*
import br.com.pausa.core.Profile
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.FocusWindow
import br.com.pausa.RestrictionRequest
import java.time.LocalDateTime
import java.time.LocalDate
import kotlinx.coroutines.delay
import br.com.pausa.data.*
import br.com.pausa.monitor.MonitorStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.StateFlow

fun formatTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) + 999) / 1000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun PausaApp(model: PausaViewModel, quizRequests: StateFlow<Int>, restrictionRequests: StateFlow<RestrictionRequest?>) {
    val snapshot by model.snapshot.collectAsStateWithLifecycle()
    val monitor by model.monitor.collectAsStateWithLifecycle()
    val apps by model.apps.collectAsStateWithLifecycle()
    val enabled by model.permissionEnabled.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val startupError by model.startupError.collectAsStateWithLifecycle()
    val importStatus by model.importStatus.collectAsStateWithLifecycle()
    val deckCards by model.deckCards.collectAsStateWithLifecycle()
    val request by quizRequests.collectAsStateWithLifecycle()
    val restriction by restrictionRequests.collectAsStateWithLifecycle()
    var deckId by rememberSaveable { mutableStateOf<String?>(null) }
    var appsReturn by rememberSaveable { mutableStateOf("settings") }
    var screen by rememberSaveable { mutableStateOf("home") }
    var pendingStudy by rememberSaveable {mutableStateOf<String?>(null)}
    var pendingLanguage by rememberSaveable {mutableStateOf("en")}
    var pendingCourse by rememberSaveable {mutableStateOf(br.com.pausa.core.StudyCourse.ENGLISH.id)}
    var applicationId by rememberSaveable {mutableStateOf<String?>(null)}
    var pendingOrigin by rememberSaveable {mutableStateOf<String?>(null)}
    var attemptId by rememberSaveable { mutableStateOf<String?>(null) }
    var originPackage by rememberSaveable { mutableStateOf<String?>(null) }
    var handledRestriction by rememberSaveable { mutableStateOf<String?>(null) }
    var accessHelp by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000) } }
    var disclosure by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(screen) { snackbar.currentSnackbarData?.dismiss() }

    fun openQuiz(origin:String?=null) {pendingStudy="legacy";pendingOrigin=origin;pendingLanguage="en"}
    fun openStudy(source: StudySource, origin: String? = null) {
        if(origin!=null) {
            val state=snapshot ?: return
            model.startStudy(source,origin,countForBalance=true,
                allowSpeaking=state.settings.offerSpeaking && microphoneGranted(context) && localSpeechAvailable(context),
                onStarted={id->attemptId=id;screen="quiz"},language=state.language,courseId=state.courseId)
            return
        }
        pendingStudy=when(source) {is StudySource.Lesson->"lesson:${source.id}";is StudySource.Deck->"deck:${source.id}";StudySource.Review->"review"}
        pendingOrigin=origin
        pendingLanguage=snapshot?.language ?: "en"
        pendingCourse=snapshot?.courseId ?: br.com.pausa.core.StudyCourse.ENGLISH.id
    }
    fun nextStudy() {
        val state=snapshot ?: return
        val lesson=model.course.next(state.courseState.level,state.completions.map {it.lessonId}.toSet(),state.language,state.courseId)
        openStudy(lesson?.let {StudySource.Lesson(it.id)} ?: StudySource.Review)
    }
    fun returnHome() { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    fun openAccess() {
        if (snapshot?.settings?.disclosureAccepted != true) disclosure = true
        else context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    LaunchedEffect(importStatus.running,importStatus.preview) {
        if(importStatus.running || importStatus.preview!=null) screen="import"
    }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); model.message.value = null }
    }
    LaunchedEffect(restriction, snapshot != null) {
        val pending = restriction
        if (pending != null && snapshot != null && handledRestriction != pending.id) {
            handledRestriction = pending.id
            originPackage = pending.origin
            screen = "restriction"
        }
    }
    LaunchedEffect(request, snapshot != null) { if (request > 0 && snapshot != null) nextStudy() }
    LaunchedEffect(snapshot?.current?.generation) {
        val state = snapshot
        if (attemptId != null && state != null && state.attempts.none {
            it.id == attemptId && (it.completedAt != null || it.generation == state.current.generation)
        }) {
            attemptId = null; screen = "home"
        }
    }
    LaunchedEffect(snapshot?.settings?.onboardingCompleted) {
        if (snapshot?.settings?.onboardingCompleted == false && restriction == null && request == 0 && screen == "home") screen = "onboarding"
    }
    BackHandler(screen !in listOf("home", "learn", "profile", "decks")) {
        when(screen) {
            "restriction" -> returnHome()
            "import" -> if(!busy) { model.cancelImport();screen="decks" }
            "deck", "browser" -> screen="decks"
            "apps" -> screen=appsReturn
            "quiz" -> screen="learn"
            "identity", "preferences", "goals", "privacy", "history", "appearance", "settings" -> screen="profile"
            else -> screen="home"
        }
    }

    AcclivitasTheme(snapshot?.settings?.reduceMotion ?: false,snapshot?.settings?.themeMode ?: "SYSTEM",snapshot?.settings?.soundEffects ?: true) {
        val sounds=LocalUiSounds.current
        val immersive=screen in listOf("onboarding","learn","quiz","restriction") && snapshot!=null
        val darkSurface=MaterialTheme.colorScheme.surface.luminance()<.5f
        SideEffect {
            (context as? android.app.Activity)?.let {activity->
                androidx.core.view.WindowCompat.getInsetsController(activity.window,activity.window.decorView).isAppearanceLightStatusBars=!immersive && !darkSurface
            }
        }
        Scaffold(
            containerColor = if(immersive) BrandBlue else Paper,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                if(!immersive) FlowRow(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Liva(LivaExpression.IDENTITY, Modifier.size(30.dp), animate = false)
                        Text("Acclivitas", fontFamily = DisplayFont, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            bottomBar = {
                if (screen !in listOf("quiz", "restriction", "import", "browser", "chooser", "onboarding", "application")) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    listOf("home" to "Hoje", "learn" to "Idiomas", "decks" to "Baralhos", "profile" to "Perfil").forEachIndexed { index, (key, label) ->
                        NavigationBarItem(selected = screen == key || (key == "profile" && screen in listOf("settings", "apps", "diagnostics", "preferences", "identity", "goals", "privacy", "history", "appearance")),
                            onClick = { sounds?.play(UiSound.CLICK);originPackage=null;screen = key }, icon = { NavIcon(index) }, label = { Text(label) })
                    }
                } else Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(MaterialTheme.colorScheme.surface))
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).imePadding()) {
                val state = snapshot
                when {
                    startupError != null -> Page { Text(startupError!!); Text("Os dados não foram apagados.", color = Muted) }
                    state == null -> if(LocalReducedMotion.current) Text("Preparando seus estudos…",Modifier.align(Alignment.Center)) else CircularProgressIndicator(Modifier.align(Alignment.Center))
                    screen == "onboarding" -> WelcomeScreen(state,busy,model::setLevel,
                        {model.completeOnboarding();screen="learn"},{model.completeOnboarding();screen="wizard"},onEnglishCourse=model::setEnglishCourse,onLanguage=model::setLanguage)
                    screen in listOf("profile","identity","preferences","goals","privacy","history","appearance") -> ProfileScreen(
                        screen,state,model.course,busy,{screen=it},model::saveLocalProfile,model::setPreferences,model::setLevel,model::setExperience,
                        {confirm="clear"},{id->attemptId=id;screen="quiz"},onEnglishCourse=model::setEnglishCourse,onLanguage=model::setLanguage,onProduction={id->applicationId=id;screen="application"})
                    screen == "restriction" -> RestrictionScreen(state, originPackage, now, busy,eventKey=handledRestriction.orEmpty(),
                        onQuiz = { val next=model.course.next(state.courseState.level,state.completions.map {it.lessonId}.toSet(),state.language,state.courseId);openStudy(next?.let {StudySource.Lesson(it.id)} ?: StudySource.Review,originPackage) },
                        onReview={openStudy(StudySource.Review,originPackage)},onDecks={screen="decks"},onHome = ::returnHome, onSettings = { screen = "settings" })
                    screen == "quiz" -> {
                        val attempt = state.attempts.firstOrNull { it.id == attemptId }
                        if (attempt == null) Page {
                            Text("Esta lição terminou ou foi reiniciada.")
                            Button(onClick = { nextStudy() }, enabled = !busy) { Text("Iniciar outra lição") }
                        } else if(attempt.source!="LEGACY") StudyScreen(attempt,busy,
                            onAnswer={id,answer->model.submitAnswer(attempt.id,id,answer)},settings=state.settings,onReplaceSpeech={model.replaceSpeech(attempt.id,it)},onReplaceListening={model.replaceListening(attempt.id,it)},onHelp={model.recordHelp(attempt.id,it)},focusActive=state.focus.window().endsAt(now)!=null,onDone={screen="home"},
                            onConclude={model.concludeQuiz(attempt.id) {context.startActivity(it)}},onRetry={originPackage=attempt.originPackage;screen="chooser"})
                        else QuizScreen(attempt, model.repository.bank, busy,
                            onAnswer = { question, option -> model.answer(attempt.id, question, option) },
                            onRetry = { openQuiz(attempt.originPackage) }, onDone = { screen = "home" },
                            onConclude = { model.concludeQuiz(attempt.id) { context.startActivity(it) } })
                    }
                    screen == "chooser" -> StudyChooser(state,model.course,busy,{openStudy(it,originPackage)},{screen="decks"})
                    screen == "decks" -> DeckLibrary(state,{model.importFile(it);screen="import"},{screen="browser"},{deckId=it;model.loadDeck(it);screen="deck"})
                    screen == "browser" -> AnkiBrowser {url,ua,cookie->model.downloadDeck(url,ua,cookie);screen="import"}
                    screen == "import" -> ImportScreen(importStatus,busy,model::confirmImport,{model.cancelImport();screen="decks"}, {
                        context.startActivity(Intent(Intent.ACTION_VIEW,"https://ankiweb.net/shared/decks".toUri()))
                    })
                    screen == "deck" -> {
                        val deck=state.decks.firstOrNull {it.id==deckId}
                        if(deck==null) Page {Text("Baralho indisponível neste modo.")} else DeckScreen(deck,deckCards,state,busy,
                            {model.setDeckMode(deck.id,it)},{openStudy(StudySource.Deck(deck.id),originPackage)},
                            {card,variants->model.setCardAnswers(deck.id,card,variants)})
                    }
                    screen == "wizard" -> ActivationWizard(state,monitor,enabled,busy,
                        {appsReturn="wizard";model.loadApps();screen="apps"},::openAccess,{accessHelp=true},model::toggleControl,{screen="learn"},model::refresh)
                    screen == "apps" -> AppPicker(state.current, apps, busy, model::toggleApp,model::selectSuggestedApps) { screen = appsReturn }
                    screen == "diagnostics" -> Diagnostics(state, monitor)
                    screen == "settings" -> SettingsScreen(state, monitor, enabled, busy,
                        onProfile = model::switchProfile, onMinutes = model::setMinutes,
                        onAccess = ::openAccess, onApps = { appsReturn="settings";model.loadApps(); screen = "apps" },
                        onToggle = model::toggleControl, onReset = { confirm = "demo" },
                        onClear = { confirm = "clear" }, onDiagnostics = { screen = "diagnostics" },
                        onFocus = model::setFocus, onHelp = { accessHelp = true },onWizard={screen="wizard"},onAppearance={screen="appearance"})
                    screen == "application" -> {
                        val record=state.applications.firstOrNull {it.id==applicationId}
                        if(record==null) Page {Text("Produção indisponível neste modo.");TextButton(onClick={screen="learn"}) {Text("Voltar à trilha")}}
                        else ApplicationScreen(record,busy,state.settings,{response,modality,ratings,complete ->
                            model.saveApplication(record.id,response,modality,ratings,complete) {screen="learn"}
                        },{screen="learn"})
                    }
                    screen == "learn" -> CourseScreen(state,model.course,busy,model::setLevel,{openStudy(it)}, {id->attemptId=id;screen="quiz"},
                        onEnglishCourse=model::setEnglishCourse,onLanguage=model::setLanguage,
                        onApplication={task->model.startApplication(task) {id->applicationId=id;screen="application"}},
                        onProduction={id->applicationId=id;screen="application"})
                    else -> HomeScreen(state, monitor, enabled, busy, apps, now,
                        onQuiz = { nextStudy() }, onSettings = { screen = "wizard" },
                        onControl={screen="settings"},course=model.course,onReview={openStudy(StudySource.Review)},onHistory={screen="history"},
                        onApps = { appsReturn="settings";model.loadApps(); screen = "apps" }, onToggle = model::toggleControl)
                }
            }
        }
        pendingStudy?.let { pending -> snapshot?.let {state ->
            SessionStartDialog(pending,state,busy,{pendingStudy=null}) {count,speaking ->
                val origin=pendingOrigin
                pendingStudy=null
                val started:(String)->Unit={id->attemptId=id;screen="quiz"}
                when {
                    pending=="legacy" -> model.startQuiz(origin,count,started)
                    pending.startsWith("lesson:") -> model.startStudy(StudySource.Lesson(pending.removePrefix("lesson:")),origin,count,speaking,started,language=pendingLanguage,courseId=pendingCourse)
                    pending.startsWith("deck:") -> model.startStudy(StudySource.Deck(pending.removePrefix("deck:")),origin,count,speaking,started)
                    else -> model.startStudy(StudySource.Review,origin,count,speaking,started,language=pendingLanguage,courseId=pendingCourse)
                }
            }
        } }
        if (accessHelp) AlertDialog(
            onDismissRequest = { accessHelp = false }, title = { Text("Não consigo ativar o acesso") },
            text = { Text("Se o Android mostrar ‘configuração restrita’, abra as informações do Acclivitas, toque no menu ⋮ e em ‘Permitir configurações restritas’, quando essa opção estiver disponível. Depois volte ao acesso de acessibilidade e ative o Acclivitas.\n\nApós reiniciar o celular ou o processo, toque em Iniciar controle para retomar.") },
            confirmButton = { TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
                accessHelp = false
            }) { Text("Informações do Acclivitas") } },
            dismissButton = { TextButton(onClick = { accessHelp = false }) { Text("Fechar") } },
        )
        if (disclosure) AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text("Como o Acclivitas usa este acesso") },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("O serviço de acessibilidade identifica qual aplicativo está aberto para medir o tempo dos apps que você escolher e abrir a tela de restrição quando o saldo terminar ou durante seu horário de foco.")
                Text("O Acclivitas não solicita o conteúdo das telas: não lê mensagens, senhas, textos ou publicações. Saldo, seleção e respostas ficam neste celular. A busca e o download conectam-se ao AnkiWeb; os cards importados funcionam offline.")
                Text("Você pode pausar o controle no Acclivitas ou desativar o serviço nas configurações do Android. O serviço não impede desinstalação.")
                Text("Ao continuar, você aceita esse uso e será levado às configurações para ativar o serviço manualmente.")
            } },
            confirmButton = { TextButton(onClick = {
                model.acceptDisclosure(); disclosure = false
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }, enabled = !busy) { Text("Aceitar e abrir configurações") } },
            dismissButton = { TextButton(onClick = { disclosure = false }) { Text("Agora não") } },
        )
        confirm?.let { kind -> AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (kind == "demo") "Reiniciar demonstração?" else "Apagar os dados locais?") },
            text = { Text(if (kind == "demo") "O saldo de demonstração volta a 60 segundos e suas lições são apagadas. O modo Normal, os baralhos e a personalização permanecem iguais."
                else "As seleções, os saldos e as lições dos dois modos, os baralhos e a personalização serão apagados. O controle será pausado.") },
            confirmButton = { TextButton(onClick = {
                if (kind == "demo") model.resetDemo() else model.clearData()
                if(kind=="clear") {screen="onboarding";originPackage=null}
                attemptId = null; confirm = null
            }) { Text(if (kind == "demo") "Reiniciar" else "Apagar dados") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancelar") } },
        ) }
    }
}

@Composable internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp), content = content)
}

@Composable internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable internal fun Eyebrow(text: String, color: Color = Muted) {
    Text(text.uppercase(Locale.forLanguageTag("pt-BR")), color = color, fontSize = 14.sp,
        letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
}

@Composable private fun NavIcon(index: Int) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(23.dp)) {
        val w = size.width; val h = size.height; val stroke = Stroke(2.dp.toPx())
        when (index) {
            0 -> { drawCircle(color, radius = w * .4f, style = stroke)
                drawLine(color, Offset(w / 2, h * .24f), Offset(w / 2, h / 2), 2.dp.toPx())
                drawLine(color, Offset(w / 2, h / 2), Offset(w * .7f, h * .6f), 2.dp.toPx()) }
            1 -> { drawRect(color, Offset(w * .12f, h * .15f), Size(w * .76f, h * .7f), style = stroke)
                drawLine(color, Offset(w / 2, h * .15f), Offset(w / 2, h * .85f), 2.dp.toPx()) }
            2 -> { drawRect(color,Offset(w*.1f,h*.28f),Size(w*.7f,h*.62f),style=stroke)
                drawRect(color,Offset(w*.25f,h*.1f),Size(w*.65f,h*.62f),style=stroke) }
            else -> {
                drawCircle(color, w*.17f, Offset(w/2,h*.25f),style=stroke)
                drawArc(color,180f,180f,false,Offset(w*.15f,h*.5f),Size(w*.7f,h*.65f),style=stroke)
            }
        }
    }
}

@Composable private fun HomeScreen(
    state: StudySnapshot, monitor: MonitorStatus, enabled: Boolean, busy: Boolean, apps: List<InstalledApp>,
    now: LocalDateTime, onQuiz: () -> Unit, onSettings: () -> Unit, onApps: () -> Unit, onToggle: () -> Unit,
    onControl: ()->Unit, course: CourseBank, onReview: ()->Unit, onHistory: ()->Unit,
) = Page {
    val row=state.current
    val sounds=LocalUiSounds.current
    val demo=row.profile==Profile.DEMO.name
    val focusEnd=state.focus.window().endsAt(now)
    val next=course.next(state.courseState.level,state.completions.map {it.lessonId}.toSet(),state.language,state.courseId)
    val activeIds=course.units.filter {it.courseId==state.courseId}.flatMap {it.items}.map {it.id}.toSet()
    val due=state.progress.count {it.questionId in activeIds && it.due?.let {d->d<=now.toLocalDate().toString()}==true}
    val stats=practiceStats(state.attempts,state.completions,now.toLocalDate())
    Text(state.settings.displayName.takeIf {it.isNotBlank()}?.let {"Olá, $it"} ?: "Seu espaço para aprender",color=Muted)
    Text("Um pouco hoje.\nMais caminho amanhã.",style=MaterialTheme.typography.headlineLarge)
    Surface(color=BrandBlue,shape=RoundedCornerShape(28.dp),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("TEMPO PARA SUAS REDES",Modifier.weight(1f),color=Color.White,style=MaterialTheme.typography.labelMedium)
                androidx.compose.material3.IconButton(onClick={sounds?.play(UiSound.CLICK);onControl()},modifier=Modifier.semantics {contentDescription="Configurações do controle"}) {
                    Text("⚙",color=Color.White,fontSize=28.sp)
                }
            }
            Text(formatTime(row.remainingMs),color=Color.White,fontFamily=DisplayFont,fontSize=50.sp,fontWeight=FontWeight.Bold)
            Surface(color=Color.White,shape=RoundedCornerShape(10.dp)) {
                Text(when {!enabled->"○ Acesso desativado";!monitor.connected->"… Aguardando conexão";!row.active->"Ⅱ Controle pausado";else->"✓ Controle ativo"},Modifier.padding(10.dp),color=Color(0xFF195F99),style=MaterialTheme.typography.bodySmall)
            }
            LinearProgressIndicator(progress={(row.remainingMs.toFloat()/(row.baseMs+row.rewardCount*if(demo) 30_000L else 300_000L).coerceAtLeast(1L)).coerceIn(0f,1f)},
                modifier=Modifier.fillMaxWidth(),color=Color.White,trackColor=Color.White.copy(alpha=.25f))
            if(focusEnd!=null && row.active) Text("Ⅱ Foco até ${timeLabel(state.focus.endMinute)} · seu saldo fica preservado.",color=Color.White)
            Text(if(demo) "Demonstração · tempo acelerado" else "Normal · cota diária",color=Color.White)
            HorizontalDivider(color=Color.White.copy(alpha=.4f))
            Text(row.selectedPackages.joinToString(" e ") {pkg->apps.find {it.packageName==pkg}?.label ?: pkg}.ifBlank {"Nenhum aplicativo selecionado"},color=Color.White)
            if(row.selectedPackages.isNotEmpty()) Text("Saldo compartilhado",color=Color.White,style=MaterialTheme.typography.bodySmall)
        }
    }
    if(!enabled || !monitor.connected || !state.settings.disclosureAccepted) {
        OutlinedButton(onClick=onSettings,modifier=Modifier.fillMaxWidth()) {Text("Configurar o Acclivitas")}
    } else OutlinedButton(onClick=onToggle,enabled=!busy && row.selectedPackages.isNotEmpty(),modifier=Modifier.fillMaxWidth()) {
        Text(if(row.active) "Pausar controle" else "Iniciar controle")
    }
    Surface(color=BlueSoft,shape=RoundedCornerShape(26.dp),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("Sua próxima lição",MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(next?.unit?.title ?: "Seu aprendizado continua.",style=MaterialTheme.typography.titleLarge)
                    Text(next?.let {"${it.unit.level} · ${it.title}"} ?: "Nível concluído · hora de revisar",color=Muted)
                }
                Liva(when {focusEnd!=null || row.active.not() && enabled -> LivaExpression.FOCUS
                    enabled && !monitor.connected -> LivaExpression.THINK
                    !enabled -> LivaExpression.WAVE
                    else -> LivaExpression.GUIDE},Modifier.size(90.dp),eventKey="home:${enabled}:${monitor.connected}:${row.active}:${focusEnd!=null}")
            }
            Button(onClick=onQuiz,enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {Text(if(next==null) "Revisar ${StudyLanguage.from(state.language).label.lowercase()}" else "Continuar lição")}
            Text(if(row.rewardCount<6) "Sessão elegível: cinco atividades e pelo menos quatro resultados positivos podem liberar ${if(demo) "30 s" else "5 min"}." else "Os seis bônus já foram usados. Você pode continuar estudando.",color=Muted)
        }
    }
    ProfileLink("$due revisões para hoje","Retome o que você já encontrou.",onReview)
    ProfileLink("Histórico e explicações","Releia respostas e acompanhe seu aprendizado.",onHistory)
    Panel {
        Eyebrow("Aprendizagem",Blue)
        val stages=course.lessons(state.courseState.level,state.language,state.courseId)
        Text("${StudyLanguage.from(state.language).label} · ${stages.count {stage->state.completions.any {it.lessonId==stage.id}}}/${stages.size} etapas em ${state.courseState.level}")
        Text("${stats.daysThisWeek} dias de prática nesta semana",color=Muted)
        HorizontalDivider()
        Text("${formatTime(stats.earnedTodayMs)} conquistados hoje · ${row.rewardCount}/6 bônus")
        Text("O progresso no curso é separado do saldo e não representa certificação.",color=Muted)
    }
    if(state.focus.enabled) Text("Foco diário: ${timeLabel(state.focus.startMinute)}–${timeLabel(state.focus.endMinute)} · horário do aparelho",color=Muted)
    TextButton(onClick=onApps) {Text("Escolher aplicativos")}
    monitor.error?.let {Text(it,color=ErrorInk)}
}

@Composable private fun SettingsScreen(
    state: StudySnapshot, monitor: MonitorStatus, enabled: Boolean, busy: Boolean,
    onProfile: (Profile) -> Unit, onMinutes: (Int) -> Unit, onAccess: () -> Unit, onApps: () -> Unit,
    onToggle: () -> Unit, onReset: () -> Unit, onClear: () -> Unit, onDiagnostics: () -> Unit,
    onFocus: (FocusWindow) -> Unit, onHelp: () -> Unit, onWizard: ()->Unit,onAppearance: ()->Unit,
) = Page {
    val row = state.current
    Text("Configurações", style = MaterialTheme.typography.headlineLarge)
    OutlinedButton(onClick=onAppearance) {Text("Aparência e sons")}
    OutlinedButton(onClick=onWizard) { Text("Configuração guiada") }
    Panel {
        Text("Modo de controle de tempo", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Profile.entries.forEach { profile ->
                FilterChip(selected = row.profile == profile.name, onClick = { onProfile(profile) }, enabled = !busy,
                    label = { Text(if (profile == Profile.DEMO) "Demonstração" else "Normal") })
            }
        }
        Text(if (row.profile == "DEMO") "60 segundos iniciais. Cada aprovação libera 30 segundos, até 6 bônus."
            else "Cota diária compartilhada. Cada aprovação libera 5 minutos, até 6 bônus.", color = Muted)
        if (row.profile == "NORMAL") {
            val editable = !row.active && row.consumedMs == 0L && row.rewardCount == 0
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(30, 60).forEach { minutes -> FilterChip(selected = row.baseMs == minutes * 60_000L,
                    onClick = { onMinutes(minutes) }, enabled = !busy && editable, label = { Text("$minutes minutos") }) }
            }
            if (!editable) Text("A cota já está em uso. Ela poderá ser alterada no próximo dia, com o controle pausado.", fontSize = 14.sp, color = Muted)
        }
    }
    Panel {
        Text("Acesso do Android", fontWeight = FontWeight.Bold)
        Text(accessStatus(enabled, monitor.connected, row.active),
            color = if (enabled && monitor.connected) Teal else Muted)
        OutlinedButton(onClick = onAccess, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Abrir acesso de acessibilidade") }
        Text("O acesso é ativado manualmente e pode ser revogado a qualquer momento.", fontSize = 14.sp, color = Muted)
        TextButton(onClick = onHelp) { Text("Não consigo ativar o acesso") }
        Text("Após reiniciar o celular ou o processo, toque em Iniciar controle para retomar.", fontSize = 14.sp, color = Muted)
    }
    Panel {
        Text("${row.selectedPackages.size} aplicativo(s) escolhido(s)", fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onApps, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Escolher aplicativos") }
        Button(onClick = onToggle, enabled = !busy && (row.active || (enabled && monitor.connected && row.selectedPackages.isNotEmpty())),
            modifier = Modifier.fillMaxWidth()) { Text(if (row.active) "Pausar controle" else "Iniciar controle") }
    }
    FocusEditor(state.focus, busy, onFocus)
    if (row.profile == "DEMO") OutlinedButton(onClick = onReset, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Reiniciar demonstração") }
    TextButton(onClick = onDiagnostics) { Text("Ver diagnóstico e eventos") }
    TextButton(onClick = onClear, enabled = !busy) { Text("Apagar meus dados locais", color = MaterialTheme.colorScheme.error) }
    Text("Protótipo 0.5.0 • progresso e saldo neste aparelho\nO controle pode ser desativado e não impede desinstalação.", fontSize = 14.sp, color = Muted)
}

@Composable internal fun AppPicker(row: BudgetEntity, apps: List<InstalledApp>, busy: Boolean, onToggle: (InstalledApp) -> Unit,onSuggest:()->Unit, onDone: () -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Escolha seus aplicativos", style = MaterialTheme.typography.titleLarge)
        Text("O saldo será compartilhado. Alterar a seleção pausa o controle.", color = Muted)
        OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Buscar aplicativo") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val filtered=apps.filter {it.label.contains(search,true)}
            val suggestions=suggestedApps(filtered)
            if(suggestions.isNotEmpty()) {
                item {Text("Redes sugeridas",style=MaterialTheme.typography.titleMedium)}
                if(search.isBlank()) item {OutlinedButton(onClick=onSuggest,enabled=!busy) {Text("Selecionar redes sugeridas")}}
            }
            if(filtered.isEmpty()) item {Text("Nenhum aplicativo encontrado. Abra esta tela novamente após instalar um aplicativo.",color=Muted)}
            items(suggestions,key={it.packageName}) {app->AppSelectionRow(app,app.packageName in row.selectedPackages,busy,onToggle)}
            val others=filtered.filter {it.packageName !in suggestedSocialPackages}
            if(others.isNotEmpty()) item {Text("Outros aplicativos",style=MaterialTheme.typography.titleMedium)}
            items(others,key={it.packageName}) {app->AppSelectionRow(app,app.packageName in row.selectedPackages,busy,onToggle)}
        }
        Button(onClick = onDone, enabled = !busy, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Text("Concluir • ${row.selectedPackages.size} selecionado(s)")
        }
    }
}

@Composable private fun AppSelectionRow(app:InstalledApp,selected:Boolean,busy:Boolean,onToggle:(InstalledApp)->Unit) {
    val sounds=LocalUiSounds.current
    Row(Modifier.fillMaxWidth().toggleable(selected,enabled=!busy,role=Role.Checkbox,onValueChange={sounds?.play(UiSound.CLICK);onToggle(app)}).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        InstalledAppIcon(app)
        Text(app.label,Modifier.weight(1f).padding(horizontal=12.dp),fontWeight=FontWeight.SemiBold)
        Checkbox(checked=selected,onCheckedChange=null,enabled=!busy)
    }
}

@Composable private fun QuizScreen(
    attempt: AttemptEntity, bank: QuestionBank, busy: Boolean,
    onAnswer: (String, Int) -> Unit, onRetry: () -> Unit, onDone: () -> Unit, onConclude: () -> Unit,
) {
    val questions = remember(attempt.id) { bank.resolve(attempt.questionIds) }
    var index by rememberSaveable(attempt.id) { mutableIntStateOf(attempt.answers.size.coerceAtMost(4)) }
    var selected by rememberSaveable(attempt.id, index) { mutableIntStateOf(-1) }
    var showResult by rememberSaveable(attempt.id) { mutableStateOf(attempt.completedAt != null) }
    var showDetails by rememberSaveable(attempt.id) {mutableStateOf(false)}
    val sounds=LocalUiSounds.current
    var resultSoundPlayed by rememberSaveable(attempt.id) {mutableStateOf(attempt.completedAt!=null)}
    if (showResult && attempt.correct != null) {
        LaunchedEffect(attempt.id) {if(!resultSoundPlayed) {resultSoundPlayed=true;sounds?.play(UiSound.COMPLETE)}}
        ConversationPage(hero={
            Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                BrandLine("LIÇÃO CONCLUÍDA")
                Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {Liva(if(attempt.correct>=4) LivaExpression.CELEBRATE else LivaExpression.THINK,Modifier.size(144.dp),eventKey="legacy-result:${attempt.id}")}
                Text(if(attempt.correct>=4) "Você deu mais\num passo." else "Cada tentativa\nensina.",style=MaterialTheme.typography.displaySmall,color=Color.White)
            }
        }) {
            Text("${attempt.correct} de 5", fontSize = 48.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(if (attempt.correct >= 4) "Mais um passo no inglês." else "Vamos praticar mais um pouco.", style = MaterialTheme.typography.titleLarge)
            Panel {
                Text(if (attempt.grantedMs > 0) if(attempt.profile=="DEMO") "+${attempt.grantedMs / 1000} segundos liberados" else "+${attempt.grantedMs / 60000} minutos liberados" else
                    "Sem bônus: ${attempt.bonusReason ?: "esta sessão não liberou tempo; sessões antigas podem não registrar o motivo detalhado."}", fontWeight = FontWeight.Bold)
                Text("A aprovação exige pelo menos 4 acertos. Você pode repetir sem perder o que já conquistou.", color = Muted)
            }
            attempt.returnMessage?.let { Panel {Text(it,color=Blue)} }
            if (attempt.originPackage != null && !attempt.returnHandled) Button(onClick = onConclude,
                enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Concluir e verificar acesso") }
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Voltar ao meu saldo") }
            OutlinedButton(onClick = onRetry, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Fazer outra lição") }
            OutlinedButton(onClick={showDetails=!showDetails}) {Text(if(showDetails) "Ocultar respostas e explicações" else "Ver respostas e explicações")}
            if(showDetails) {
            questions.forEachIndexed { i, q -> Panel {
                Text(q.prompt, fontWeight = FontWeight.SemiBold)
                Text("Sua resposta: ${q.options[attempt.answers[i]]}", color = if (attempt.answers[i] == q.answerIndex) Teal else MaterialTheme.colorScheme.error)
                Text("Resposta: ${q.options[q.answerIndex]}")
                Text(q.explanation, color = Muted)
            } }
            }

        }
        return
    }
    val question = questions[index]
    val answered = attempt.answers.getOrNull(index)
    var feedbackPlayed by rememberSaveable(attempt.id,index) {mutableStateOf(answered!=null)}
    LaunchedEffect(answered) {if(answered!=null && !feedbackPlayed) {feedbackPlayed=true;sounds?.play(if(answered==question.answerIndex) UiSound.CORRECT else UiSound.REVIEW)}}
    LessonLayout("Inglês · ${question.topic}",index,questions.size,attempt.answers.size,onDone,footer={
        if(answered!=null) StudyFeedback(answered==question.answerIndex,
            if(answered==question.answerIndex) "Você acertou!" else "Vamos aprender com esta resposta.",
            "Resposta: ${question.options[question.answerIndex]}",question.explanation,"${attempt.id}:$index:feedback")
        Button(onClick={
            if(answered==null) onAnswer(question.id,selected)
            else if(index==questions.lastIndex) {showResult=true;if(attempt.originPackage!=null) onConclude()}
            else {index++;selected=-1}
        },sound=if(answered!=null) UiSound.ADVANCE else UiSound.CLICK,enabled=!busy && (answered!=null || selected>=0),modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
            Text(if(answered==null) "Conferir resposta" else if(index==questions.lastIndex) {if(attempt.originPackage!=null) "Concluir" else "Ver resultado"} else "Próxima questão")
        }
    }) {
        Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("LEIA E ESCOLHA",color=Color.White,fontSize=11.sp,letterSpacing=1.sp,fontWeight=FontWeight.Bold)
            Text("Uma conversa\ncomeça.",style=MaterialTheme.typography.headlineLarge,color=Color.White)
            ConversationPrompt(question.prompt,if(answered!=null) {if(answered==question.answerIndex) LivaExpression.CORRECT else LivaExpression.ERROR} else LivaExpression.GUIDE,"${attempt.id}:$index:prompt")
        }
        AnswerSurface {
            Text(if(attempt.rewardEligible) "4 acertos para liberar tempo." else "Prática livre • sem bônus nesta lição.",color=Muted,fontSize=14.sp)
            val columns=if(question.options.all {it.length<=24} && androidx.compose.ui.platform.LocalDensity.current.fontScale<1.5f) 2 else 1
            question.options.indices.chunked(columns).forEach {row->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    row.forEach {option->
                        val chosen=if(answered==null) selected==option else answered==option
                        ConversationOption(question.options[option],option,chosen,answered==null && !busy,{selected=option},Modifier.weight(1f))
                    }
                    if(columns==2 && row.size==1) Spacer(Modifier.weight(1f))
                }
            }
            TextButton(onClick=onDone) {Text("Continuar depois")}
        }
    }
}

@Composable private fun Diagnostics(state: StudySnapshot, monitor: MonitorStatus) = Page {
    Text("Diagnóstico", style = MaterialTheme.typography.headlineLarge)
    Panel {
        Text("Serviço: ${if (monitor.connected) "conectado" else "desconectado"}")
        Text("Controle: ${if (state.current.active) "ativo" else "pausado"}")
        Text("Contagem: ${if (monitor.counting) "em andamento" else "parada"}")
        Text("Restrição: ${if (monitor.blocked) "acesso impedido" else "sem tentativa de acesso agora"}")
        Text("Modo: ${if (state.current.profile == "DEMO") "demonstração" else "normal"}")
        Text("Saldo: ${formatTime(state.current.remainingMs)} • bônus: ${state.current.rewardCount}/6")
        Text("Android ${android.os.Build.VERSION.RELEASE} • ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}", color = Muted, fontSize = 14.sp)
        monitor.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    Eyebrow("Eventos locais recentes")
    if (state.events.isEmpty()) Text("Os eventos aparecerão ao configurar e usar o Acclivitas.", color = Muted)
    val format = remember { SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag("pt-BR")) }
    state.events.forEach { event ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(format.format(Date(event.timestamp)), fontFamily = FontFamily.Monospace, color = Muted, fontSize = 14.sp)
            Text(event.message, fontSize = 14.sp)
        }
        HorizontalDivider(color = Color(0xFFDDE3EF))
    }
}

private fun timeLabel(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)

internal fun accessStatus(enabled: Boolean, connected: Boolean, active: Boolean) = when {
    !enabled -> "Acesso desativado: o Acclivitas não está restringindo aplicativos."
    !connected -> "Acesso ativado. Aguardando conexão do serviço."
    !active -> "Serviço conectado • controle pausado"
    else -> "Serviço conectado • controle ativo"
}

@Composable private fun FocusEditor(focus: FocusEntity, busy: Boolean, onSave: (FocusWindow) -> Unit) {
    val context = LocalContext.current
    var enabled by rememberSaveable(focus) { mutableStateOf(focus.enabled) }
    var start by rememberSaveable(focus) { mutableIntStateOf(focus.startMinute) }
    var end by rememberSaveable(focus) { mutableIntStateOf(focus.endMinute) }
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Horário de foco", fontWeight = FontWeight.Bold)
            Switch(modifier = Modifier.semantics { contentDescription = "Ativar horário de foco" }, checked = enabled, enabled = !busy, onCheckedChange = { enabled = it })
        }
        Text("Uma janela diária neste modo. Durante o foco, as redes escolhidas ficam restritas e o saldo é preservado.", color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
                TimePickerDialog(context, { _, h, m -> start = h * 60 + m }, start / 60, start % 60, true).show()
            }) { Text("Início ${timeLabel(start)}") }
            OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
                TimePickerDialog(context, { _, h, m -> end = h * 60 + m }, end / 60, end % 60, true).show()
            }) { Text("Fim ${timeLabel(end)}") }
        }
        if (start == end) Text("Escolha início e término diferentes.", color = MaterialTheme.colorScheme.error)
        if (start > end) Text("O foco termina no dia seguinte.", color = Muted, fontSize = 14.sp)
        Button(enabled = !busy && start != end, onClick = { onSave(FocusWindow(enabled, start, end)) }) { Text("Salvar horário de foco") }
        Text(if (focus.enabled) "Salvo: ${timeLabel(focus.startMinute)}–${timeLabel(focus.endMinute)}" else "Salvo: desativado", fontSize = 14.sp, color = Muted)
    }
}

@Composable private fun RestrictionScreen(state: StudySnapshot, origin: String?, now: LocalDateTime, busy: Boolean,
    onQuiz: () -> Unit, onHome: () -> Unit, onSettings: () -> Unit,onReview: ()->Unit,onDecks: ()->Unit,eventKey:String="restriction") {
    val row=state.current
    val decision=AccessDecision.evaluate(row.active,origin in row.selectedPackages,row.remainingMs,state.focus.window(),now)
    ConversationPage(hero={
        Column(Modifier.fillMaxWidth().background(BrandBlue).padding(horizontal=22.dp,vertical=16.dp).zIndex(1f)) {
            BrandLine()
            StopHand(eventKey)
        }
    }) {
        Text(when(decision) {
            AccessDecision.FOCUS->"Hora de\nse concentrar."
            AccessDecision.EXHAUSTED->"Seu tempo\nacabou."
            else->"Sua pausa\npara aprender."
        },style=MaterialTheme.typography.displaySmall)
        Text(when(decision) {
            AccessDecision.FOCUS->"Foco ativo até ${timeLabel(state.focus.endMinute)}. Seu saldo de ${formatTime(row.remainingMs)} será preservado."
            AccessDecision.EXHAUSTED->if(row.rewardCount<6) "Você pode conquistar mais tempo fazendo uma lição de idiomas." else "Limite de bônus atingido. Você pode continuar estudando."
            AccessDecision.PAUSED->"O controle está pausado. Retome nos ajustes para continuar o compromisso."
            AccessDecision.UNSELECTED->"O aplicativo de origem não está mais selecionado. Escolha uma prática no painel."
            AccessDecision.ALLOWED->"Você já tem saldo e está fora do foco. Pode voltar ao aplicativo pelo início do celular."
        },color=Muted)
        if(row.rewardCount<6) Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
            Text("4 de 5",fontFamily=DisplayFont,fontSize=30.sp,fontWeight=FontWeight.Bold,color=Blue)
            Text(if(decision==AccessDecision.FOCUS) "Acerte quatro atividades para conquistar bônus. Ele não encerra o foco." else "Acerte pelo menos quatro atividades na lição para liberar tempo.",Modifier.weight(1f),color=Blue,style=MaterialTheme.typography.bodySmall)
        }
        Button(onClick=onQuiz,enabled=!busy && origin in row.selectedPackages,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {Text("Fazer uma lição  ↗")}
        Text("Bônus sujeito ao limite diário. Estudar continua disponível.",color=Muted,style=MaterialTheme.typography.bodySmall)
        TextButton(onClick=onHome,modifier=Modifier.fillMaxWidth()) {Text(stringResource(R.string.return_home))}
        var otherSources by rememberSaveable {mutableStateOf(false)}
        TextButton(onClick={otherSources=!otherSources}) {Text(if(otherSources) "Ocultar outras opções" else "Outras formas de estudar")}
        if(otherSources) {
            OutlinedButton(onClick=onReview,enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text("Revisar")}
            OutlinedButton(onClick=onDecks,enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text("Estudar baralho")}
            TextButton(onClick=onSettings) {Text("Ajustar meu compromisso")}
        }
    }
}
