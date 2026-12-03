package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "pt-rBR-w390dp-h844dp", application = CurriculumTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class MobileCurriculumUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var app: CurriculumTestApplication
    private val repo get() = app.graph.repository

    private fun <T> io(block: suspend () -> T): T {
        val future = CompletableFuture<T>()
        CoroutineScope(Dispatchers.IO).launch {
            try { future.complete(block()) } catch (error: Throwable) { future.completeExceptionally(error) }
        }
        return future.get(30, TimeUnit.SECONDS)
    }

    @Before fun ready() {
        app = compose.activity.application as CurriculumTestApplication
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); repo.state.value != null }
        assertNull(app.graph.startupError.value)
    }

    @After fun close() {
        org.robolectric.RuntimeEnvironment.setFontScale(1f)
        app.graph.close()
        app.testDbFile.delete()
    }

    @Test fun commonTrailNamesTheActualCourseInAllTwentyEightSelections() {
        compose.onNodeWithText("Idiomas").performClick()
        for (language in br.com.pausa.core.StudyLanguage.entries) {
            for (level in language.levels) {
                io { repo.selectLearning(language.code, level) }
                compose.waitForIdle()
                compose.onNodeWithText("Seu caminho").assertIsDisplayed()
                compose.onNodeWithText("${language.label} · $level").assertIsDisplayed()
                if (level == "A1") captureNativeScreenshot(compose.activity, "mobile-curriculum-${language.code}-trail")
            }
        }
    }

    @Test fun englishFeedbackUsesTheCommonPanel() = feedback("en")
    @Test fun spanishFeedbackUsesTheCommonPanel() = feedback("es")
    @Test fun frenchFeedbackUsesTheCommonPanel() = feedback("fr")
    @Test fun italianFeedbackUsesTheCommonPanel() = feedback("it")
    @Test fun germanFeedbackUsesTheCommonPanel() = feedback("de")
    @Test fun japaneseFeedbackUsesTheCommonPanel() = feedback("ja")
    @Test fun koreanFeedbackUsesTheCommonPanel() = feedback("ko")

    @Test fun authorizedBalloonPreservesTheAnswerAndRecordsHelpBeforeRevealing() {
        val initial = prepareSession("en", false)
        tap("Continuar lição")
        compose.onNodeWithContentDescription("Consultar Hello").performScrollTo().performClick()
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); compose.onAllNodesWithText("Olá").fetchSemanticsNodes().isNotEmpty() }
        assertEquals("ASSISTED", io { repo.learningEvidence!!.sessionAssistance(initial.id, initial.items.first().id) })
        val answer = initial.items.first().options[initial.items.first().correctIndex]
        compose.onNodeWithText(answer).performTouchInput { click() }
        compose.onNodeWithText("Olá").assertDoesNotExist()
        compose.onNodeWithText(answer).assertIsNotSelected()
        tap(answer)
        tap("Conferir resposta")
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); compose.onAllNodesWithText("INGLÊS").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Consultar Hello").performScrollTo().performClick()
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); compose.onAllNodesWithText("Olá").fetchSemanticsNodes().isNotEmpty() }
        captureNativeScreenshot(compose.activity, "mobile-curriculum-en-feedback-tooltip", dialog = true)
        assertEquals(initial.items, repo.state.value!!.activeSession!!.items)
        assertEquals(1, repo.state.value!!.activeSession!!.answers.size)
    }

    @Test fun choosingTheCurrentLanguagePreservesItsLevel() {
        io { repo.selectLearning("de", "B2") }
        tap("Idiomas")
        tap("Alemão · B2")
        tap("Alemão")
        compose.onNodeWithText("Alemão · B2").assertIsDisplayed()
        assertEquals("B2", repo.state.value!!.settings.learningLevel)
    }

    @Test fun spanishCardsRevealRevisitAndRestoreWithoutCompletingPreparation() {
        io {
            repo.selectLearning("es", "A1")
            val guided = repo.guidedLearning!!
            val target = br.com.acclivitas.prototype.shared.data.GuidedTarget.Foundation("es")
            var state = guided.load(br.com.pausa.core.Profile.DEMO, target)
            while (!state.complete) {
                val entry = state.plan.entries[state.nextIndex]
                state = guided.advance(state.profile, target, entry.id,
                    entry.question?.let { it.options.indexOf(it.answer) }).state
            }
        }
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Começar").performClick()
        compose.waitUntil(20_000) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodesWithText("Revelar tradução").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Revelar tradução").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("olá").assertExists()
        compose.onNodeWithText("Rever").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Buenos días").assertExists()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(20_000) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodesWithText("Buenos días").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Buenos días").assertExists()
        compose.onNodeWithText("bom dia").assertDoesNotExist()
        assertNull(repo.state.value!!.activeSession)
        assertTrue(repo.state.value!!.sessions.isEmpty())
    }

    @Config(qualifiers = "pt-rBR-w320dp-h800dp-night")
    @Test fun japaneseAuthoredCardAndReadingRemainReachableWithDoubleText() = cjkCard("ja")

    @Config(qualifiers = "pt-rBR-w320dp-h800dp")
    @Test fun koreanAuthoredCardAndReadingRemainReachableWithDoubleText() = cjkCard("ko")

    private fun cjkCard(language: String) {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        val catalog = repo.catalog as br.com.acclivitas.prototype.shared.data.CurriculumCatalog
        val vocabulary = io {
            repo.selectLearning(language, "A1")
            val guided = repo.guidedLearning!!
            val target = br.com.acclivitas.prototype.shared.data.GuidedTarget.Foundation(language)
            var state = guided.load(br.com.pausa.core.Profile.DEMO, target)
            while (!state.complete) {
                val entry = state.plan.entries[state.nextIndex]
                state = guided.advance(state.profile, target, entry.id,
                    entry.question?.let { it.options.indexOf(it.answer) }).state
            }
            catalog.unit(catalog.courses.first { it.language == language }.units.first().id).lessons.first().guided.entries.first().vocabulary.first()
        }
        tap("Continuar lição")
        captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-entry-320-font200", dialog = true)
        tap("Começar")
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); compose.onAllNodesWithText("Revelar tradução").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(vocabulary[1]).assertDoesNotExist()
        compose.onAllNodesWithContentDescription("Consultar ${vocabulary[0]}").assertCountEquals(1)
        captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-card-front-320-font200")
        tap("Revelar tradução")
        compose.onNodeWithText(vocabulary[1]).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Leitura de apoio: ${vocabulary[2]}").assertExists()
        compose.onNodeWithText("Seguir").assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-card-back-320-font200")
        assertNull(repo.state.value!!.activeSession)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }

    private fun prepareSession(language: String, modern: Boolean): br.com.acclivitas.prototype.shared.data.StudySession {
        val catalog = repo.catalog as br.com.acclivitas.prototype.shared.data.CurriculumCatalog
        val lesson = catalog.courses.first { it.language == language }.units.first().lessons.first()
        return io {
            repo.selectLearning(language, "A1")
            val guided = repo.guidedLearning!!
            for (target in listOf(
                br.com.acclivitas.prototype.shared.data.GuidedTarget.Foundation(language),
                br.com.acclivitas.prototype.shared.data.GuidedTarget.Lesson(lesson.id))) {
                var state = guided.load(br.com.pausa.core.Profile.DEMO, target)
                while (!state.complete) {
                    val entry = state.plan.entries[state.nextIndex]
                    state = guided.advance(state.profile, target, entry.id,
                        entry.question?.let { it.options.indexOf(it.answer) }, "Minha prática.").state
                }
            }
            repo.startStudy(br.com.acclivitas.prototype.shared.data.StartStudy(
                br.com.pausa.core.StudySource.Lesson(lesson.id), useWrittenAlternatives = true, curriculumMobilePresentation = modern))
        }
    }

    @Config(qualifiers = "pt-rBR-w320dp-h800dp-night")
    @Test fun japaneseCorrectFeedbackKeepsTheEvidenceReadableWithDoubleText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        feedback("ja", "-320-font200")
    }
    @Config(qualifiers = "pt-rBR-w320dp-h800dp")
    @Test fun koreanCorrectFeedbackKeepsTheEvidenceReadableWithDoubleText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        feedback("ko", "-320-font200")
    }
    private fun feedback(language: String, suffix: String = "") {
        val initial = prepareSession(language, false)
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.waitForIdle()
        val label = br.com.pausa.core.StudyLanguage.from(language).label.uppercase().let { if (language in listOf("ja", "ko")) "$it · trecho" else it }
        compose.onNodeWithText(label).assertDoesNotExist()
        val item = initial.items.first()
        compose.onNodeWithText(item.options[item.correctIndex]).performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").assertIsDisplayed().performClick()
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText(label).assertIsDisplayed()
        if (language in listOf("ja", "ko")) {
            compose.onNodeWithText(label).assertExists()
            compose.onNodeWithText(if (language == "ja") "おはようございます" else "반가워요").assertExists()
        } else compose.onNodeWithText(item.explanation).assertExists()
        val question = br.com.acclivitas.prototype.shared.presentation.presentStudyQuestion(item).title
        compose.onNodeWithText(question).assertExists()
        captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-feedback$suffix")
        if (suffix.isNotEmpty()) {
            compose.onNodeWithText(if (language == "ja") "おはようございます" else "반가워요").performScrollTo().assertIsDisplayed()
            captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-evidence$suffix")
        }
        assertEquals(initial.items, repo.state.value!!.activeSession!!.items)
        assertEquals(0L, repo.state.value!!.activeSession!!.grantedMs)
    }
    @Config(qualifiers = "pt-rBR-w320dp-h800dp-night")
    @Test fun japaneseFeedbackAndReviewKeepTheQuestionWithDoubleText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        reviewJourney("ja")
    }

    @Config(qualifiers = "pt-rBR-w320dp-h800dp")
    @Test fun koreanLessonReviewsErrorsAndKeepsTheInitialScore() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        reviewJourney("ko")
    }

    @Config(qualifiers = "pt-rBR-w320dp-h800dp-night")
    @Test fun germanReviewAndResultRemainUsableAtTwoHundredPercent() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        reviewJourney("de")
    }

    private fun tap(label: String) {
        val node = compose.onNodeWithText(label)
        if (!node.isDisplayed()) node.performScrollTo()
        node.performClick()
        compose.waitForIdle()
    }

    private fun reviewJourney(language: String) {
        val initial = prepareSession(language, true)
        tap("Continuar lição")
        for ((index, item) in initial.items.withIndex()) {
            if (item.kind == br.com.pausa.core.ExerciseKind.CHOICE) {
                tap(item.options[if (index == 0) (item.correctIndex + 1) % item.options.size else item.correctIndex])
            } else compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(item.accepted.first())
            tap("Conferir resposta")
            compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); repo.state.value!!.activeSession!!.answers.size == index + 1 }
            if (index == 0) {
                val languageLabel = br.com.pausa.core.StudyLanguage.from(language).label.uppercase().let {
                    if (language in listOf("ja", "ko")) "$it · trecho" else it
                }
                compose.waitUntil(20_000) {
                    shadowOf(Looper.getMainLooper()).idle()
                    compose.onAllNodesWithText(languageLabel).fetchSemanticsNodes().isNotEmpty()
                }
                compose.waitForIdle()
                val question = br.com.acclivitas.prototype.shared.presentation.presentStudyQuestion(item).title
                compose.onNodeWithText(question).assertExists()
                compose.onNodeWithText("Você marcou").assertExists()
                compose.onNodeWithText(item.options[(item.correctIndex + 1) % item.options.size]).assertExists()
                captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-error")
                if (language in listOf("ja", "ko")) {
                    compose.onNodeWithText(if (language == "ja") "おはようございます" else "반가워요").assertExists()
                    tap("Ler diálogo e notas")
                    captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-expanded")
                    tap("Ler diálogo e notas")
                }
                if (compose.onAllNodesWithText("Ler texto completo").fetchSemanticsNodes().isNotEmpty()) {
                    tap("Ler texto completo")
                    captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-expanded")
                }
            }
            tap(if (index == initial.items.lastIndex) "Rever questões" else "Próxima questão")
            compose.waitUntil(20_000) {
                shadowOf(Looper.getMainLooper()).idle()
                repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1
            }
            compose.waitForIdle()
        }
        val reviewed = repo.state.value!!.activeSession!!
        assertEquals(br.com.acclivitas.prototype.shared.data.MobileCurriculumPhase.REVIEW, reviewed.preparation!!.mobileProgress!!.phase)
        assertEquals(4, reviewed.score)
        val originals = reviewed.answers
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        val item = reviewed.items.first()
        tap(item.options[item.correctIndex])
        tap("Conferir resposta")
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); repo.state.value!!.activeSession!!.preparation!!.mobileProgress!!.phase == br.com.acclivitas.prototype.shared.data.MobileCurriculumPhase.REVIEW_FEEDBACK }
        compose.onNodeWithText("Nota mantida · sem novo bônus.").assertExists()
        if (language in listOf("ja", "ko")) {
            compose.onNodeWithText(if (language == "ja") "おはようございます" else "반가워요").assertIsDisplayed()
        }
        captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-review")
        tap("Ver resultado")
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); repo.state.value!!.activeSession!!.isResultReady }
        compose.waitForIdle()
        compose.onNodeWithText("4/5").assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "mobile-curriculum-$language-result")
        val result = repo.state.value!!.activeSession!!
        assertTrue(result.isResultReady)
        assertEquals(originals, result.answers)
        assertEquals(reviewed.grantedMs, result.grantedMs)
        assertEquals(1, repo.state.value!!.bonusGrants.size)
        tap("Ver respostas")
        tap("Voltar ao resultado")
        assertEquals(originals, repo.state.value!!.activeSession!!.answers)
        assertEquals(1, repo.state.value!!.bonusGrants.size)
    }

}
