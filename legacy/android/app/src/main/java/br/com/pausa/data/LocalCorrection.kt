package br.com.pausa.data

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import br.com.pausa.core.StudyItem
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.StringReader
import java.security.MessageDigest

data class SemanticDecision(val verdict: String, val explanation: String, val model: String, val experimental: Boolean = false)

fun interface SemanticCorrection {
    suspend fun evaluate(item: StudyItem, answer: String): SemanticDecision?
}

internal fun parseSemanticDecision(raw: String, model: String): SemanticDecision? {
    if (raw.length > 16000) return null
    return runCatching {
        JsonReader(StringReader(raw)).use { reader ->
            val fields = mutableMapOf<String, String>()
            reader.beginObject()
            while (reader.hasNext()) {
                val name = reader.nextName()
                require(name in setOf("parecer", "explicacao_pt") && name !in fields)
                require(reader.peek() == JsonToken.STRING)
                fields[name] = reader.nextString()
            }
            reader.endObject()
            require(reader.peek() == JsonToken.END_DOCUMENT)
            val verdict = fields.getValue("parecer")
            val explanation = fields.getValue("explicacao_pt").trim()
            require(verdict in setOf("equivalente", "parcial", "diferente", "incerto"))
            require(explanation.isNotEmpty() && explanation.length <= 1200)
            SemanticDecision(verdict, explanation, model)
        }
    }.getOrNull()
}

class LocalCorrection(private val context: Context) : SemanticCorrection {
    private data class Approved(val id: String, val sha: String, val size: Long, val languages: List<String>)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val engineLock = Mutex()
    private val directory = File(context.filesDir, "llm")
    private val approved by lazy {
        val manifest = JSONObject(context.assets.open("llm/approved.json").bufferedReader().use { it.readText() })
        val models = manifest.getJSONArray("models")
        List(models.length()) { i ->
            val row = models.getJSONObject(i)
            Approved(row.getString("id"), row.getString("sha256"), row.getLong("size"),
                StudyCodec.strings(row.getJSONArray("languages")))
        }
    }
    private val instruction by lazy {
        context.assets.open("llm/instruction.txt").bufferedReader().use { it.readText() }
    }
    private var engine: Engine? = null
    private var loadedHash: String? = null

    suspend fun import(uri: Uri): String = withContext(Dispatchers.IO) {
        require(approved.isNotEmpty()) { "Esta versão ainda não possui modelos aprovados para Android." }
        require(directory.isDirectory || directory.mkdirs())
        val temporary = File.createTempFile("model-", ".part", directory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val limit = approved.maxOf { it.size }
            var bytes = 0L
            requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        bytes += read
                        require(bytes <= limit) { "Arquivo maior que o modelo aprovado." }
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                }
            }
            val sha = digest.digest().joinToString("") { "%02x".format(it) }
            val model = approved.singleOrNull { it.sha == sha && it.size == bytes }
            requireNotNull(model) { "O arquivo não corresponde ao manifesto de modelos aprovados." }
            engineLock.withLock {
                require(temporary.renameTo(File(directory, "${model.sha}.litertlm"))) { "Não foi possível instalar o modelo." }
            }
            "Modelo ${model.id} instalado."
        } finally {
            temporary.delete()
        }
    }

    override suspend fun evaluate(item: StudyItem, answer: String): SemanticDecision? {
        val payload = JSONObject().put("objective", item.objective).put("reference", item.reference)
            .put("accepted", JSONArray(item.accepted)).put("answer", answer).put("language", item.language)
        return evaluatePayload(payload)
    }

    internal suspend fun evaluatePayload(payload: JSONObject): SemanticDecision? {
        val model = approved.firstOrNull { payload.optString("language") in it.languages } ?: return null
        val file = File(directory, "${model.sha}.litertlm")
        if (file.length() != model.size || !engineLock.tryLock()) return null
        val request = scope.async {
            try {
                val prompt = instruction + "\n<exercicio>\n" + payload + "\n</exercicio>\nJSON:"
                if (prompt.toByteArray().size > 3072) return@async null
                if (loadedHash != model.sha) {
                    val verified = file.inputStream().use { input ->
                        val digest = MessageDigest.getInstance("SHA-256")
                        val buffer = ByteArray(128 * 1024)
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            digest.update(buffer, 0, count)
                        }
                        digest.digest().joinToString("") { "%02x".format(it) }
                    }
                    if (verified != model.sha) return@async null
                    engine?.close()
                    engine = null
                    loadedHash = null
                    val next = Engine(EngineConfig(modelPath = file.absolutePath, backend = Backend.CPU(),
                        maxNumTokens = 1024, cacheDir = context.cacheDir.absolutePath))
                    try {
                        next.initialize()
                        ensureActive()
                    } catch (error: Throwable) {
                        runCatching { next.close() }
                        throw error
                    }
                    engine = next
                    loadedHash = model.sha
                }
                val output = StringBuilder()
                checkNotNull(engine).createConversation(ConversationConfig(
                    samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0, seed = 42)
                )).use { conversation ->
                    try {
                        conversation.sendMessageAsync(prompt).collect { chunk ->
                            chunk.contents.contents.filterIsInstance<Content.Text>().forEach { output.append(it.text) }
                            require(output.length <= 16000)
                        }
                    } catch (error: CancellationException) {
                        runCatching { conversation.cancelProcess() }
                        throw error
                    }
                }
                parseSemanticDecision(output.toString(), model.id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            } catch (_: LinkageError) {
                null
            } finally {
                engineLock.unlock()
            }
        }
        return try {
            withTimeoutOrNull(10_000) { request.await() }
        } finally {
            request.cancel()
        }
    }
}
