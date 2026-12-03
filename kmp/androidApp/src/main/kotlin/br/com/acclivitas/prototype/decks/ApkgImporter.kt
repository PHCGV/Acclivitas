package br.com.acclivitas.prototype.decks

// Ported from android/app/src/main/java/br/com/pausa/anki/ApkgImporter.kt.
// The source application remains unchanged; native ZIP/SQLite/Zstd access is isolated here.
import android.database.sqlite.SQLiteDatabase
import android.text.Html
import br.com.pausa.core.*
import com.github.luben.zstd.ZstdInputStream
import java.io.*
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipFile
import kotlinx.coroutines.*
import org.json.JSONObject

fun digest(value: ByteArray) = MessageDigest.getInstance("SHA-256").digest(value).joinToString("") { "%02x".format(it) }
fun plain(value: String): String = Html.fromHtml(value
    .replace(Regex("<(script|style)\\b[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
    .replace(Regex("\\[sound:[^]]+]"), ""), Html.FROM_HTML_MODE_LEGACY).toString().replace('\uFFFC', ' ').trim()

data class PreparedCard(
    val id: String, val front: String, val back: String, val fields: Map<String, String>,
    val frontMedia: List<String>, val backMedia: List<String>, val clozeAnswer: String? = null, val supported: Boolean = true,
)
data class ImportPreview(
    val folder: File, val name: String, val sourceKey: String, val cards: List<PreparedCard>,
    val media: Map<String, File>, val warnings: List<String>,
) : Closeable {
    override fun close() { folder.deleteRecursively() }
    fun items(mode: EvaluationMode, answerField: String? = null, frontField: String? = null, limit: Int = cards.size): List<StudyItem> = cards.take(limit).map { c ->
        val front = frontField?.let { c.fields[it] } ?: c.front
        val back = answerField?.let { c.fields[it] } ?: c.back
        val answer = if(answerField==null) c.clozeAnswer ?: plain(back) else plain(back)
        val accepted = if (c.supported && answer.isNotBlank()) listOf(answer) else emptyList()
        val sides = if (frontField != null || answerField != null) {
            references(front).map { it to "front" } + references(back).map { it to "back" }
        } else c.frontMedia.map { it to "front" } + c.backMedia.map { it to "back" }
        StudyItem(c.id, if (mode == EvaluationMode.SELF) ExerciseKind.FLASHCARD else ExerciseKind.TEXT,
            plain(front), plain(back), accepted, explanation = "Card importado • $name", topic = name,
            media = sides.distinct().mapNotNull { (filename,side) -> media[filename]?.let { file ->
                val kind = mediaKind(filename) ?: return@mapNotNull null
                StudyMedia(file.name, kind, side)
            } })
    }
}

fun references(html: String): List<String> = Regex("\\[sound:([^]]+)]", RegexOption.IGNORE_CASE).findAll(html).map { it.groupValues[1] }.toList() +
    Regex("<img\\b[^>]*?src\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE).findAll(html).map { it.groupValues[1] }.toList()
fun mediaKind(name: String): String? = when (name.substringAfterLast('.').lowercase()) {
    "jpg", "jpeg", "png", "gif", "webp" -> "image"
    "mp3", "wav", "ogg", "m4a", "aac", "opus", "flac" -> "audio"
    else -> null
}

/** Minimal wire reader for the documented Anki metadata, never executes protobuf content. */
internal class Wire(bytes: ByteArray) {
    val fields = mutableMapOf<Int, MutableList<ByteArray>>()
    val numbers = mutableMapOf<Int, Long>()
    init {
        require(bytes.size <= 20 * 1024 * 1024) { "Metadados Anki grandes demais." }
        var at = 0
        fun varint(): Long {
            var value = 0L
            for (shift in 0..63 step 7) {
                require(at < bytes.size) { "Metadados Anki incompletos." }
                val b = bytes[at++].toInt() and 255
                value = value or ((b and 127).toLong() shl shift)
                if (b and 128 == 0) return value
            }
            error("Metadados Anki inválidos.")
        }
        while (at < bytes.size) {
            val key = varint(); val field = (key ushr 3).toInt()
            require(field > 0)
            when ((key and 7).toInt()) {
                0 -> numbers[field] = varint()
                1 -> { require(at + 8 <= bytes.size); at += 8 }
                2 -> {
                    val size = varint(); require(size in 0..(bytes.size - at).toLong())
                    fields.getOrPut(field) { mutableListOf() }.add(bytes.copyOfRange(at, at + size.toInt())); at += size.toInt()
                }
                5 -> { require(at + 4 <= bytes.size); at += 4 }
                else -> error("Metadados Anki não suportados.")
            }
        }
    }
    fun text(n: Int) = fields[n]?.firstOrNull()?.toString(Charsets.UTF_8).orEmpty()
}

class ApkgImporter(private val cache: File, private val maxExpanded: Long = 1024L * 1024 * 1024) {
    companion object { const val MAX_PACKAGE = 250L * 1024 * 1024; const val MAX_CARDS = 50_000 }
    suspend fun prepare(input: InputStream, filename: String, progress: (Long, Long?) -> Unit = { _, _ -> }): ImportPreview = withContext(Dispatchers.IO) {
        require(filename.endsWith(".apkg", true)) { "Selecione um baralho .apkg. Coleções .colpkg não são suportadas." }
        val folder = File(cache, "anki-stage-${UUID.randomUUID()}").apply { check(mkdirs()) }
        try {
            val archive = File(folder, "input.apkg")
            input.use { source -> archive.outputStream().use { copyLimited(source, it, MAX_PACKAGE) { n -> progress(n,null) } } }
            require(folder.usableSpace > archive.length() + 16 * 1024 * 1024) { "Espaço insuficiente para preparar o baralho." }
            ZipFile(archive).use { zip ->
                val entries = zip.entries().asSequence().take(100_001).toList()
                require(entries.size <= 100_000 && entries.all { safeName(it.name) } && entries.map { it.name }.distinct().size == entries.size) { "O pacote contém nomes de arquivo inseguros ou entradas repetidas." }
                val version = zip.getEntry("meta")?.let { e -> zip.getInputStream(e).use { Wire(readLimited(it, 1024)).numbers[1] } }
                require(version == null || version in 1L..3L) { "Esta versão de pacote Anki ainda não é suportada." }
                val modern = version == 3L
                val collection = if (modern) "collection.anki21b" else if (zip.getEntry("collection.anki21") != null) "collection.anki21" else "collection.anki2"
                require(zip.getEntry(collection) != null) { "O arquivo não contém uma coleção Anki compatível." }
                var expanded = 0L
                suspend fun extract(name: String, target: File, compressed: Boolean = modern) {
                    currentCoroutineContext().ensureActive()
                    val e = requireNotNull(zip.getEntry(name)) { "Arquivo ausente no pacote Anki: $name" }
                    zip.getInputStream(e).use { raw ->
                        val source = if (compressed) ZstdInputStream(raw).setLongMax(25) else raw
                        source.use { stream -> target.outputStream().use { out ->
                            val available = minOf(maxExpanded - expanded, folder.usableSpace - 8L * 1024 * 1024)
                            require(available > 0) { "Espaço insuficiente para importar." }
                            expanded += copyLimited(stream, out, available) { n -> progress(expanded + n, null) }
                        } }
                    }
                }
                val dbFile = File(folder, "collection.db"); extract(collection, dbFile)
                val mediaFiles = linkedMapOf<String, File>()
                val warnings = linkedSetOf<String>()
                if (zip.getEntry("media") != null) {
                    val listFile = File(folder, "media-map"); extract("media", listFile)
                    require(listFile.length() <= 20 * 1024 * 1024) { "Lista de mídias grande demais." }
                    val names: Map<String, String> = if (modern) {
                        Wire(listFile.readBytes()).fields[1].orEmpty().mapIndexed { i, b ->
                            val entry = Wire(b)
                            (entry.numbers[255]?.toString() ?: i.toString()) to entry.text(1)
                        }.toMap()
                    } else JSONObject(listFile.readText()).let { json -> json.keys().asSequence().associateWith { json.getString(it) } }
                    require(names.keys.all { it.matches(Regex("[0-9]+")) } && names.values.all(::safeName) && names.values.distinct().size == names.size) { "Referência de mídia insegura." }
                    names.forEach { (index,name) ->
                        currentCoroutineContext().ensureActive()
                        if (zip.getEntry(index) == null) warnings.add("Algumas mídias não estão incluídas no arquivo.")
                        else if (mediaKind(name) == null) warnings.add("Mídias avançadas não suportadas foram ignoradas.")
                        else {
                            val target = File(folder, "asset-$index.${name.substringAfterLast('.').lowercase()}")
                            extract(index, target); mediaFiles[name] = target
                        }
                    }
                }
                SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { db ->
                    require(table(db,"notes") && table(db,"cards") && table(db,"col")) { "Banco Anki inválido." }
                    val crt = db.rawQuery("SELECT crt FROM col LIMIT 1", null).use { require(it.moveToFirst()); it.getLong(0) }
                    val models = readModels(db)
                    val deckNames = readDecks(db)
                    val cards = mutableListOf<PreparedCard>()
                    var textBudget = 0L
                    val usedDecks = mutableSetOf<Long>()
                    db.rawQuery("SELECT n.guid, n.mid, n.flds, c.ord, c.did FROM cards c JOIN notes n ON n.id=c.nid ORDER BY c.id LIMIT 50001", null).use { cursor ->
                        require(cursor.count <= MAX_CARDS) { "O baralho ultrapassa o limite de 50 mil cards." }
                        while (cursor.moveToNext()) {
                            currentCoroutineContext().ensureActive()
                            require(cards.size < MAX_CARDS) { "O baralho ultrapassa o limite de 50 mil cards." }
                            val guid = cursor.getString(0); val model = models[cursor.getLong(1)]
                            val rawFields = cursor.getString(2)
                            require(rawFields.length <= 50_000) { "Um card contém conteúdo grande demais." }
                            textBudget += rawFields.length
                            require(textBudget <= 16L*1024*1024) { "O texto deste pacote exige memória demais. Exporte baralhos menores (até 16 milhões de caracteres)." }
                            val values = rawFields.split('\u001f')
                            val ord = cursor.getInt(3); usedDecks.add(cursor.getLong(4))
                            if (model == null || values.size != model.fields.size) { warnings.add("Cards com modelo ausente ou incompatível foram ignorados."); continue }
                            val fields = model.fields.zip(values).toMap()
                            val template = model.templates.getOrNull(if (model.cloze) 0 else ord)
                            if (template == null) { warnings.add("Cards com modelo incompatível foram ignorados."); continue }
                            require(template.first.length + template.second.length <= 10_000 &&
                                (template.first.count {it=='{'} + template.second.count {it=='{'}) * rawFields.length.toLong() <= 400_000) {
                                "Um modelo gera conteúdo grande demais. Simplifique os campos e exporte novamente."
                            }
                            val latex = listOf("[latex]", "[$]", "[$$]", "\\(", "\\[").any { (template.first+template.second+rawFields).contains(it,true) }
                            val advanced = latex || Regex("<script|\\[latex]|\\\\\\(|\\{\\{(?:tts|hint):|image-occlusion", RegexOption.IGNORE_CASE)
                                .containsMatchIn(template.first + template.second + rawFields)
                            var supported = !advanced
                            if (advanced) warnings.add("Scripts, oclusões, LaTeX ou filtros avançados não são executados; confira a prévia.")
                            val clozeNumber = ord + 1
                            val clozes = Regex("\\{\\{c(\\d+)::(.*?)(?:::(.*?))?}}", RegexOption.DOT_MATCHES_ALL)
                            val clozeAnswers = if (model.cloze) values.flatMap { clozes.findAll(it).filter { m -> m.groupValues[1].toIntOrNull()==clozeNumber }.map { m -> plain(m.groupValues[2]) }.toList() } else emptyList()
                            fun render(templateText: String, back: Boolean): String {
                                var text = templateText
                                val conditional = Regex("\\{\\{([#^])([^{}]+)}}(.*?)\\{\\{/\\2}}", RegexOption.DOT_MATCHES_ALL)
                                repeat(8) { text = conditional.replace(text) { m ->
                                    val present = !fields[m.groupValues[2]].isNullOrBlank()
                                    if (present == (m.groupValues[1] == "#")) m.groupValues[3] else ""
                                } }
                                return Regex("\\{\\{([^{}]+)}}").replace(text) { m ->
                                    val token = m.groupValues[1]
                                    if (token == "FrontSide") "" else {
                                        val field = token.substringAfterLast(':'); val value = fields[field]
                                        if (value == null) { supported = false; "" }
                                        else when {
                                            token.startsWith("type:") && !back -> "____"
                                            token.startsWith("cloze:") -> clozes.replace(value) { c ->
                                                if (!back && c.groupValues[1].toIntOrNull()==clozeNumber) "[${c.groupValues[3].ifBlank { "…" }}]" else c.groupValues[2]
                                            }
                                            token == field || token.startsWith("text:") || token.startsWith("type:") -> value
                                            else -> { supported = false; plain(value) }
                                        }
                                    }
                                }
                            }
                            val front = render(template.first,false); val back = render(template.second,true)
                            require(front.length + back.length <= 100_000) { "Um card renderizado contém texto grande demais." }
                            if (!supported) warnings.add("Há cards disponíveis somente para leitura ou autoavaliação; revise os campos.")
                            cards.add(PreparedCard("anki:${digest("$guid:$ord".toByteArray()).take(32)}", front, back, fields,
                                references(front), references(back), clozeAnswers.takeIf { it.isNotEmpty() }?.joinToString("; "), supported))
                        }
                    }
                    require(cards.isNotEmpty()) { "Nenhum card compatível foi encontrado." }
                    val roots = usedDecks.map { id -> val root=deckNames[id]?.substringBefore("::");deckNames.entries.firstOrNull {it.value==root}?.key ?: id }.distinct().sorted().joinToString(",")
                    val name = usedDecks.sorted().mapNotNull { deckNames[it] }.map { it.substringBefore("::") }.distinct().joinToString(" • ").ifBlank { filename.substringBeforeLast('.') }
                    ImportPreview(folder, name.take(200), digest("$crt:$roots".toByteArray()), cards.distinctBy { it.id }, mediaFiles, warnings.toList())
                }
            }
        } catch (failure: Throwable) {
            folder.deleteRecursively()
            if (failure is CancellationException) throw failure
            if (failure is IllegalArgumentException) throw failure
            throw IllegalArgumentException("Não foi possível ler este pacote Anki. Confira se é um .apkg válido e se há espaço disponível.", failure)
        }
    }
    private fun safeName(name: String) = name.isNotBlank() && name.length <= 255 && name !in setOf(".","..") && name.none { it == '/' || it == '\\' || it == '\u0000' }
    private suspend fun copyLimited(input: InputStream, out: OutputStream, limit: Long, progress: (Long) -> Unit): Long {
        val buffer = ByteArray(64*1024); var total = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val n = input.read(buffer); if (n < 0) break
            total += n; require(total <= limit) { "Pacote grande demais ou espaço insuficiente. Limites: 250 MiB de arquivo e 1 GiB descompactado." }
            out.write(buffer,0,n); progress(total)
        }
        return total
    }
    private fun readLimited(input: InputStream, limit: Int): ByteArray {
        val out=ByteArrayOutputStream();val buffer=ByteArray(minOf(8192,limit+1))
        while(true) { val n=input.read(buffer);if(n<0) break;require(out.size()+n<=limit) { "Metadados grandes demais." };out.write(buffer,0,n) }
        return out.toByteArray()
    }
    private fun table(db: SQLiteDatabase, name: String) = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",arrayOf(name)).use { it.moveToFirst() }
    private data class Model(val fields: List<String>, val templates: List<Pair<String,String>>, val cloze: Boolean)
    private fun readModels(db: SQLiteDatabase): Map<Long,Model> {
        if (table(db,"notetypes")) {
            val result = mutableMapOf<Long,Model>()
            db.rawQuery("SELECT id, config FROM notetypes",null).use { c -> while(c.moveToNext()) {
                val id = c.getLong(0)
                val fields = db.rawQuery("SELECT name FROM fields WHERE ntid=? ORDER BY ord",arrayOf(id.toString())).use { f -> buildList { while(f.moveToNext()) add(f.getString(0)) } }
                val templates = db.rawQuery("SELECT config FROM templates WHERE ntid=? ORDER BY ord",arrayOf(id.toString())).use { t -> buildList { while(t.moveToNext()) { val w=Wire(t.getBlob(0)); add(w.text(1) to w.text(2)) } } }
                result[id] = Model(fields,templates,Wire(c.getBlob(1)).numbers[1] == 1L)
            } }
            return result
        }
        return db.rawQuery("SELECT models FROM col LIMIT 1",null).use { c ->
            require(c.moveToFirst()); val models=JSONObject(c.getString(0))
            models.keys().asSequence().associate { key -> val m=models.getJSONObject(key); val f=m.getJSONArray("flds"); val t=m.getJSONArray("tmpls")
                key.toLong() to Model(List(f.length()){ f.getJSONObject(it).getString("name") },List(t.length()){t.getJSONObject(it).let { j -> j.getString("qfmt") to j.getString("afmt") }},m.optInt("type")==1)
            }
        }
    }
    private fun readDecks(db: SQLiteDatabase): Map<Long,String> = if(table(db,"decks")) db.rawQuery("SELECT id,name FROM decks",null).use { c -> buildMap { while(c.moveToNext()) put(c.getLong(0),c.getString(1).replace("\u001f", "::")) } }
        else db.rawQuery("SELECT decks FROM col LIMIT 1",null).use { c -> require(c.moveToFirst()); val j=JSONObject(c.getString(0)); j.keys().asSequence().associate { it.toLong() to j.getJSONObject(it).getString("name") } }
}
