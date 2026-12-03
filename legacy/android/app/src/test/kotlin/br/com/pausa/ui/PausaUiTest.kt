package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import br.com.pausa.core.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import androidx.lifecycle.ViewModelProvider
import org.junit.Before
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import org.robolectric.Shadows.shadowOf
import kotlinx.coroutines.cancel

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "pt-rBR-w411dp-h891dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class PausaUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun reset() {
        val graph = (compose.activity.application as PausaApplication).graph
        assertSame("A atividade deve usar o repositório da aplicação atual", graph.repository,
            ViewModelProvider(compose.activity)[PausaViewModel::class.java].repository)
        waitFor { graph.repository.snapshot.value != null || graph.startupError.value != null }
        check(graph.startupError.value == null) { graph.startupError.value!! }
        backgroundAction { graph.repository.clearData(); graph.repository.setEnglishCourse(br.com.pausa.core.StudyCourse.ENGLISH_LEGACY.id) }
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor { graph.repository.snapshot.value!!.settings.onboardingCompleted }
        compose.onNodeWithText("Hoje",substring=false).performClick()
    }

    @After fun closeApplicationResources() {
        val graph = (compose.activity.application as PausaApplication).graph
        graph.scope.cancel()
        graph.database.close()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun `complete lesson shows corrections and credits exhausted demo exactly once`() {
        val repo = (compose.activity.application as PausaApplication).graph.repository
        backgroundAction {
            repo.acceptDisclosure()
            repo.setSelectedPackages(setOf("example.social"))
            repo.setActive(true)
            repo.consume(60_000, "example.social", true)
            repo.setActive(false)
        }
        compose.onNodeWithText("Idiomas", substring = false).performClick()
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().performClick()
        compose.onNodeWithText("Contar para o saldo").performClick()
        waitFor { repo.snapshot.value?.attempts?.isNotEmpty() == true }
        val attempt = repo.snapshot.value!!.attempts.first()
        repo.bank.resolve(attempt.questionIds).forEachIndexed { index, question ->
            compose.onNodeWithText(question.options[question.answerIndex], substring = false).performScrollTo().performClick()
            compose.onNodeWithText("Conferir resposta").performClick()
            waitFor { repo.snapshot.value!!.attempts.first().answers.size == index + 1 }
            compose.onNodeWithText("Correto").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(if (index == 4) "Ver resultado" else "Próxima questão").performClick()
        }
        compose.onNodeWithText("5 de 5").assertIsDisplayed()
        assertEquals(30_000L, repo.snapshot.value!!.current.remainingMs)
        assertEquals(1, repo.snapshot.value!!.current.rewardCount)
        compose.onNodeWithTag("reward-token").assertIsDisplayed()
        compose.waitUntil(5_000) {
            compose.runOnIdle {
                val coin = compose.activity.window.decorView
                    .findViewWithTag<android.widget.ImageView>("motion/reward")?.drawable
                coin is android.graphics.drawable.BitmapDrawable || coin is android.graphics.drawable.AnimatedImageDrawable
            }
        }
        compose.runOnIdle { captureNative(compose.activity, "resultado-com-bonus") }
        compose.onNodeWithText("Voltar ao meu saldo").performScrollTo().performClick()
        compose.onNodeWithText("00:30", substring = false).performScrollTo().assertIsDisplayed()
    }

    @Test fun `today resumes the in-progress lesson with its existing reward choice`() {
        val repo = (compose.activity.application as PausaApplication).graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Só estudar").performScrollTo().performClick()
        waitFor { repo.snapshot.value!!.attempts.size == 1 }
        val started = repo.snapshot.value!!.attempts.single()
        compose.onNodeWithContentDescription("Sair da lição").performClick()
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").assertIsDisplayed()
        compose.onNodeWithText("Como quer estudar agora?").assertDoesNotExist()
        assertEquals(started.id, repo.snapshot.value!!.attempts.single().id)
        assertEquals(false, repo.snapshot.value!!.attempts.single().countForBalance)
    }

    @Test fun `renewing the quota closes an expired lesson`() {
        val repo = (compose.activity.application as PausaApplication).graph.repository
        backgroundAction { repo.switchProfile(Profile.NORMAL) }
        compose.onNodeWithText("Idiomas", substring = false).performClick()
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().performClick()
        compose.onNodeWithText("Contar para o saldo").performClick()
        waitFor { repo.snapshot.value!!.attempts.isNotEmpty() }
        backgroundAction { repo.setNormalMinutes(60) }
        compose.onNodeWithText("Olá!").assertIsDisplayed()
        compose.onNodeWithText("60:00", substring = false).performScrollTo().assertIsDisplayed()
    }

    @Test fun `restricted settings help opens only this apps details`() {
        compose.onNodeWithContentDescription("Configurações do controle").performScrollTo().performClick()
        compose.onNodeWithText("Não consigo ativar o acesso").performScrollTo().performClick()
        compose.onNodeWithText("Informações do Acclivitas").performClick()
        val intent = shadowOf(compose.activity).nextStartedActivity
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals("package:br.com.pausa", intent.dataString)
    }

    @Test fun `focus can be enabled and persisted from settings`() {
        val repo = (compose.activity.application as PausaApplication).graph.repository
        compose.onNodeWithContentDescription("Configurações do controle").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Ativar horário de foco").performScrollTo().performClick()
        compose.onNodeWithText("Salvar horário de foco").performScrollTo().performClick()
        waitFor { repo.snapshot.value!!.focus.enabled }
        assertEquals(540, repo.snapshot.value!!.focus.startMinute)
        assertEquals(600, repo.snapshot.value!!.focus.endMinute)
    }

    @Test fun `exported launcher ignores a supplied social origin`() {
        val repo = (compose.activity.application as PausaApplication).graph.repository
        backgroundAction { repo.setSelectedPackages(setOf("example.social")) }
        compose.runOnIdle {
            val intent = android.content.Intent(compose.activity.intent)
                .putExtra(br.com.pausa.RestrictionActivity.EXTRA_ORIGIN, "example.social")
                .putExtra(br.com.pausa.RestrictionActivity.EXTRA_REQUEST, "untrusted-origin")
                .putExtra(MainActivity.EXTRA_OPEN_QUIZ, true)
            MainActivity::class.java.getDeclaredMethod("onNewIntent", android.content.Intent::class.java)
                .apply { isAccessible = true }.invoke(compose.activity, intent)
        }
        compose.onNodeWithText("Só estudar").performClick()
        waitFor { repo.snapshot.value!!.attempts.isNotEmpty() }
        org.junit.Assert.assertNull(repo.snapshot.value!!.attempts.first().originPackage)
    }


    @Test fun `guided setup allows study without enabling accessibility`() {
        compose.onNodeWithText("Configurar o Acclivitas").performScrollTo().performClick()
        compose.onNodeWithText("Estudar sem ativar o monitor").performScrollTo().performClick()
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().assertIsEnabled()
        val model=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
        org.junit.Assert.assertFalse(model.snapshot.value!!.current.active)
        assertEquals(android.content.pm.PackageManager.PERMISSION_DENIED,
            androidx.core.content.ContextCompat.checkSelfPermission(compose.activity,android.Manifest.permission.RECORD_AUDIO))
    }
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun `Anki preview requires a mode and imported self session reveals answers before rating`() {
        val model=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
        compose.onNodeWithText("Baralhos",substring=false).performClick()
        compose.onNodeWithText("Meus baralhos").assertIsDisplayed()
        compose.runOnIdle {model.importFile(android.net.Uri.fromFile(java.io.File("../../samples/pausa-ingles-demonstracao.apkg").absoluteFile))}
        waitFor {model.importStatus.value.preview!=null || model.importStatus.value.error!=null}
        check(model.importStatus.value.error==null) {model.importStatus.value.error!!}
        compose.onNodeWithText("Confirmar importação").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Autoavaliação",substring=false).performScrollTo().performClick()
        compose.waitUntil(10000) {compose.onAllNodes(hasText("Confirmar importação").and(isEnabled())).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Confirmar importação").performScrollTo().performClick()
        waitFor {model.snapshot.value!!.decks.isNotEmpty() && !model.busy.value}
        compose.onNodeWithText("Voltar aos baralhos").performScrollTo().performClick()
        compose.onNodeWithText("Abrir baralho").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { captureNative(compose.activity, "baralhos-importados") }
        compose.onNodeWithText("Abrir baralho").performClick()
        waitFor {!model.busy.value && model.deckCards.value.size==5}
        compose.onNodeWithText("Estudar este baralho").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("Só estudar").performClick()
        waitFor {model.snapshot.value!!.attempts.isNotEmpty()}
        compose.onNodeWithText("Lembrei",substring=false).assertDoesNotExist()
        compose.onNodeWithText("Frente", substring = false).assertExists()
        compose.onNodeWithText("Verso", substring = false).assertDoesNotExist()
        compose.onNodeWithText("Revelar verso").performScrollTo().performClick()
        compose.onNodeWithText("Lembrei",substring=false).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Verso", substring = false).assertExists()
        compose.onNodeWithText("Frente", substring = false).assertDoesNotExist()
        compose.runOnIdle { captureNative(compose.activity, "baralho-flashcard") }
        compose.onNodeWithText("Lembrei",substring=false).performClick()
        try {waitFor {model.snapshot.value!!.attempts.first().answers.size==1}} catch(error: Exception) {
            throw AssertionError("Self answer failed: busy=${model.busy.value}, message=${model.message.value}, attempt=${model.snapshot.value!!.attempts.first()}",error)
        }
        compose.onNodeWithText("Próxima questão").assertIsDisplayed()
        assertEquals(1,model.snapshot.value!!.progress.single().declaredSeen)
    }
    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    private fun backgroundAction(block: suspend () -> Unit) {
        val error = AtomicReference<Throwable?>(null)
        val graph = (compose.activity.application as PausaApplication).graph
        val job = graph.scope.launch(Dispatchers.IO) {
            try { block() } catch (failure: Throwable) { error.set(failure) }
        }
        try {
            waitFor { job.isCompleted }
            error.get()?.let { throw AssertionError("Ação de preparação falhou", it) }
        } finally { job.cancel() }
    }
}
