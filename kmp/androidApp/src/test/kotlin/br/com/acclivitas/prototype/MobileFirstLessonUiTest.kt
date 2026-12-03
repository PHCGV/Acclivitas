package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.acclivitas.prototype.shared.data.MobileLessonPhase
import br.com.pausa.core.ExerciseKind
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "pt-rBR-w390dp-h844dp", application = CurriculumTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class MobileFirstLessonUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app get() = compose.activity.application as CurriculumTestApplication
    private val repo get() = app.graph.repository
    private val session get() = requireNotNull(repo.state.value).activeSession
    private val progress get() = requireNotNull(session?.preparation?.mobileLesson)

    @Before fun ready() {
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); repo.state.value != null }
        assertNull(app.graph.startupError.value)
    }
    @After fun close() {
        org.robolectric.RuntimeEnvironment.setFontScale(1f)
        compose.mainClock.autoAdvance = true
        br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setReducedMotion(true)
        br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setForeground(false)
        app.graph.close()
        app.testDbFile.delete()
    }

    private fun tap(text: String) {
        val node = compose.onNodeWithText(text)
        if (!node.isDisplayed()) node.performScrollTo()
        node.performClick()
        compose.waitForIdle()
    }
    private fun changed(revision: Int) {
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); progress.revision != revision }
        compose.waitForIdle()
    }
    private fun capture(suffix: String, name: String) {
        compose.waitForIdle()
        captureNativeScreenshot(compose.activity, "mobile-first-$suffix-$name")
    }

    @Test fun completeLightLessonWithSpeechSkipAndFourInitialAcerts() = journey("light")

    @Config(qualifiers = "pt-rBR-w390dp-h844dp-night")
    @Test fun completeDarkLessonWithSameInitialScoreAndReview() = journey("dark")

    @Config(qualifiers = "pt-rBR-w360dp-h800dp-night")
    @Test fun darkTrailAndCardRemainReachableWithDoubleText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        tap("Idiomas")
        compose.onNodeWithContentDescription("Abrir Seu primeiro contato").performScrollTo().performClick()
        tap("Começar")
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); session?.preparation?.mobileLesson != null }
        compose.onNodeWithText("Hello").performScrollTo().assertIsDisplayed()
        val revision = progress.revision
        tap("Revelar tradução")
        changed(revision)
        compose.onNodeWithText("Olá").performScrollTo().assertIsDisplayed()
        capture("dark-font200", "revealed-card")
    }


    private fun startMobileQuestion() {
        tap("Idiomas")
        compose.onNodeWithContentDescription("Abrir Seu primeiro contato").performScrollTo().performClick()
        tap("Começar")
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); session?.preparation?.mobileLesson != null }
        while (progress.phase != MobileLessonPhase.QUESTION) {
            val revision = progress.revision
            tap(if (progress.phase == MobileLessonPhase.CARDS) {
                if (progress.revealed) "Seguir" else "Revelar tradução"
            } else "Vamos praticar")
            changed(revision)
        }
    }

    @Config(qualifiers = "pt-rBR-w320dp-h800dp-night")
    @Test fun feedbackAtDoubleTextKeepsExampleTranslationConsultationAndContinueReachable() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        startMobileQuestion()
        val item = session!!.currentItem!!
        tap(item.options[(item.correctIndex + 1) % item.options.size])
        val beforeAnswer = progress.revision
        tap("Conferir")
        changed(beforeAnswer)
        capture("dark-font200-320", "feedback-top")
        compose.onNodeWithText("My name is Maya.").performScrollTo().assertIsDisplayed()
        tapWord("My name is Maya.", "name")
        compose.onNodeWithText("nome").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Meu nome é Maya.").performScrollTo().assertIsDisplayed()
        capture("dark-font200-320", "feedback-example")
        compose.onNodeWithText("A pergunta pede o nome de quem se apresenta. Essa pessoa é Maya.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Continuar").assertIsDisplayed().assertIsEnabled()
        capture("dark-font200-320", "feedback-reason")
    }

    @Test fun spokenFeedbackAndItsWrittenReviewHaveDistinctExamplesWithoutChangingTheInitialGrade() {
        startMobileQuestion()
        fun next() = kotlinx.coroutines.runBlocking {
            repo.advanceMobileLesson(session!!.id, progress.revision,
                if (progress.phase == MobileLessonPhase.CARDS && !progress.revealed)
                    br.com.acclivitas.prototype.shared.data.MobileLessonCommand.REVEAL
                else br.com.acclivitas.prototype.shared.data.MobileLessonCommand.NEXT)
        }
        repeat(5) { index ->
            while (progress.phase != MobileLessonPhase.QUESTION) next()
            val item = session!!.currentItem!!
            kotlinx.coroutines.runBlocking {
                repo.submitAnswer(session!!.id, item.id, when (item.kind) {
                    ExerciseKind.CHOICE -> br.com.pausa.core.StudyAnswer.Choice(item.correctIndex)
                    ExerciseKind.SPEAK -> br.com.pausa.core.StudyAnswer.Spoken("goodbye")
                    else -> br.com.pausa.core.StudyAnswer.Text(if (index == 3) "I'm Sam." else item.accepted.first())
                })
            }
            compose.waitForIdle()
            compose.onNodeWithText("INGLÊS").assertExists()
            if (index == 3) {
                compose.onNodeWithText("Outra forma válida").assertExists()
                compose.onNodeWithText("I'm Sam.").assertExists()
                assertTrue(session!!.lastAnswer!!.correct)
                capture("light", "feedback-sam")
            }
            if (index < 4) next()
        }
        compose.onNodeWithText("Hello. My name is Maya. Nice to meet you.").assertExists()
        compose.onNodeWithText("Olá. Meu nome é Maya. Prazer em conhecer você.").assertExists()
        capture("light", "feedback-spoken")
        val initial = session!!
        next()
        compose.waitForIdle()
        compose.onNodeWithText("INGLÊS").assertDoesNotExist()
        val beforeSkip = progress.revision
        tap("Não posso falar agora")
        changed(beforeSkip)
        assertTrue(progress.reviewWrittenAlternative)
        tap("Prazer em conhecer você.")
        tap("Conferir")
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); progress.phase == MobileLessonPhase.REVIEW_FEEDBACK }
        compose.onNodeWithText("INGLÊS").assertExists()
        compose.onNodeWithText("Nice to meet you.").assertExists()
        compose.onNodeWithText("Hello. My name is Maya. Nice to meet you.").assertDoesNotExist()
        assertEquals(initial.answers, session!!.answers)
        assertEquals(initial.grantedMs, session!!.grantedMs)
        assertEquals(4, session!!.score)
        capture("light", "feedback-reading-review")
    }


    @Config(qualifiers = "pt-rBR-w320dp-h800dp-night")
    @Test fun longWordsAtDoubleTextOpenTheirOwnMeaningAtBothEnds() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        startMobileQuestion()
        repeat(3) { position ->
            if (position > 0) {
                while (progress.phase != MobileLessonPhase.QUESTION) {
                    val revision = progress.revision
                    tap(if (progress.phase == MobileLessonPhase.CARDS) {
                        if (progress.revealed) "Seguir" else "Revelar tradução"
                    } else "Vamos praticar")
                    changed(revision)
                }
            }
            val item = session!!.currentItem!!
            if (item.kind == ExerciseKind.CHOICE) tap(item.options[item.correctIndex])
            else compose.onNode(hasSetTextAction()).performScrollTo().performTextInput(item.accepted.first())
            val revision = progress.revision
            tap("Conferir")
            changed(revision)
            if (position > 0) {
                val sentence = if (position == 1) "I am Leo, your classmate." else "Good morning. I'm Priya, the new assistant."
                val checks = if (position == 1) listOf("classmate" to "colega de turma", "your" to "seu / sua; de você", "Leo" to "nome de pessoa")
                    else listOf("assistant" to "assistente", "new" to "novo / nova", "I'm" to "eu sou / eu estou · contração de I am")
                val before = session!!
                checks.forEach { (word, meaning) ->
                    for (atEnd in listOf(false, true)) {
                        val node = compose.onNodeWithText(sentence, useUnmergedTree = true)
                        node.performScrollTo()
                        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                        node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
                        val layout = layouts.single()
                        val start = sentence.indexOf(word)
                        val end = start + word.length - 1
                        println("feedback320font200:$word:lines=${layout.getLineForOffset(start)}..${layout.getLineForOffset(end)}")
                        val rect = layout.getBoundingBox(if (atEnd) end else start)
                        node.performTouchInput { click(rect.center) }
                        compose.waitForIdle()
                        compose.onNodeWithText(meaning).assertIsDisplayed()
                        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
                        compose.waitForIdle()
                    }
                }
                assertEquals(before.answers, session!!.answers)
                assertEquals(before.preparation, session!!.preparation)
                capture("dark-font200-320", if (position == 1) "feedback-classmate" else "feedback-assistant")
            }
            if (position < 2) {
                val nextRevision = progress.revision
                tap("Continuar")
                changed(nextRevision)
            }
        }
    }

    private fun tapWord(text: String, word: String) {
        val node = compose.onNodeWithText(text, useUnmergedTree = true)
        if (!node.isDisplayed()) node.performScrollTo()
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val offset = text.indexOf(word)
        val box = layouts.single().getBoundingBox(offset)
        node.performTouchInput { click(box.center) }
        compose.waitForIdle()
    }

    @Test fun wordBalloonDoesNotRevealCardOrSelectAnOptionAndRewardPreviewDoesNotStartSession() {
        tap("Idiomas")
        compose.onNodeWithContentDescription("Abrir Seu primeiro contato").performScrollTo().performClick()
        compose.onNodeWithText("Começar").assertIsDisplayed()
        compose.waitForIdle()
        captureNativeScreenshot(compose.activity, "mobile-lottie-entry", dialog = true)
        compose.onNodeWithContentDescription("Condição do tempo da lição").performClick()
        compose.onNodeWithText("Conquiste este tempo", substring = true).assertIsDisplayed()
        assertTrue(repo.state.value!!.sessions.isEmpty())
        compose.onNode(hasText("Seu primeiro contato") and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Conquiste este tempo", substring = true).assertDoesNotExist()
        tap("Começar")
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); session != null }
        val before = progress
        tapWord("Hello", "Hello")
        compose.waitUntil(3000) { compose.onAllNodesWithText("olá").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("olá").assertIsDisplayed()
        capture("light", "word-balloon")
        captureNativeScreenshot(compose.activity, "mobile-lottie-word-tooltip", dialog = true)
        assertEquals(before, progress)
        // The first touch outside the balloon closes it; it must not also reveal the card.
        compose.onNode(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription, "Tradução oculta"))
            .performTouchInput { click(androidx.compose.ui.geometry.Offset(10f, 10f)) }
        compose.waitForIdle()
        Thread.sleep(150)
        compose.onNodeWithText("olá").assertDoesNotExist()
        assertEquals(before, progress)
        tap("Revelar tradução")
        changed(before.revision)
        compose.onNodeWithText("Olá").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithText("Olá").assertIsDisplayed()
        tap("Seguir")
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); !progress.revealed }
        val beforeLookup = progress
        tapWord("My name is", "name")
        compose.onNodeWithText("nome").assertIsDisplayed()
        tapWord("My name is", "is")
        compose.onNodeWithText("é / está · forma de be").assertIsDisplayed()
        compose.onNodeWithText("nome").assertDoesNotExist()
        assertEquals(beforeLookup, progress)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("é / está · forma de be").assertDoesNotExist()
        compose.onNodeWithText("My name is").assertIsDisplayed()
        var guard = 0
        while (progress.phase != MobileLessonPhase.QUESTION && guard++ < 12) {
            val revision = progress.revision
            tap(when (progress.phase) {
                MobileLessonPhase.CARDS -> if (progress.revealed) "Seguir" else "Revelar tradução"
                else -> "Vamos praticar"
            })
            changed(revision)
        }
        val prior = session!!
        tapWord("Leo", "Leo")
        compose.onNodeWithText("nome de pessoa").assertIsDisplayed()
        Thread.sleep(150)
        assertEquals(prior.answers, session!!.answers)
        assertNull(session!!.currentDraft)
        assertEquals(prior.preparation, session!!.preparation)
        // Keyboard/accessible activation bypasses the outside pointer detector.
        compose.onNodeWithText("Preciso de ajuda").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
        compose.waitForIdle()
        compose.onNodeWithText("Uma pista").assertIsDisplayed()
        compose.onNodeWithText("nome de pessoa").assertDoesNotExist()
        tapWord("Procure a expressão My name is. O nome aparece logo depois.", "name")
        compose.onNodeWithText("nome").assertIsDisplayed()
        compose.onNodeWithText("Voltar à questão").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
        compose.waitForIdle()
        compose.onNodeWithText("nome").assertDoesNotExist()
        compose.onNodeWithText("nome de pessoa").assertDoesNotExist()
        assertEquals(prior.answers, session!!.answers)
        assertNull(session!!.currentDraft)
    }

    @Test fun flipDefersTranslationAndReducedMotionUsesTheStableBack() {
        tap("Idiomas")
        compose.onNodeWithContentDescription("Abrir Seu primeiro contato").performScrollTo().performClick()
        tap("Começar")
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); session != null }
        br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setForeground(true)
        br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setReducedMotion(false)
        compose.waitForIdle()
        Thread.sleep(100)
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        tap("Revelar tradução")
        repeat(20) {
            if (!progress.revealed) {
                compose.mainClock.advanceTimeByFrame()
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(10)
            }
        }
        assertTrue(progress.revealed)
        compose.onNodeWithText("Olá").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("Olá").assertDoesNotExist()
        compose.onNodeWithText("Hello").assertExists()
        captureNativeScreenshot(compose.activity, "mobile-lottie-card-during-turn")
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        compose.onNodeWithText("Olá").assertIsDisplayed()
        compose.mainClock.autoAdvance = true
        br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setReducedMotion(true)
        val revision = progress.revision
        tap("Rever")
        changed(revision)
        tap("Revelar tradução")
        changed(revision + 1)
        compose.onNodeWithText("Meu nome é").assertIsDisplayed()
    }

    private fun journey(style: String) {
        tap("Idiomas")
        capture(style, "trail")
        compose.onNodeWithContentDescription("Abrir Seu primeiro contato").performScrollTo().performClick()
        tap("Começar")
        compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle(); session?.preparation?.mobileLesson != null }
        compose.onNodeWithText("Como quer estudar?").assertDoesNotExist()
        compose.onNodeWithText("Preparação · sem nota ou bônus").assertDoesNotExist()
        var guard = 0
        while (progress.phase != MobileLessonPhase.RESULT && guard++ < 100) {
            val state = progress
            val current = session!!
            when (state.phase) {
                MobileLessonPhase.CARDS -> {
                    if (current.answers.isEmpty() && !state.revealed && state.cardQueue.first() == 0) capture(style, "card")
                    tap(if (state.revealed) "Seguir" else "Revelar tradução")
                }
                MobileLessonPhase.EXAMPLE -> {
                    if (current.answers.isEmpty()) capture(style, "example")
                    tap("Vamos praticar")
                }
                MobileLessonPhase.QUESTION -> {
                    compose.onNodeWithText("INGLÊS").assertDoesNotExist()
                    val item = current.currentItem!!
                    if (current.answers.isEmpty()) capture(style, "question")
                    if (item.kind == ExerciseKind.SPEAK) {
                        tap("Não posso falar agora")
                    } else {
                        if (item.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) {
                            val index = if (current.answers.isEmpty()) (item.correctIndex + 1) % item.options.size else item.correctIndex
                            tap(item.options[index])
                        } else {
                            compose.onNode(hasSetTextAction()).performScrollTo().performTextInput(item.accepted.first())
                        }
                        tap("Conferir")
                    }
                }
                MobileLessonPhase.FEEDBACK -> {
                    compose.onNodeWithText("INGLÊS").assertExists()
                    compose.onNodeWithText("Toque numa palavra em inglês para consultar.").assertExists()
                    val models = listOf("My name is Maya.", "I am Leo, your classmate.", "Good morning. I'm Priya, the new assistant.", "My name is Sam.", "Nice to meet you.")
                    compose.onNodeWithText(models[current.answers.size - 1]).assertExists()
                    if (current.answers.size == 3) capture(style, "feedback-priya")
                    if (current.answers.size == 1) {
                        compose.onNodeWithText("My name is Maya.").assertExists()
                        compose.onNodeWithText("Meu nome é Maya.").assertExists()
                        compose.onNodeWithText("A pergunta pede o nome de quem se apresenta. Essa pessoa é Maya.").assertExists()
                        compose.onNodeWithText("✕ Ainda não. Vamos rever").assertIsDisplayed().assertIsFocused()
                        capture(style, "feedback")
                    }
                    tap("Continuar")
                }
                MobileLessonPhase.SKIPPED -> {
                    assertEquals(4, current.answers.size)
                    tap("Continuar")
                }
                MobileLessonPhase.REVIEW -> {
                    compose.onNodeWithContentDescription("Voltar").performClick()
                    compose.onNodeWithText("CONTINUAR").performScrollTo().assertIsDisplayed()
                    compose.onNodeWithContentDescription("Abrir Seu primeiro contato").performScrollTo().performClick()
                    tap("Continuar")
                    compose.waitUntil(20000) { shadowOf(Looper.getMainLooper()).idle();
                        compose.onAllNodes(hasText("Vamos rever")).fetchSemanticsNodes().isNotEmpty()
                    }
                    assertEquals(current.id, session!!.id)
                    assertEquals(current.answers, session!!.answers)
                    val item = current.items.first { it.id == state.reviewQueue.first() }
                    tap(item.options[item.correctIndex])
                    tap("Conferir")
                }
                MobileLessonPhase.REVIEW_FEEDBACK -> {
                    compose.onNodeWithText("INGLÊS").assertExists()
                    compose.onNodeWithText("My name is Maya.").assertExists()
                    val recorded = session!!
                    tapWord("My name is Maya.", "name")
                    compose.onNodeWithText("nome").assertIsDisplayed()
                    assertEquals(recorded.answers, session!!.answers)
                    assertEquals(recorded.grantedMs, session!!.grantedMs)
                    assertEquals(recorded.preparation, session!!.preparation)
                    compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
                    compose.waitForIdle()
                    compose.onNodeWithText("nome").assertDoesNotExist()
                    tap("Continuar")
                }
                else -> error("Unexpected phase")
            }
            changed(state.revision)
        }
        assertTrue(guard < 100)
        assertEquals(4, session!!.score)
        assertEquals(5, session!!.answers.size)
        assertEquals(1, progress.skippedItemIds.size)
        assertTrue(session!!.grantedMs > 0L)
        compose.onNodeWithText("Primeiro contato concluído!").assertIsDisplayed()
        capture(style, "result")
        tap("Voltar à trilha")
        compose.onNodeWithText("Seu caminho").assertIsDisplayed()
    }
}
