package br.com.acclivitas.prototype.decks

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import br.com.acclivitas.prototype.TestApplication
import br.com.acclivitas.prototype.shared.data.*
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.decks.*
import br.com.pausa.core.*
import java.io.ByteArrayInputStream
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

class ImportTestApplication : TestApplication() {
    override fun createRepository(database: AcclivitasDatabase): StudyRepository = RoomStudyRepository(database,
        LocalStudyCatalog(PackagedCurriculumCatalog(), RoomDeckRepository(database, testClock)), clock = testClock)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = ImportTestApplication::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class DeckImportIntegrationTest {
    private lateinit var app: ImportTestApplication
    private lateinit var service: AndroidDeckImportService
    private val sample = File("../../samples/pausa-ingles-demonstracao.apkg")

    @Before fun ready() {
        app = ApplicationProvider.getApplicationContext()
        await { app.graph.repository.state.value != null || app.graph.startupError.value != null }
        assertNull(app.graph.startupError.value)
        service = AndroidDeckImportService(app, app.graph.repository, app.graph.repository.decks!!)
    }
    @After fun close() { service.close(); app.graph.close(); app.testDbFile.delete() }
    private fun await(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (!condition() && System.currentTimeMillis() < deadline) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        assertTrue(condition())
    }
    private fun <T> io(block: suspend () -> T): T {
        val future = CompletableFuture<T>()
        CoroutineScope(Dispatchers.IO).launch { try { future.complete(block()) } catch (error: Throwable) { future.completeExceptionally(error) } }
        return future.get(15, TimeUnit.SECONDS)
    }
    private fun preview() {
        service.prepareInput(sample.name) { sample.inputStream() }
        await { service.state.value.phase in listOf(DeckImportPhase.PREVIEW, DeckImportPhase.FAILED) }
        assertEquals(service.state.value.message, DeckImportPhase.PREVIEW, service.state.value.phase)
    }
    private fun publish(mode: EvaluationMode) {
        service.publish(DeckImportOptions(mode))
        await { service.state.value.phase == DeckImportPhase.COMPLETED || service.state.value.message != null }
        assertEquals(service.state.value.message, DeckImportPhase.COMPLETED, service.state.value.phase)
    }

    @Test fun previewReimportAndSelfRatingPreserveLibraryHistoryAndSingleGrant() {
        val repo = app.graph.repository
        val decks = repo.decks!!
        preview()
        assertEquals(5, service.state.value.preview!!.cardCount)
        assertTrue(decks.state.value.isEmpty())
        assertTrue(repo.state.value!!.sessions.isEmpty())
        publish(EvaluationMode.SELF)
        val id = decks.state.value.single().id
        val self = io { repo.startStudy(StartStudy(StudySource.Deck(id), countForBalance = true)) }
        assertFalse(self.rewardEligible)
        io { self.items.forEach { repo.submitAnswer(self.id, it.id, StudyAnswer.SelfRating(true)); repo.acknowledgeFeedback(self.id, it.id) } }
        assertEquals(0L, repo.state.value!!.activeSession!!.grantedMs)
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
        preview()
        assertTrue(service.state.value.preview!!.replacesExisting)
        publish(EvaluationMode.VERIFIED)
        assertEquals(id, decks.state.value.single().id)
        assertEquals(1, decks.state.value.size)
        val history = io { repo.refresh() }.sessions.first { it.id == self.id }
        assertEquals(EvaluationMode.SELF, history.evaluationMode)
        assertTrue(history.items.all { it.kind == ExerciseKind.FLASHCARD })
        val verified = io { repo.startStudy(StartStudy(StudySource.Deck(id))) }
        assertEquals(5, verified.items.size)
        assertEquals(5, verified.items.map { it.id }.distinct().size)
        verified.items.flatMap { it.media }.forEach { assertTrue(File(app.filesDir, it.path).isFile) }
        io { verified.items.forEach { repo.submitAnswer(verified.id, it.id, StudyAnswer.Text(it.accepted.first())); repo.acknowledgeFeedback(verified.id, it.id) } }
        assertEquals(1, repo.state.value!!.bonusGrants.size)
        assertEquals(90_000L, repo.state.value!!.budget.remainingMs)
        service.prepareInput("broken.apkg") { ByteArrayInputStream(byteArrayOf(1, 2)) }
        await { service.state.value.phase == DeckImportPhase.FAILED }
        assertEquals(1, decks.state.value.size)
        assertEquals(90_000L, io { repo.refresh() }.budget.remainingMs)
    }

    @Test fun selectedFieldsControlPublishedQuestionsAndInvalidMappingKeepsPreviewUnpublished() {
        val decks = app.graph.repository.decks!!
        preview()
        val previewId = service.state.value.preview!!.id
        assertEquals(listOf("English", "Português"), service.state.value.preview!!.fields)
        service.publish(DeckImportOptions(EvaluationMode.VERIFIED, "missing", "English"))
        await { service.state.value.phase == DeckImportPhase.PREVIEW && service.state.value.message != null }
        assertEquals(previewId, service.state.value.preview!!.id)
        assertTrue(decks.state.value.isEmpty())

        service.publish(DeckImportOptions(EvaluationMode.VERIFIED, "Português", "English"))
        await { service.state.value.phase == DeckImportPhase.COMPLETED || service.state.value.message != null }
        assertEquals(service.state.value.message, DeckImportPhase.COMPLETED, service.state.value.phase)
        val entry = io { decks.studyEntry(decks.state.value.single().id)!! }
        val red = entry.items.single { it.prompt == "vermelho" }
        assertEquals("red", red.reference)
        assertEquals(listOf("red"), red.accepted)
        assertEquals("back", red.media.single().side)
        assertEquals("image", red.media.single().kind)
        assertTrue(File(app.filesDir, red.media.single().path).isFile)
        assertTrue(app.graph.repository.state.value!!.sessions.isEmpty())
        assertTrue(app.graph.repository.state.value!!.bonusGrants.isEmpty())
    }

    @Test fun changingProfileDuringPreviewCannotPublishIntoAnotherProfileAndCancelCleansStage() {
        val repo = app.graph.repository
        preview()
        io { repo.changeProfile(Profile.NORMAL) }
        service.publish(DeckImportOptions())
        await { service.state.value.phase == DeckImportPhase.PREVIEW && service.state.value.message != null }
        assertTrue(repo.decks!!.state.value.isEmpty())
        service.cancel()
        await { app.cacheDir.listFiles().orEmpty().none { it.name.startsWith("anki-stage-") } }
        assertEquals(DeckImportPhase.IDLE, service.state.value.phase)
        assertTrue(io { repo.changeProfile(Profile.DEMO) }.bonusGrants.isEmpty())
        assertTrue(repo.decks!!.state.value.isEmpty())
    }
}
