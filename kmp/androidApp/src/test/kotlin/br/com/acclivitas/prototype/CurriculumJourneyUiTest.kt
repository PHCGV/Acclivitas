package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import br.com.acclivitas.prototype.shared.data.GuidedTarget
import br.com.acclivitas.prototype.shared.data.PackagedCurriculumCatalog
import br.com.acclivitas.prototype.shared.data.StudyCatalog
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

class CurriculumTestApplication : TestApplication() {
    @Volatile var failUnits = false
    override fun createRepository(database: br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase): br.com.acclivitas.prototype.shared.data.StudyRepository {
        val base = PackagedCurriculumCatalog()
        val content = object : br.com.acclivitas.prototype.shared.data.CurriculumCatalog by base {
            override suspend fun unit(id: String): br.com.acclivitas.prototype.shared.data.CurriculumUnit {
                check(!failUnits) { "Conteúdo indisponível. Tente abrir novamente." }
                return base.unit(id)
            }
        }
        return br.com.acclivitas.prototype.shared.data.RoomStudyRepository(database,
            br.com.acclivitas.prototype.shared.decks.LocalStudyCatalog(content,
                br.com.acclivitas.prototype.shared.decks.RoomDeckRepository(database)), testClock,
            beforeNormalRenewal = { generation ->
                br.com.acclivitas.prototype.shared.data.recordLegacyNormalPracticeGeneration(this, generation)
            })
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "pt-rBR-w390dp-h844dp", application = CurriculumTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class CurriculumJourneyUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var app: CurriculumTestApplication
    private val repo get() = app.graph.repository

    @Before fun ready() {
        app = compose.activity.application as CurriculumTestApplication
        waitFor { repo.state.value != null || app.graph.startupError.value != null }
        assertNull(app.graph.startupError.value)
    }

    @After fun close() { app.graph.close(); app.testDbFile.delete() }

    private fun <T> io(block: suspend () -> T): T {
        val future = CompletableFuture<T>()
        CoroutineScope(Dispatchers.IO).launch {
            try { future.complete(block()) } catch (error: Throwable) { future.completeExceptionally(error) }
        }
        return future.get(15, TimeUnit.SECONDS)
    }

    private fun SemanticsNodeInteraction.scrollIfNeeded(): SemanticsNodeInteraction = if (isDisplayed()) this else performScrollTo()

    private fun finishVocabularyCards() {
        while (compose.onAllNodesWithText("Revelar tradução").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Revelar tradução").performClick()
            compose.waitForIdle()
            compose.onNodeWithText("Seguir").performClick()
            compose.waitForIdle()
        }
    }

    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(15_000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
        compose.waitForIdle()
    }

    @Test fun italianVocabularyAndOwnContextReachTheActualUiBeforePractice() = teachingVocabulary("mirofish-it-teaching-390")

    @Config(qualifiers = "pt-rBR-w360dp-h800dp-night")
    @Test fun teachingVocabularyAndExplanationRemainReachableAtTwoHundredPercentText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        try {
            compose.activityRule.scenario.recreate()
            teachingVocabulary("mirofish-it-teaching-dark-font200-360")
        } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    }

    private fun teachingVocabulary(capture: String) {
        // Fixture preparation, not a simulated learner: stage only the prerequisite to reproduce the export defect.
        io {
            repo.selectLearning("it", "A1")
            val guided = repo.guidedLearning!!
            val target = GuidedTarget.Foundation("it")
            var state = guided.load(br.com.pausa.core.Profile.DEMO, target)
            while (!state.complete) {
                val entry = state.plan.entries[state.nextIndex]
                state = guided.advance(br.com.pausa.core.Profile.DEMO, target, entry.id,
                    entry.question?.let { it.options.indexOf(it.answer) }).state
            }
        }
        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Continuar lição").scrollIfNeeded().performClick()
        compose.onNodeWithText("Começar").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Palavras e expressões desta lição")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Ver vocabulário completo").scrollIfNeeded().performClick()
        compose.onNodeWithText("Buongiorno / Buonasera · bom dia / boa tarde ou noite ao chegar").scrollIfNeeded().assertIsDisplayed()
        captureNativeScreenshot(compose.activity, capture)
        finishVocabularyCards()
        compose.onNodeWithText("Buongiorno, mi chiamo Luca.").scrollIfNeeded().assertIsDisplayed()
        compose.onNodeWithText("Apresentação na aula").scrollIfNeeded().assertIsDisplayed()
        compose.onNodeWithText("Ir para a atividade").scrollIfNeeded().performClick()
        compose.onNodeWithText("Na rua, à noite", substring = true).scrollIfNeeded().assertIsDisplayed()
        captureNativeScreenshot(compose.activity, capture + "-practice")
        compose.onNodeWithContentDescription("Opções da lição").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Explicação da etapa")).fetchSemanticsNodes().isNotEmpty() }
        captureNativeScreenshot(compose.activity, capture + "-explanation", dialog = true)
        compose.onNodeWithText("Buongiorno / Buonasera · bom dia / boa tarde ou noite ao chegar").scrollIfNeeded().assertIsDisplayed()
        compose.onNodeWithText("Voltar à prática").performClick()
        assertTrue(repo.state.value!!.sessions.isEmpty())
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }

    @Test fun languageSelectionUsesPackagedCoursesAndPersistsWithoutCreatingAssessment() {
        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Inglês · A1").performClick()
        compose.onNodeWithText("Japonês").performClick()
        waitFor { repo.state.value!!.settings.learningLanguage == "ja" }
        compose.onNodeWithText("Japonês · A1").assertIsDisplayed()
        compose.onNodeWithText("Aprender escrita").scrollIfNeeded().assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "curriculum-ja-trail-390")
        compose.onNodeWithText("Japonês · A1").scrollIfNeeded().performClick()
        compose.onNodeWithText("Coreano").scrollIfNeeded().performClick()
        waitFor { repo.state.value!!.settings.learningLanguage == "ko" }
        compose.onNodeWithText("Coreano · A1").assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "curriculum-ko-trail-390")
        compose.activityRule.scenario.recreate()
        waitFor { repo.state.value!!.settings.learningLanguage == "ko" }
        assertTrue(repo.state.value!!.sessions.isEmpty())
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
    }

    @Test fun realEnglishLessonPassesGuidanceAssessmentFinalFeedbackAndSingleBonus() = realLesson("en")
    @Test fun realSpanishLesson() = realLesson("es")
    @Test fun realFrenchLesson() = realLesson("fr")
    @Test fun realItalianLesson() = realLesson("it")
    @Test fun realGermanLesson() = realLesson("de")
    @Test fun realJapaneseLesson() = realLesson("ja")
    @Test fun realKoreanLesson() = realLesson("ko")

    private fun realLesson(language: String) {
        io { repo.selectLearning(language, "A1") }
        waitFor { repo.state.value!!.settings.learningLanguage == language }
        val curriculum = repo.catalog as br.com.acclivitas.prototype.shared.data.CurriculumCatalog
        val lessonId = curriculum.courses.first { it.language == language }.units.first().lessons.first().id
        val guided = repo.guidedLearning!!
        val profile = repo.state.value!!.budget.profile
        if (language in listOf("ja", "ko")) completeWritingViaUi(language) else io {
            val target = GuidedTarget.Foundation(language)
            var state = guided.load(profile, target)
            while (!state.complete) {
                val entry = state.plan.entries[state.nextIndex]
                state = guided.advance(profile, target, entry.id,
                    entry.question?.let { it.options.indexOf(it.answer) }, "Minha prática").state
            }
        }
        if (language == "en") {
            // Preserve UI coverage for persisted sessions created before the mobile redesign.
            io {
                val target = GuidedTarget.Lesson(lessonId)
                var state = guided.load(profile, target)
                while (!state.complete) {
                    val entry = state.plan.entries[state.nextIndex]
                    state = guided.advance(profile, target, entry.id, entry.question?.let { it.options.indexOf(it.answer) }, "Minha prática").state
                }
                repo.startStudy(br.com.acclivitas.prototype.shared.data.StartStudy(br.com.pausa.core.StudySource.Lesson(lessonId), useWrittenAlternatives = true))
            }
            compose.onNodeWithText("Continuar lição").scrollIfNeeded().performClick()
        } else {
            compose.onNodeWithText("Continuar lição").scrollIfNeeded().performClick()
            compose.onNodeWithText("Começar").scrollIfNeeded().performClick()
            waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Preparação · sem nota ou bônus")).fetchSemanticsNodes().isNotEmpty() }
            assertNull(repo.state.value!!.activeSession)
            assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
            val target = GuidedTarget.Lesson(lessonId)
            var state = io { guided.load(profile, target) }
            captureNativeScreenshot(compose.activity, "catalog-$language-preparation-390")
            while (!state.complete) {
                val entry = state.plan.entries[state.nextIndex]
                if (entry.phase == "guided") {
                    finishVocabularyCards()
                    compose.onNodeWithText("Ir para a atividade").scrollIfNeeded().performClick()
                }
                val question = entry.question!!
                compose.onNodeWithText(question.answer).scrollIfNeeded().performClick()
                compose.onNodeWithText("Conferir").scrollIfNeeded().performClick()
                val previous = state.nextIndex
                waitFor { io { guided.load(profile, target).nextIndex } > previous }
                compose.onNodeWithText("Continuar").scrollIfNeeded().performClick()
                state = io { guided.load(profile, target) }
            }
        }
        waitFor { repo.state.value!!.activeSession != null }
        val session = repo.state.value!!.activeSession!!
        assertEquals(lessonId, session.sourceId)
        assertTrue(session.items.none { it.kind == ExerciseKind.LISTEN || it.kind == ExerciseKind.SPEAK })
        captureNativeScreenshot(compose.activity, "catalog-$language-assessment-390")
        for ((index, item) in session.items.withIndex()) {
            if (item.kind == ExerciseKind.CHOICE) {
                compose.onNodeWithText(item.options[item.correctIndex]).scrollIfNeeded().performClick()
            } else {
                compose.onNodeWithText("Sua resposta").scrollIfNeeded().performTextInput(item.accepted.first())
            }
            compose.onNodeWithText("Conferir resposta").scrollIfNeeded().performClick()
            waitFor { repo.state.value!!.activeSession!!.answers.size == index + 1 }
            if (index == session.items.lastIndex) {
                assertFalse(repo.state.value!!.activeSession!!.isResultReady)
                compose.onNodeWithText("Ver resultado").scrollIfNeeded().performClick()
            } else compose.onNodeWithText("Próxima questão").scrollIfNeeded().performClick()
            waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1 }
        }
        assertTrue(repo.state.value!!.activeSession!!.isResultReady)
        assertEquals(1, repo.state.value!!.bonusGrants.size)
        assertEquals(90_000L, repo.state.value!!.budget.remainingMs)
        captureNativeScreenshot(compose.activity, "catalog-$language-result-390")
    }

    private fun completeWritingViaUi(language: String) {
        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Aprender escrita").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Da forma ao sentido")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Continuar etapa").scrollIfNeeded().performClick()
        val guided = repo.guidedLearning!!
        val target = GuidedTarget.Foundation(language)
        var state = io { guided.load(br.com.pausa.core.Profile.DEMO, target) }
        while (!state.complete) {
            val entry = state.plan.entries[state.nextIndex]
            if (entry.phase == "guided") compose.onNodeWithText("Ir para a atividade").scrollIfNeeded().performClick()
            compose.onNodeWithText(entry.question!!.answer).scrollIfNeeded().performClick()
            compose.onNodeWithText("Conferir").scrollIfNeeded().performClick()
            val previous = state.nextIndex
            waitFor { io { guided.load(br.com.pausa.core.Profile.DEMO, target).nextIndex } > previous }
            compose.onNodeWithText("Continuar").scrollIfNeeded().performClick()
            state = io { guided.load(br.com.pausa.core.Profile.DEMO, target) }
        }
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Voltar à trilha")).fetchSemanticsNodes().isNotEmpty() }
        captureNativeScreenshot(compose.activity, "catalog-$language-writing-complete-390")
        assertTrue(repo.state.value!!.sessions.isEmpty())
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        compose.onNodeWithText("Voltar à trilha").scrollIfNeeded().performClick()
    }

    @Test fun allSevenLanguagesAndFourLevelsUseTheRealCompositionAndSurviveRecreation() {
        val catalog = repo.catalog as br.com.acclivitas.prototype.shared.data.CurriculumCatalog
        assertNotNull(repo.decks)
        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Inglês · A1").performClick()
        catalog.courses.forEach { compose.onNodeWithText(it.label).scrollIfNeeded().assertIsDisplayed() }
        captureNativeScreenshot(compose.activity, "catalog-all-languages-selector-390", dialog = true)
        compose.onNodeWithText("Concluir").performClick()
        for (course in catalog.courses) {
            for (level in listOf("A1", "A2", "B1", "B2")) {
                val current = repo.state.value!!.settings
                val label = catalog.courses.first { it.language == current.learningLanguage }.label
                if (current.learningLanguage != course.language) {
                    compose.onNodeWithText("$label · ${current.learningLevel}").scrollIfNeeded().performClick()
                    compose.onNodeWithText(course.label).scrollIfNeeded().performClick()
                    waitFor { repo.state.value!!.settings.learningLanguage == course.language }
                }
                if (repo.state.value!!.settings.learningLevel != level) {
                    compose.onNodeWithText("${course.label} · ${current.learningLevel}").scrollIfNeeded().performClick()
                    compose.onNodeWithText(level).scrollIfNeeded().performClick()
                }
                waitFor { repo.state.value!!.settings.learningLanguage == course.language && repo.state.value!!.settings.learningLevel == level }
                compose.onNodeWithText("${course.label} · $level").assertIsDisplayed()
            }
            captureNativeScreenshot(compose.activity, "catalog-${course.language}-b2-trail-390")
            compose.activityRule.scenario.recreate()
            waitFor { repo.state.value!!.settings.learningLanguage == course.language }
            compose.onNodeWithText("${course.label} · B2").assertIsDisplayed()
        }
        assertTrue(repo.state.value!!.sessions.isEmpty())
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }

    @Test fun failedUnitCanBeReopenedWithoutStartingAnAssessmentOrFallingBackToEnglish() {
        io { repo.selectLearning("fr", "A1") }
        compose.onNodeWithText("Idiomas").performClick()
        val course = (repo.catalog as br.com.acclivitas.prototype.shared.data.CurriculumCatalog).courses.first { it.language == "fr" }
        app.failUnits = true
        compose.onNodeWithContentDescription("Abrir Lição 1 · Unidade 1").scrollIfNeeded().performClick()
        compose.onNodeWithText("Começar").performClick()
        waitFor { compose.onAllNodesWithText("Conteúdo indisponível. Tente abrir novamente.").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Conteúdo indisponível. Tente abrir novamente.").assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "catalog-resource-error-390", dialog = true)
        app.failUnits = false
        compose.onNodeWithText("Tentar novamente").performClick()
        val pending = io { repo.guidedLearning!!.pendingForLesson(br.com.pausa.core.Profile.DEMO, course.units.first().lessons.first().id) }!!
        val title = pending.plan.entries[pending.nextIndex].title
        waitFor { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(title).scrollIfNeeded().assertIsDisplayed()
        assertEquals("fr", repo.state.value!!.settings.learningLanguage)
        assertTrue(repo.state.value!!.sessions.isEmpty())
    }

    @Config(qualifiers = "pt-rBR-w360dp-h800dp-night")
    @Test fun fullCatalogSelectorAndKoreanTrailRemainReachableAtTwoHundredPercentText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        try {
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("Idiomas").performClick()
            compose.onNodeWithText("Inglês · A1").scrollIfNeeded().performClick()
            for (label in listOf("Inglês", "Espanhol", "Francês", "Italiano", "Alemão", "Japonês", "Coreano")) {
                compose.onNodeWithText(label).scrollIfNeeded().assertIsDisplayed()
            }
            captureNativeScreenshot(compose.activity, "catalog-selector-dark-font200-360", dialog = true)
            compose.onNodeWithText("Coreano").scrollIfNeeded().performClick()
            waitFor { repo.state.value!!.settings.learningLanguage == "ko" }
            compose.onNodeWithText("Aprender escrita").scrollIfNeeded().assertIsDisplayed()
            captureNativeScreenshot(compose.activity, "catalog-ko-trail-dark-font200-360")
        } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    }

    @Test fun authoredApplicationSavesItsTextAndRubricWithoutChangingAssessmentOrBalance() = authoredApplication("catalog-unit-application-390")

    @Config(qualifiers = "pt-rBR-w360dp-h800dp-night")
    @Test fun authoredApplicationRemainsUsableInDarkThemeAtTwoHundredPercentText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        try {
            compose.activityRule.scenario.recreate()
            authoredApplication("catalog-unit-application-dark-font200-360")
        } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    }

    private fun authoredApplication(capture: String) {
        val catalog = repo.catalog as br.com.acclivitas.prototype.shared.data.CurriculumCatalog
        val ref = catalog.courses.first { it.language == "en" }.units.first()
        io {
            val guided = repo.guidedLearning!!
            val targets = listOf(GuidedTarget.Foundation("en")) + ref.lessons.map { GuidedTarget.Lesson(it.id) }
            for (target in targets) {
                var state = guided.load(br.com.pausa.core.Profile.DEMO, target)
                while (!state.complete) {
                    val entry = state.plan.entries[state.nextIndex]
                    state = guided.advance(br.com.pausa.core.Profile.DEMO, target, entry.id,
                        entry.question?.let { it.options.indexOf(it.answer) }, "Minha prática").state
                }
                if (target is GuidedTarget.Lesson) {
                    var session = repo.startStudy(br.com.acclivitas.prototype.shared.data.StartStudy(
                        br.com.pausa.core.StudySource.Lesson(target.lessonId), false, useWrittenAlternatives = true))
                    for (item in session.items) {
                        val response = if (item.kind == ExerciseKind.CHOICE) StudyAnswer.Choice(item.correctIndex) else StudyAnswer.Text(item.accepted.first())
                        repo.submitAnswer(session.id, item.id, response)
                        session = repo.acknowledgeFeedback(session.id, item.id)
                    }
                }
            }
        }
        val before = repo.state.value!!
        compose.onNodeWithText("Idiomas").performClick()
        waitFor { compose.onAllNodesWithText("Aplicar o que aprendi").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Aplicar o que aprendi").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).scrollIfNeeded().performTextInput("My own introduction for this practice.")
        compose.onAllNodes(androidx.compose.ui.test.isToggleable())[0].scrollIfNeeded().performClick()
        compose.activityRule.scenario.recreate()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("My own introduction for this practice.")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("My own introduction for this practice.").scrollIfNeeded().assertIsDisplayed()
        captureNativeScreenshot(compose.activity, capture)
        compose.onNodeWithText("Salvar produção").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Produção salva neste perfil.")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Produção salva neste perfil.").scrollIfNeeded().assertIsDisplayed()
        val saved = io { repo.guidedLearning!!.applications.load(br.com.pausa.core.Profile.DEMO, ref.id) }
        assertEquals(setOf(0), saved.response.checkedCriteria)
        assertEquals(before.budget, repo.state.value!!.budget)
        assertEquals(before.sessions, repo.state.value!!.sessions)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }

    @Test fun japaneseExplorationAndRetryDoNotCreateAssessmentOrGrant() {
        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Inglês · A1").performClick()
        compose.onNodeWithText("Japonês").performClick()
        waitFor { repo.state.value!!.settings.learningLanguage == "ja" }
        compose.onNodeWithText("Aprender escrita").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Entender a escrita")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Entender a escrita").assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "curriculum-ja-writing-map-390")
        compose.onNodeWithText("Continuar etapa").scrollIfNeeded().performClick()
        compose.onNode(androidx.compose.ui.test.hasText("ア") and androidx.compose.ui.test.hasClickAction()).scrollIfNeeded().performClick()
        val target = GuidedTarget.Foundation("ja")
        val profile = repo.state.value!!.budget.profile
        val guided = repo.guidedLearning!!
        val state = io { guided.load(profile, target) }
        assertEquals(0, state.nextIndex)
        assertNull(repo.state.value!!.activeSession)
        compose.onNodeWithText("Ir para a atividade").scrollIfNeeded().performClick()
        val question = state.plan.entries.first().question!!
        val wrong = question.options.first { it != question.answer }
        compose.onNodeWithText(wrong).scrollIfNeeded().performClick()
        compose.onNodeWithText("Conferir").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Tentar novamente")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Tentar novamente").scrollIfNeeded().assertIsDisplayed()
        assertEquals(0, io { guided.load(profile, target).nextIndex })
        compose.onNodeWithText(question.answer).scrollIfNeeded().performClick()
        compose.onNodeWithText("Tentar novamente").scrollIfNeeded().performClick()
        waitFor { io { guided.load(profile, target).nextIndex } == 1 }
        assertTrue(repo.state.value!!.sessions.isEmpty())
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
    }

    @Test fun koreanTrailAndHangulBuilderMatchTheApprovedLearningPathWithoutScoring() {
        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Inglês · A1").performClick()
        compose.onNodeWithText("Coreano").scrollIfNeeded().performClick()
        waitFor { repo.state.value!!.settings.learningLanguage == "ko" }
        compose.onNodeWithText("Coreano · A1").assertIsDisplayed()
        compose.onNodeWithText("Seu caminho").assertIsDisplayed()
        compose.onNodeWithText("Aprender escrita").scrollIfNeeded().assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "curriculum-ko-trail-e5-390")
        compose.onNodeWithText("Continuar lição").scrollIfNeeded().assertIsDisplayed()
        compose.onNodeWithText("Revisar").scrollIfNeeded().assertIsDisplayed()

        compose.onNodeWithText("Aprender escrita").scrollIfNeeded().performClick()
        waitFor { compose.onAllNodes(androidx.compose.ui.test.hasText("Da forma ao sentido")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Da forma ao sentido").assertIsDisplayed()
        compose.onNodeWithText("Continuar etapa").scrollIfNeeded().performClick()
        compose.onNodeWithText("ㅎ + ㅏ → 하").assertIsDisplayed()
        compose.onNodeWithText("ㅗ").scrollIfNeeded().performClick()
        compose.onNodeWithText("ㅎ + ㅗ → 호").assertIsDisplayed()
        captureNativeScreenshot(compose.activity, "curriculum-ko-hangul-builder-e5-390")

        assertNull(repo.state.value!!.activeSession)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
    }
    private fun clickReady(text: String) {
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText(text,substring=false) and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText(text,substring=false).scrollIfNeeded().performClick()
    }

    private fun openLexicalLesson() {
        io {
            val g=repo.guidedLearning!!
            val profile=repo.state.value!!.settings.activeProfile
            for(target in listOf(GuidedTarget.Foundation("en"),GuidedTarget.Lesson("en-a1-01:0"))) {
                var state=g.load(profile,target)
                while(!state.complete) {
                    val e=state.plan.entries[state.nextIndex]
                    state=g.advance(profile,target,e.id,e.question?.let{it.options.indexOf(it.answer)},"Minha prática").state
                }
            }
            // A legacy session remains navigable after installing the redesigned lesson.
            repo.startStudy(br.com.acclivitas.prototype.shared.data.StartStudy(br.com.pausa.core.StudySource.Lesson("en-a1-01:0"), useWrittenAlternatives = true))
        }
        clickReady("Continuar lição")
        waitFor {repo.state.value!!.activeSession!=null}
    }

    @Test fun lexicalConsultationInTheRealLessonPreservesTheSelectedAnswer() {
        openLexicalLesson()
        clickReady("Maya")
        // The passage has one authored occurrence, exposing its semantic click action too.
        val passage=compose.onNodeWithText("Hello. My name is Maya. Nice to meet you.").scrollIfNeeded()
        val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        passage.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        passage.performTouchInput { click(layouts.single().getBoundingBox(0).center) }
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Olá",substring=false)).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Olá",substring=false).assertIsDisplayed()
        captureNativeScreenshot(compose.activity,"m0-m11-hello-translation",dialog=true)
        val session=repo.state.value!!.activeSession!!
        assertEquals(br.com.pausa.core.StudyAnswer.Choice(3),session.currentDraft!!.answer)
        assertEquals("ASSISTED",io {repo.learningEvidence!!.sessionAssistance(session.id,session.currentItem!!.id)})
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Olá", substring = false).assertDoesNotExist()
        clickReady("Conferir resposta")
        waitFor {repo.state.value!!.activeSession!!.answers.size==1}
        assertEquals(1,repo.state.value!!.activeSession!!.answers.size)
        captureNativeScreenshot(compose.activity,"m0-m11-hello-feedback")
    }

    @Test fun skillApplicationChangesVariantAfterHelpAndKeepsRewardsUntouched() {
        val initial=repo.state.value!!.budget
        compose.onNodeWithText("Idiomas").performClick()
        clickReady("Minhas habilidades")
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Resultados por habilidade")).fetchSemanticsNodes().isNotEmpty()}
        captureNativeScreenshot(compose.activity,"m0-m11-skills-empty")
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Aprender e praticar")).fetchSemanticsNodes().isNotEmpty()}
        compose.onAllNodes(androidx.compose.ui.test.hasText("Aprender e praticar"))[0].scrollIfNeeded().performClick()
        compose.onNodeWithText("Hello significa olá.",substring=true).scrollIfNeeded().assertIsDisplayed()
        captureNativeScreenshot(compose.activity,"m0-m11-greeting-learn")
        clickReady("Aplicar sem ajuda")
        clickReady("Rever explicação")
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Explicação",substring=false)).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Fechar",substring=false).performClick()
        clickReady("Cumprimentando")
        clickReady("Conferir aplicação")
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Tentativa com ajuda")).fetchSemanticsNodes().isNotEmpty()}
        captureNativeScreenshot(compose.activity,"m0-m11-application-assisted")
        clickReady("Tentar outra situação")
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Hi",substring=false)).fetchSemanticsNodes().isNotEmpty()}
        clickReady("Hi")
        clickReady("Conferir aplicação")
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Tentativa sem consulta")).fetchSemanticsNodes().isNotEmpty()}
        clickReady("Voltar às habilidades")
        waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Acertos de aplicação inédita sem ajuda: 1",substring=true)).fetchSemanticsNodes().isNotEmpty()}
        captureNativeScreenshot(compose.activity,"m0-m11-skills-evidence")
        assertEquals(initial,repo.state.value!!.budget)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }

    @Config(qualifiers = "pt-rBR-w360dp-h800dp-night")
    @Test fun lexicalPanelAndMenuRemainReachableAtTwoHundredPercentText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        try {
            compose.activityRule.scenario.recreate()
            openLexicalLesson()
            clickReady("Consultar palavra")
            clickReady("Hello")
            waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Olá",substring=false)).fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Olá",substring=false).assertIsDisplayed()
            captureNativeScreenshot(compose.activity,"m0-m11-hello-dark-font200",dialog=true)
        } finally {org.robolectric.RuntimeEnvironment.setFontScale(1f)}
    }

    @Test fun fivePilotRecutsRunThroughTheActualLearningAndApplicationInterface() {
        compose.onNodeWithText("Idiomas").performClick()
        clickReady("Minhas habilidades")
        for ((language,skillId) in listOf("en" to "en-greeting","en" to "en-meeting","it" to "it-farewell","ja" to "ja-long-vowel","ko" to "ko-ieung")) {
            io {repo.selectLearning(language,"A1")}
            val p=io {repo.learningEvidence!!.available().first {it.plan.id==skillId}.plan}
            val label="Aprender e praticar: ${p.title}"
            waitFor {compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(label) and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithContentDescription(label).scrollIfNeeded().performClick()
            compose.onNodeWithText(p.teaching,substring=false).scrollIfNeeded().assertIsDisplayed()
            captureNativeScreenshot(compose.activity,"m0-m11-$skillId-teaching")
            clickReady("Aplicar sem ajuda")
            val question=p.variants[0]
            clickReady(question.options[question.correctIndex])
            clickReady("Conferir aplicação")
            waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Tentativa sem consulta",substring=false)).fetchSemanticsNodes().isNotEmpty()}
            captureNativeScreenshot(compose.activity,"m0-m11-$skillId-application")
            clickReady("Voltar às habilidades")
        }
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        assertTrue(repo.state.value!!.sessions.isEmpty())
    }

    @Config(qualifiers = "pt-rBR-w360dp-h800dp-night")
    @Test fun skillTeachingAndApplicationStayUsableWithLargeTextAndDarkTheme() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        try {
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("Idiomas").performClick()
            clickReady("Minhas habilidades")
            val label="Aprender e praticar: Cumprimentar em uma conversa"
            waitFor {compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(label) and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithContentDescription(label).scrollIfNeeded().performClick()
            clickReady("Aplicar sem ajuda")
            clickReady("Cumprimentando")
            clickReady("Conferir aplicação")
            waitFor {compose.onAllNodes(androidx.compose.ui.test.hasText("Tentativa sem consulta",substring=false)).fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Tentativa sem consulta",substring=false).scrollIfNeeded().assertIsDisplayed()
            captureNativeScreenshot(compose.activity,"m0-m11-skills-dark-font200")
        } finally {org.robolectric.RuntimeEnvironment.setFontScale(1f)}
    }

}
