package br.com.pausa

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Run only on a test device: this test resets the prototype's local data. */
@RunWith(AndroidJUnit4::class)
class QuizFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun prepareExhaustedDemo() = runBlocking {
        val repo = (compose.activity.application as PausaApplication).graph.repository
        repo.clearData()
        repo.acceptDisclosure()
        repo.setSelectedPackages(setOf("example.social"))
        repo.setActive(true)
        repo.consume(60_000, "example.social", true)
        repo.setActive(false)
    }

    @Test fun completeEnglishLessonAwardsOneBonusAndShowsCorrections() {
        val repo = (compose.activity.application as PausaApplication).graph.repository
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        compose.onNodeWithText("Idiomas", substring = false).performClick()
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().performClick()
        compose.onNodeWithText("Contar para o saldo").performClick()
        compose.waitUntil(5_000) { repo.snapshot.value?.attempts?.isNotEmpty() == true }
        val attempt = repo.snapshot.value!!.attempts.first()
        repo.bank.resolve(attempt.questionIds).forEachIndexed { index, question ->
            compose.onNodeWithText(question.options[question.answerIndex], substring = false).performScrollTo().performClick()
            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            compose.waitUntil(5_000) { repo.snapshot.value!!.attempts.first().answers.size == index + 1 }
            compose.onNodeWithText("Você acertou!").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(if (index == 4) "Ver resultado" else "Próxima questão").performScrollTo().performClick()
        }
        compose.onNodeWithText("5 de 5").assertIsDisplayed()
        assertEquals(30_000L, repo.snapshot.value!!.current.remainingMs)
        assertEquals(1, repo.snapshot.value!!.current.rewardCount)
        compose.onNodeWithText("Voltar ao meu saldo").performScrollTo().performClick()
        compose.onNodeWithText("00:30", substring = false).assertIsDisplayed()
    }
}
