package br.com.acclivitas.prototype.decks

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.acclivitas.prototype.MainActivity
import br.com.acclivitas.prototype.captureNativeScreenshot
import br.com.acclivitas.prototype.shared.decks.DeckImportPhase
import br.com.pausa.core.StudyAnswer
import java.io.File
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "pt-rBR-w390dp-h844dp", application = ImportTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class DeckJourneyUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app get() = compose.activity.application as ImportTestApplication
    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
        compose.waitForIdle()
    }
    @After fun close() { app.graph.close(); app.testDbFile.delete() }

    @Test fun previewConfirmRevealAndSelfRatingDoNotGrantTime() {
        waitFor { app.graph.repository.state.value != null }
        val repo = app.graph.repository
        val importer = app.graph.deckImports as AndroidDeckImportService
        val sample = File("../../samples/pausa-ingles-demonstracao.apkg")
        importer.prepareInput(sample.name) { sample.inputStream() }
        waitFor { importer.state.value.phase == DeckImportPhase.PREVIEW }
        compose.onNodeWithText("Confirmar importação").performScrollTo().assertIsEnabled()
        assertTrue(repo.decks!!.state.value.isEmpty())
        captureNativeScreenshot(compose.activity, "deck-import-preview-390")
        compose.onNodeWithText("Confirmar importação").performClick()
        waitFor { importer.state.value.phase == DeckImportPhase.COMPLETED }
        compose.onNodeWithText("Ver meus baralhos").performScrollTo().performClick()
        val name = repo.decks!!.state.value.single().name
        compose.onNodeWithText("Estudar $name").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Só estudar").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession != null }
        compose.onNodeWithText("Revelar resposta").performScrollTo().performClick()
        compose.onNodeWithText("Lembrei", useUnmergedTree = true).performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        assertTrue(repo.state.value!!.activeSession!!.answers.single().answer is StudyAnswer.SelfRating)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
        captureNativeScreenshot(compose.activity, "deck-self-rating-390")
        compose.activityRule.scenario.recreate()
        waitFor { compose.onAllNodes(hasText("Próxima questão")).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(1, repo.state.value!!.activeSession!!.answers.size)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }
}
