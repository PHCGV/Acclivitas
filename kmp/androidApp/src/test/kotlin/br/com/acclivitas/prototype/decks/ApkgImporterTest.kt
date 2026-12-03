package br.com.acclivitas.prototype.decks

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.github.luben.zstd.Zstd
import java.io.*
import java.util.zip.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class ApkgImporterTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    @Test fun `legacy and modern packages import basic reversed cloze images and audio`() = runBlocking {
        listOf("collection.anki2", "collection.anki21", "collection.anki21b").forEach { format ->
            val preview = ApkgImporter(context.cacheDir).prepare(ByteArrayInputStream(fixture(format)), "deck.apkg")
            try {
                assertEquals(4, preview.cards.size)
                assertEquals("English", preview.name)
                assertEquals(2, preview.media.size)
                assertTrue(preview.cards.any { it.front.contains("Hello") && it.back.contains("Olá") })
                assertTrue(preview.cards.any { it.front.contains("Olá") && it.back.contains("Hello") })
                val cloze = preview.cards.first { it.clozeAnswer != null }
                assertEquals("blue", cloze.clozeAnswer)
                assertTrue(cloze.front.contains("[cor]"))
                assertEquals(4, preview.cards.map { it.id }.distinct().size)
                assertTrue(preview.cards.first().frontMedia.isNotEmpty())
            } finally { preview.close() }
        }
    }
    @Test fun `zip traversal invalid metadata and expanded limit are rejected without publishing`() = runBlocking {
        fun archive(name: String) = ByteArrayOutputStream().also { out -> ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry(name)); z.write(byteArrayOf(1)); z.closeEntry()
        } }.toByteArray()
        assertTrue(runCatching { ApkgImporter(context.cacheDir).prepare(ByteArrayInputStream(archive("../bad")), "bad.apkg") }.isFailure)
        assertTrue(runCatching { ApkgImporter(context.cacheDir, maxExpanded = 10).prepare(ByteArrayInputStream(fixture("collection.anki2")), "bad.apkg") }.isFailure)
        assertTrue(runCatching { ApkgImporter(context.cacheDir).prepare(ByteArrayInputStream(byteArrayOf(1, 2)), "bad.apkg") }.isFailure)
    }

    @Test fun `authored sample includes real offline bitmap and WAV audio`() = runBlocking {
        val sample=File("../../samples/pausa-ingles-demonstracao.apkg")
        val preview=ApkgImporter(context.cacheDir).prepare(sample.inputStream(),sample.name)
        try {
            assertEquals(5,preview.cards.size);assertEquals(2,preview.media.size)
            assertFalse(preview.items(br.com.pausa.core.EvaluationMode.VERIFIED).any { '\uFFFC' in it.prompt })
            assertEquals(96,android.graphics.BitmapFactory.decodeFile(preview.media["red.png"]!!.path).width)
            assertEquals("RIFF",preview.media["tom-de-teste.wav"]!!.inputStream().use {String(ByteArray(4).also {a->it.read(a)})})
            assertTrue(preview.items(br.com.pausa.core.EvaluationMode.VERIFIED).all {it.accepted.isNotEmpty()})
        } finally {preview.close()}
    }
    @Test fun `cancelled parser closes input and deletes staged files`() = runBlocking {
        val scopeCache=File(context.cacheDir,"cancel-test").apply {mkdirs()}
        var closed=false
        val bytes=fixture("collection.anki2")
        val input=object: ByteArrayInputStream(bytes) { override fun close(){closed=true;super.close()} }
        val job=launch(Dispatchers.IO) {
            val importContext=currentCoroutineContext()
            ApkgImporter(scopeCache).prepare(input,"cancel.apkg") {_,_->importContext.cancel()}
        }
        job.join();assertTrue(job.isCancelled);assertTrue(closed);assertTrue(scopeCache.listFiles().isNullOrEmpty())
        scopeCache.deleteRecursively();Unit
    }
    @Test fun `active HTML stays plain and remote images never enter study media`() = runBlocking {
        val html = "<script>alert('unsafe')</script><style>body{display:none}</style>" +
            "<img src='https://example.invalid/remote.png' onerror='alert(1)'>"
        val preview = ApkgImporter(context.cacheDir).prepare(
            ByteArrayInputStream(fixture("collection.anki2", frontExtra = html)), "active.apkg")
        try {
            assertTrue(preview.warnings.isNotEmpty())
            val items = preview.items(br.com.pausa.core.EvaluationMode.SELF)
            val hello = items.first { it.prompt == "Hello" }
            assertEquals("Olá", hello.reference)
            assertTrue(hello.accepted.isEmpty())
            assertTrue(items.all { item ->
                listOf(item.prompt, item.reference).all { '<' !in it && "alert" !in it && "display:none" !in it } &&
                    item.media.all { it.path.startsWith("asset-") && "://" !in it.path }
            })
            assertEquals(2, preview.media.size)
        } finally { preview.close() }
    }

    @Test fun `more than fifty thousand cards is rejected and staging is removed`() = runBlocking {
        val bytes = fixture("collection.anki2", cardCount = 50_001)
        val cache = File(context.cacheDir, "card-limit").apply { mkdirs() }
        try {
            val failure = runCatching {
                ApkgImporter(cache).prepare(ByteArrayInputStream(bytes), "too-many.apkg")
            }.exceptionOrNull()
            assertTrue(failure is IllegalArgumentException)
            assertTrue(failure!!.message!!.contains("50 mil"))
            assertTrue(cache.listFiles().isNullOrEmpty())
        } finally { cache.deleteRecursively() }
    }

    private fun fixture(format: String, frontExtra: String = "", cardCount: Int? = null): ByteArray {
        val file = File(context.cacheDir, "fixture-${System.nanoTime()}.db")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE col (crt INTEGER, models TEXT, decks TEXT)")
            db.execSQL("CREATE TABLE notes (id INTEGER, guid TEXT, mid INTEGER, flds TEXT, tags TEXT)")
            db.execSQL("CREATE TABLE cards (id INTEGER, nid INTEGER, did INTEGER, ord INTEGER)")
            val models = """{"1":{"type":0,"flds":[{"name":"Front"},{"name":"Back"}],"tmpls":[{"qfmt":"{{Front}}","afmt":"{{FrontSide}}<hr>{{Back}}"},{"qfmt":"{{Back}}","afmt":"{{Front}}"}]},"2":{"type":1,"flds":[{"name":"Text"},{"name":"Extra"}],"tmpls":[{"qfmt":"{{cloze:Text}}","afmt":"{{cloze:Text}}<br>{{Extra}}"}]}}"""
            db.execSQL("INSERT INTO col VALUES (123, ?, ?)", arrayOf(models, """{"1":{"name":"English"}}"""))
            db.execSQL("INSERT INTO notes VALUES (1, 'guid-basic', 1, ?, '')", arrayOf("Hello [sound:a.mp3]<img src='p.png'>$frontExtra\u001fOlá"))
            db.execSQL("INSERT INTO notes VALUES (2, 'guid-cloze', 2, ?, '')", arrayOf("The sky is {{c1::blue::cor}}.\u001fUma cor."))
            db.execSQL("INSERT INTO notes VALUES (3, 'guid-text', 1, 'Goodbye\u001fAdeus', '')")
            if (cardCount == null) {
                listOf("(1,1,1,0)","(2,1,1,1)","(3,2,1,0)","(4,3,1,0)").forEach { db.execSQL("INSERT INTO cards VALUES $it") }
            } else {
                db.beginTransaction()
                try {
                    db.compileStatement("INSERT INTO cards VALUES (?,1,1,0)").use { statement ->
                        repeat(cardCount) { index -> statement.bindLong(1, index.toLong() + 1); statement.executeInsert() }
                    }
                    db.setTransactionSuccessful()
                } finally { db.endTransaction() }
            }
            if (format.endsWith("21b")) {
                db.execSQL("CREATE TABLE notetypes (id INTEGER, name TEXT, config BLOB)")
                db.execSQL("CREATE TABLE fields (ntid INTEGER, ord INTEGER, name TEXT)")
                db.execSQL("CREATE TABLE templates (ntid INTEGER, ord INTEGER, config BLOB)")
                db.execSQL("CREATE TABLE decks (id INTEGER, name TEXT)")
                db.execSQL("INSERT INTO decks VALUES (1, 'English')")
                for (mid in 1..2) {
                    db.execSQL("INSERT INTO notetypes VALUES (?, 'model', ?)", arrayOf<Any>(mid, byteArrayOf(8, if (mid==2) 1 else 0)))
                    val fields = if(mid==1) listOf("Front","Back") else listOf("Text","Extra")
                    fields.forEachIndexed { i,n -> db.execSQL("INSERT INTO fields VALUES (?, ?, ?)", arrayOf<Any>(mid,i,n)) }
                    val templates = if(mid==1) listOf("{{Front}}" to "{{Back}}", "{{Back}}" to "{{Front}}") else listOf("{{cloze:Text}}" to "{{cloze:Text}}<br>{{Extra}}")
                    templates.forEachIndexed { i,t -> db.execSQL("INSERT INTO templates VALUES (?, ?, ?)", arrayOf<Any>(mid,i,field(1,t.first.toByteArray())+field(2,t.second.toByteArray()))) }
                }
            }
        }
        val modern = format.endsWith("21b")
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun entry(name:String, bytes:ByteArray) { z.putNextEntry(ZipEntry(name));z.write(bytes);z.closeEntry() }
            entry(format, if(modern) Zstd.compress(file.readBytes()) else file.readBytes())
            val media = if(modern) field(1,field(1,"a.mp3".toByteArray()))+field(1,field(1,"p.png".toByteArray())) else """{"0":"a.mp3","1":"p.png"}""".toByteArray()
            entry("media",if(modern) Zstd.compress(media) else media)
            if(modern) entry("meta",byteArrayOf(8,3))
            for(i in 0..1) entry(i.toString(), if(modern) Zstd.compress(byteArrayOf(1,2,3)) else byteArrayOf(1,2,3))
        }
        file.delete()
        return out.toByteArray()
    }
    private fun field(n:Int,b:ByteArray) = byteArrayOf(((n shl 3) or 2).toByte(),b.size.toByte())+b
}
