package br.com.acclivitas.prototype.decks

import android.content.Context
import android.net.Uri
import br.com.acclivitas.prototype.shared.data.StudyRepository
import br.com.acclivitas.prototype.shared.decks.*
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.Profile
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/** One native import owner. Only the final Room transaction publishes a deck. */
class AndroidDeckImportService(
    context: Context, private val study: StudyRepository, private val decks: DeckRepository,
) : DeckImportService {
    private val context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val mutableState = MutableStateFlow(DeckImportState())
    override val state = mutableState.asStateFlow()
    override val available = true
    private var generation = 0L
    private var operation: Job? = null
    private var closed = false
    private val cleanups = mutableListOf<Job>()
    private data class Staged(val id: String, val profile: Profile, val native: ImportPreview)
    private var staged: Staged? = null
    private val json = Json { encodeDefaults = true }

    override fun prepare(document: LocalDocument) = prepareInput(document.displayName) {
        val uri = Uri.parse(document.handle)
        require(uri.scheme == "content") { "Selecione um arquivo local pelo seletor de documentos." }
        requireNotNull(context.contentResolver.openInputStream(uri)) { "Não foi possível abrir o arquivo selecionado." }
    }

    /** Accepts a local stream factory, also used by isolated compatibility tests. */
    fun prepareInput(filename: String, openInput: () -> InputStream) {
        synchronized(lock) {
            if (closed || state.value.phase == DeckImportPhase.COMMITTING) return
            val previous = staged
            staged = null
            generation++
            val expected = generation
            operation?.cancel()
            discard(previous?.native)
            mutableState.value = DeckImportState(DeckImportPhase.PREPARING)
            operation = scope.launch {
                var parsed: ImportPreview? = null
                try {
                    require(filename.endsWith(".apkg", true)) { "Selecione um arquivo .apkg." }
                    val profile = checkNotNull(study.state.value).settings.activeProfile
                    parsed = openInput().use { input ->
                        ApkgImporter(context.cacheDir).prepare(input, filename) { read, _ ->
                            synchronized(lock) { if (generation == expected) mutableState.value = state.value.copy(bytesRead = read) }
                        }
                    }
                    val native = parsed!!
                    val fields = native.cards.first().fields.keys.toMutableSet()
                    native.cards.forEach { fields.retainAll(it.fields.keys) }
                    val id = UUID.randomUUID().toString()
                    val missingMedia = native.cards.any { card -> (card.frontMedia + card.backMedia).any { it !in native.media } }
                    val warnings = native.warnings + if (missingMedia) listOf("Algumas imagens ou áudios não estão disponíveis localmente.") else emptyList()
                    val preview = DeckImportPreview(id, profile, native.name, native.cards.size, native.media.size,
                        fields.sorted(), native.cards.take(3).map { PreviewCard(plain(it.front).take(2000), plain(it.back).take(2000)) },
                        warnings, native.cards.all { it.supported && (it.clozeAnswer ?: plain(it.back)).isNotBlank() &&
                            (plain(it.front).isNotBlank() || it.frontMedia.any { name -> name in native.media && mediaKind(name) == "image" }) },
                        replacesExisting = decks.state.value.any { it.id == "anki:${profile.name.lowercase()}:${native.sourceKey.take(32)}" })
                    synchronized(lock) {
                        if (generation == expected) {
                            staged = Staged(id, profile, native)
                            parsed = null
                            mutableState.value = DeckImportState(DeckImportPhase.PREVIEW, preview)
                        }
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    synchronized(lock) { if (generation == expected) mutableState.value = DeckImportState(DeckImportPhase.FAILED, message = importMessage(error)) }
                } finally { parsed?.close() }
            }
        }
    }

    override fun publish(options: DeckImportOptions) {
        synchronized(lock) {
            val current = staged ?: return
            if (closed || state.value.phase != DeckImportPhase.PREVIEW) return
            val expected = generation
            val preview = state.value.preview!!
            mutableState.value = state.value.copy(phase = DeckImportPhase.PUBLISHING, message = null)
            operation = scope.launch {
                var temporary: File? = null
                try {
                    require(options.frontField == null || options.frontField in preview.fields) { "Escolha um campo de frente disponível." }
                    require(options.answerField == null || options.answerField in preview.fields) { "Escolha um campo de resposta disponível." }
                    require(options.mode != EvaluationMode.VERIFIED || preview.canVerify) { "Estes cards exigem autoavaliação. Confira os avisos da prévia." }
                    val root = File(context.filesDir, "anki-media").apply { check(mkdirs() || isDirectory) }
                    temporary = File(root, ".staging-${UUID.randomUUID()}").apply { check(mkdir()) }
                    val mediaDigest = MessageDigest.getInstance("SHA-256")
                    mediaDigest.update("files:${current.native.media.size};".toByteArray())
                    for ((_, source) in current.native.media.toSortedMap()) {
                        currentCoroutineContext().ensureActive()
                        mediaDigest.update("name:${source.name.length}:${source.name};bytes:${source.length()};".toByteArray())
                        val target = File(temporary, source.name)
                        source.inputStream().use { input -> target.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                mediaDigest.update(buffer, 0, count)
                                output.write(buffer, 0, count)
                            }
                        } }
                    }
                    val mediaVersion = mediaDigest.digest().joinToString("") { "%02x".format(it) }
                    val publishedMedia = File(root, mediaVersion)
                    if (publishedMedia.exists()) temporary.deleteRecursively()
                    else check(temporary.renameTo(publishedMedia)) { "Não foi possível guardar as mídias do baralho." }
                    temporary = null
                    val items = current.native.items(options.mode, options.answerField, options.frontField).map { item ->
                        item.copy(media = item.media.map { it.copy(path = "anki-media/$mediaVersion/${it.path}") })
                    }
                    val version = MessageDigest.getInstance("SHA-256").apply {
                        items.forEach { update(json.encodeToString(it).toByteArray()) }
                    }.digest().joinToString("") { "%02x".format(it) }
                    currentCoroutineContext().ensureActive()
                    synchronized(lock) {
                        if (generation != expected) throw CancellationException()
                        mutableState.value = state.value.copy(phase = DeckImportPhase.COMMITTING)
                    }
                    // The short atomic commit finishes even if the Activity/process owner is closing.
                    withContext(NonCancellable) {
                        decks.publish(DeckPublication(current.profile, current.native.name, current.native.sourceKey, version, options.mode, items))
                        current.native.close()
                        synchronized(lock) {
                            if (generation == expected) { staged = null; mutableState.value = DeckImportState(DeckImportPhase.COMPLETED, message = "Baralho importado.") }
                        }
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    synchronized(lock) { if (generation == expected) mutableState.value = DeckImportState(DeckImportPhase.PREVIEW, preview, message = importMessage(error)) }
                } finally { temporary?.deleteRecursively() }
            }
        }
    }

    override fun cancel() {
        synchronized(lock) {
            if (state.value.phase == DeckImportPhase.COMMITTING) return
            generation++
            operation?.cancel()
            val previous = staged
            staged = null
            mutableState.value = DeckImportState()
            discard(previous?.native)
        }
    }

    override fun close() {
        synchronized(lock) { closed = true }
        cancel()
        runBlocking(Dispatchers.IO) {
            operation?.join()
            synchronized(lock) { cleanups.toList() }.joinAll()
            val remaining = synchronized(lock) { staged.also { staged = null } }
            remaining?.native?.close()
        }
        scope.cancel()
    }

    private fun discard(preview: ImportPreview?) {
        if (preview == null) return
        val job = scope.launch(NonCancellable) { preview.close() }
        cleanups.add(job)
        job.invokeOnCompletion { synchronized(lock) { cleanups.remove(job) } }
    }

    private fun importMessage(error: Exception): String =
        if (error is IllegalArgumentException && error !is NumberFormatException) error.message ?: "Confira o arquivo e os campos selecionados."
        else "Não foi possível importar o baralho. Confira o arquivo e o espaço disponível."
}
