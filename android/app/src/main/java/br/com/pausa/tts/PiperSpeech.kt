package br.com.pausa.tts

import android.content.Context
import android.media.*
import android.os.Handler
import android.os.Looper
import com.k2fsa.sherpa.onnx.*
import org.json.JSONArray
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** Local synthesis only. All model access, JNI and playback work stays off the UI thread. */
internal class PiperSpeech(context: Context, private val language: String, private val locale: String?) {
    private val app = context.applicationContext
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val generation = AtomicInteger()
    private val audioLock = Any()
    private var engine: OfflineTts? = null // worker-owned; freed after outstanding synthesis
    private var track: AudioTrack? = null // guarded by audioLock
    private var focus: AudioFocusRequest? = null
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    @Volatile private var closed = false
    private var speaker = 0
    private var label = ""

    fun prepare(onReady: (Boolean, String) -> Unit) {
        if (closed) return
        worker.execute {
            val result = runCatching {
                Class.forName("com.k2fsa.sherpa.onnx.OfflineTts")
                val catalog = JSONArray(app.assets.open("tts/catalog.json").bufferedReader().use { it.readText() })
                val voices = (0 until catalog.length()).map { catalog.getJSONObject(it) }
                val voice = voices.firstOrNull { it.getString("language") == language && it.getString("locale").equals(locale, true) }
                    ?: voices.firstOrNull { it.getString("language") == language }
                    ?: error("Idioma sem voz Piper")
                val directory = voice.getString("directory")
                val destination = File(app.noBackupFilesDir, "piper-1.12.32/$directory-${voice.getString("sha256").take(12)}")
                // Copy once, and write the marker last; interrupted copies are retried.
                if (!File(destination, ".ready").isFile) {
                    copyAssets("tts/$directory", destination)
                    File(destination, ".ready").writeText(voice.getString("id"))
                }
                val model = File(destination, voice.getString("model"))
                val tokens = File(destination, "tokens.txt")
                val data = File(destination, "espeak-ng-data")
                check(model.isFile && tokens.isFile && File(data, "phontab").isFile)
                engine = OfflineTts(config = OfflineTtsConfig(model = OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(model = model.path, tokens = tokens.path, dataDir = data.path),
                    numThreads = 2, provider = "cpu")))
                check(engine!!.sampleRate() > 0)
                speaker = voice.getInt("speaker")
                label = "Piper · ${voice.getString("locale")}"
            }
            main.post { if (!closed) onReady(result.isSuccess, label) }
        }
    }

    private fun copyAssets(source: String, destination: File) {
        val children = app.assets.list(source).orEmpty()
        if (children.isEmpty()) {
            destination.parentFile!!.mkdirs()
            app.assets.open(source).use { input -> destination.outputStream().use { input.copyTo(it) } }
        } else {
            destination.mkdirs()
            children.forEach { copyAssets("$source/$it", File(destination, it)) }
        }
    }

    fun speak(text: String, speed: Float = 1f, onStarted: () -> Unit, onDone: () -> Unit, onError: () -> Unit) {
        if (closed) return
        stop()
        val request = generation.get()
        fun current() = !closed && generation.get() == request
        fun deliver(callback: () -> Unit) { main.post { if (current()) callback() } }
        worker.execute {
            if (!current()) return@execute
            var local: AudioTrack? = null
            try {
                require(text.isNotBlank() && text.length <= 2000 && speed in 0.5f..1.5f)
                val output = checkNotNull(engine).generateWithCallback(text, speaker, speed) { if (current()) 1 else 0 }
                if (!current()) return@execute
                check(output.samples.isNotEmpty() && output.sampleRate > 0)
                val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
                val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attributes).setOnAudioFocusChangeListener({ change ->
                        if (change < 0 && current()) {
                            stop()
                            main.post { if (!closed && generation.get() == request + 1) onDone() }
                        }
                    }, main).build()
                synchronized(audioLock) {
                    if (!current()) return@execute
                    check(audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
                    focus = focusRequest
                    local = AudioTrack.Builder().setAudioAttributes(attributes)
                        .setAudioFormat(AudioFormat.Builder().setSampleRate(output.sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(output.samples.size * 4).build()
                    track = local
                    check(local!!.write(output.samples, 0, output.samples.size, AudioTrack.WRITE_BLOCKING) == output.samples.size)
                    if (!current()) return@execute
                    local!!.play()
                }
                deliver(onStarted)
                val deadline = System.nanoTime() + ((output.samples.size.toDouble() / output.sampleRate + 3) * 1e9).toLong()
                while (current() && local!!.playbackHeadPosition < output.samples.size) {
                    check(System.nanoTime() < deadline)
                    Thread.sleep(20)
                }
                deliver(onDone)
            } catch (_: Exception) {
                deliver(onError)
            } catch (_: LinkageError) {
                deliver(onError)
            } finally {
                synchronized(audioLock) {
                    if (track === local) track = null
                    runCatching { local?.stop() }; local?.release()
                    focus?.let { audio.abandonAudioFocusRequest(it) }; focus = null
                }
            }
        }
    }

    fun stop() {
        generation.incrementAndGet()
        synchronized(audioLock) { runCatching { track?.pause() } }
    }

    fun close() {
        if (closed) return
        closed = true
        stop()
        worker.execute { engine?.release(); engine = null }
        worker.shutdown()
    }
}
