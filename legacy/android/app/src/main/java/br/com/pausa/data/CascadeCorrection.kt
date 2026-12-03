package br.com.pausa.data

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.extensions.OrtxPackage
import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import br.com.pausa.core.StudyItem
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlin.math.exp

internal fun optionalGreetingVariant(item: StudyItem, raw: String, objective: String): Boolean {
    if (item.language != "en") return false
    val goal = CascadeFeatures.normalize(objective)
    if ("informar o próprio nome" !in goal ||
        Regex("sauda|cumpriment|formal|obrigat|por extenso|apenas|somente").containsMatchIn(goal)) return false
    fun clean(value: String) = CascadeFeatures.normalize(value).trimEnd('.', '!', '?')
        .replace(Regex("^i'm "), "i am ")
    val prefix = Regex("^(?:hi|hello)(?: *[,!.] *| +)")
    val answer = clean(raw)
    val statement = prefix.replaceFirst(answer, "")
    return statement != answer && statement.isNotBlank() &&
        (listOf(item.reference) + item.accepted).any { clean(it) == statement }
}

class CascadeCorrection(private val context: Context) : SemanticCorrection {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private val directory = File(context.filesDir, "cascade")
    private val manifest by lazy {
        context.assets.open("cascade/manifest.json").bufferedReader().use { JSONObject(it.readText()) }
    }
    private val installed get() = File(directory, manifest.getString("sha256"))
    private var runtime: Runtime? = null
    private val files = setOf("encoder.onnx", "tokenizer.onnx", "config.json")

    private suspend fun copyVerified(input: java.io.InputStream, target: File, metadata: JSONObject) {
        val hash = MessageDigest.getInstance("SHA-256")
        val size = metadata.getLong("size")
        var count = 0L
        target.outputStream().use { output ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                count += read
                require(count <= size) { "Arquivo maior que o previsto." }
                hash.update(buffer, 0, read)
                output.write(buffer, 0, read)
            }
        }
        require(count == size && hash.digest().joinToString("") { "%02x".format(it) } == metadata.getString("sha256")) {
            "O pacote não corresponde à versão esperada."
        }
    }

    suspend fun import(uri: Uri): String = withContext(Dispatchers.IO) {
        val approved = manifest.getJSONArray("approved_languages")
        require(debug || approved.length() > 0) { "Nenhum idioma possui pacote aprovado nesta versão." }
        check(directory.isDirectory || directory.mkdirs())
        val zip = File.createTempFile("cascade-", ".zip", directory)
        val stage = kotlin.io.path.createTempDirectory(directory.toPath(), "import-").toFile()
        try {
            checkNotNull(context.contentResolver.openInputStream(uri)).use { copyVerified(it, zip, manifest) }
            ZipFile(zip).use { archive ->
                val entries = archive.entries().toList()
                require(entries.size == files.size && entries.map { it.name }.toSet() == files)
                for (entry in entries) {
                    require(!entry.isDirectory)
                    archive.getInputStream(entry).use {
                        copyVerified(it, File(stage, entry.name), manifest.getJSONObject("files").getJSONObject(entry.name))
                    }
                }
            }
            lock.withLock {
                if (installed.exists() && runtime == null) check(installed.deleteRecursively())
                if (!installed.exists()) check(stage.renameTo(installed)) { "Não foi possível instalar o pacote." }
            }
            if (approved.length() == 0) "Pacote técnico instalado. Parecer em prévia nas lições elegíveis."
            else "Pacote de correção instalado."
        } finally {
            zip.delete()
            stage.deleteRecursively()
        }
    }

    internal val hasBundledModel: Boolean by lazy {
        context.assets.list("cascade/bundled").orEmpty().toSet() == files
    }

    // The evaluation lock also protects installation and session initialization.
    private suspend fun installBundledModel() {
        check(directory.isDirectory || directory.mkdirs())
        val stage = kotlin.io.path.createTempDirectory(directory.toPath(), "bundled-").toFile()
        try {
            val metadata = manifest.getJSONObject("files")
            for (name in files) {
                context.assets.open("cascade/bundled/$name").use {
                    copyVerified(it, File(stage, name), metadata.getJSONObject(name))
                }
            }
            currentCoroutineContext().ensureActive()
            if (installed.exists()) check(installed.deleteRecursively())
            check(stage.renameTo(installed))
        } finally {
            stage.deleteRecursively()
        }
    }

    override suspend fun evaluate(item: StudyItem, answer: String): SemanticDecision? =
        evaluate(item, answer, diagnostic = debug)

    internal suspend fun evaluate(item: StudyItem, answer: String, diagnostic: Boolean): SemanticDecision? {
        val objective = item.objective?.takeIf { it.isNotBlank() } ?: return null
        val language = item.language ?: return null
        if (listOf(objective, item.reference, answer).any { it.length > 2048 } ||
            item.accepted.size > 32 || item.accepted.any { it.length > 2048 }) return null
        if (!lock.tryLock()) return null
        val work = scope.async {
            try {
                val approved = StudyCodec.strings(manifest.getJSONArray("approved_languages"))
                if (language !in approved && !(diagnostic && debug)) return@async null
                val folder = installed
                val engine = runtime ?: run {
                    val needsInstall = !files.all { File(folder, it).isFile }
                    if (needsInstall) {
                        if (!hasBundledModel) return@async null
                        installBundledModel()
                    }
                    for (name in if (needsInstall) emptySet() else files) {
                        val file = File(folder, name)
                        val entry = manifest.getJSONObject("files").getJSONObject(name)
                        if (file.length() != entry.getLong("size")) return@async null
                        val hash = MessageDigest.getInstance("SHA-256")
                        file.inputStream().use { input ->
                            val buffer = ByteArray(128 * 1024)
                            while (true) {
                                ensureActive()
                                val size = input.read(buffer)
                                if (size < 0) break
                                hash.update(buffer, 0, size)
                            }
                        }
                        if (hash.digest().joinToString("") { "%02x".format(it) } != entry.getString("sha256")) return@async null
                    }
                    Runtime(folder).also { runtime = it }
                }
                if (language !in engine.languages) return@async null
                val verdict = when {
                    engine.veto(item, answer, objective, language) -> "incorreto"
                    optionalGreetingVariant(item, answer, objective) -> "equivalente"
                    engine.variant(item, answer, objective, language) -> "equivalente"
                    engine.accepts(item, answer, objective) -> "equivalente"
                    else -> "incorreto"
                }
                val explanation = if (verdict == "equivalente") "A resposta preserva o sentido pedido."
                    else "Confira se sua resposta preserva as informações pedidas."
                SemanticDecision(verdict, explanation, manifest.getString("id") + "/greeting-v1", experimental = language !in approved)
            } catch (_: Exception) {
                null
            } catch (_: LinkageError) {
                null
            }
        }
        work.invokeOnCompletion { lock.unlock() }
        return try { withTimeoutOrNull(10_000) { work.await() } }
        finally { work.cancel() }
    }

    private class Runtime(folder: File) {
        private val config = JSONObject(File(folder, "config.json").readText())
        val languages = StudyCodec.strings(config.getJSONArray("languages"))
        private val environment = OrtEnvironment.getEnvironment()
        private val models = config.getJSONArray("models")
        private val tokenizer: OrtSession
        private val encoder: OrtSession

        init {
            require(config.getInt("schema") == 1 && config.getString("feature_contract") == "pair-features-v1-e5-384")
            tokenizer = OrtSession.SessionOptions().use {
                it.setIntraOpNumThreads(2)
                it.registerCustomOpLibrary(OrtxPackage.getLibraryPath())
                environment.createSession(File(folder, "tokenizer.onnx").absolutePath, it)
            }
            try {
                encoder = OrtSession.SessionOptions().use {
                    it.setIntraOpNumThreads(2)
                    environment.createSession(File(folder, "encoder.onnx").absolutePath, it)
                }
            } catch (error: Throwable) {
                tokenizer.close()
                throw error
            }
        }

        private fun embed(text: String): FloatArray {
            val inputs = mutableMapOf<String, OnnxTensor>()
            val ids = try {
                inputs["inputs"] = OnnxTensor.createTensor(environment, arrayOf(text), longArrayOf(1))
                inputs["nbest_size"] = OnnxTensor.createTensor(environment, longArrayOf(0))
                inputs["alpha"] = OnnxTensor.createTensor(environment, floatArrayOf(0f))
                for ((name, enabled) in mapOf("add_bos" to true, "add_eos" to true, "reverse" to false, "fairseq" to true)) {
                    inputs[name] = OnnxTensor.createTensor(environment, booleanArrayOf(enabled))
                }
                tokenizer.run(inputs).use { (it[0].value as IntArray).map(Int::toLong).toLongArray() }
            } finally {
                inputs.values.forEach { it.close() }
            }
            require(ids.size in 2..512)
            OnnxTensor.createTensor(environment, arrayOf(ids)).use { tokens ->
                OnnxTensor.createTensor(environment, arrayOf(LongArray(ids.size) { 1 })).use { mask ->
                    encoder.run(mapOf("input_ids" to tokens, "attention_mask" to mask)).use {
                        return (it[0].value as Array<*>)[0] as FloatArray
                    }
                }
            }
        }

        fun accepts(item: StudyItem, answer: String, objective: String): Boolean {
            val vector = CascadeFeatures.vector(item, answer,
                embed("query: $objective\n${item.reference}"), embed("query: $objective\n$answer"))
            var votes = 0
            for (index in 0 until models.length()) {
                val model = models.getJSONObject(index)
                val weights = model.getJSONArray("weights")
                require(weights.length() == vector.size)
                val logit = model.getDouble("intercept") + vector.indices.sumOf { weights.getDouble(it) * vector[it] }
                val probability = 1 / (1 + exp(-(model.getDouble("calibration_intercept") +
                    logit * model.getDouble("calibration_weight"))))
                if (probability >= model.getDouble("threshold")) votes++
            }
            return votes > models.length() / 2
        }

        fun variant(item: StudyItem, raw: String, objective: String, language: String): Boolean {
            if (language != "en") return false
            val goal = CascadeFeatures.normalize(objective)
            if (Regex("\\b(?:por extenso|registro formal|forma obrigatória)\\b").containsMatchIn(goal)
                && "sem exigir" !in goal) return false
            fun clean(value: String) = CascadeFeatures.normalize(value).trimEnd('.', '!', '?')
            val answer = clean(raw)
            val references = (listOf(item.reference) + item.accepted).map(::clean)
            val variants = config.getJSONArray("variants")
            for (index in 0 until variants.length()) {
                val row = variants.getJSONArray(index)
                val changed = Regex(row.getString(1)).replace(answer, row.getString(2))
                if (changed != answer && changed in references && Regex(row.getString(3)).containsMatchIn(goal)) return true
            }
            val moved = Regex("yesterday,? (.+)").matchEntire(answer)
            return moved != null && "ontem" in goal && "${moved.groupValues[1]} yesterday" in references
        }

        fun veto(item: StudyItem, raw: String, objective: String, language: String): Boolean {
            val goal = CascadeFeatures.normalize(objective)
            val cues = config.getJSONObject("cues")
            val values = config.getJSONObject("values").getJSONArray(language)
            fun requires(key: String) = Regex(cues.getString(key)).containsMatchIn(goal)
            fun vocab(index: Int) = values.getString(index).split(' ').toSet()
            val pattern = Regex("[0-9]+(?:[.,][0-9]+)?|[\\p{L}]+(?:'[\\p{L}]+)?")
            fun words(value: String) = pattern.findAll(CascadeFeatures.normalize(value)).map { it.value }.toList()
            val b = words(raw)
            val persons = vocab(0)
            val negatives = vocab(1)
            val times = vocab(2)
            val modalities = vocab(3)
            val mandatory = setOf("must", "debe", "doit", "deve")
            val units = StudyCodec.strings(config.getJSONArray("units"))
            val numbers = config.getJSONObject("numbers").getString(language).split(' ')
            fun conflict(reference: String): String? {
                val a = words(reference)
                if (requires("negacao") && a.filterNot { it in negatives } == b.filterNot { it in negatives }
                    && a.any { it in negatives } != b.any { it in negatives }) return "negacao"
                if (a.size != b.size) return null
                val changes = a.zip(b).filter { (left, right) -> left != right }
                if (changes.size == 2 && requires("pessoa")) {
                    val (left, right) = changes[0]
                    val names = pattern.findAll(reference).map { it.value }.filter { word ->
                        word.first().isUpperCase() && word.drop(1).none(Char::isUpperCase) &&
                            a.count { it == CascadeFeatures.normalize(word) } == 1
                    }.map(CascadeFeatures::normalize).toSet()
                    if (changes[1] == (right to left) &&
                        ((left in persons && right in persons) || (left in names && right in names))) return "pessoa"
                }
                val (left, right) = changes.singleOrNull() ?: return null
                if (requires("pessoa") && left in persons && right in persons) return "pessoa"
                if (requires("tempo") && left in times && right in times) return "tempo"
                if (requires("modalidade") && left in modalities && right in modalities &&
                    (left in mandatory || right in mandatory)) return "modalidade"
                fun number(value: String): Int? = value.toIntOrNull() ?: numbers.indexOf(value).takeIf { it >= 0 }?.plus(1)
                val first = number(left)
                val second = number(right)
                if (requires("quantidade") && ((first != null && second != null && first != second) ||
                    (left in units && right in units))) return "quantidade"
                return null
            }
            val conflicts = (listOf(item.reference) + item.accepted).distinct().map(::conflict)
            return conflicts.first() != null && conflicts.all { it == conflicts.first() }
        }
    }
}
