package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.*
import org.json.JSONObject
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

    @Test fun freePracticeOpensInEveryA1Course() {
        app.getSharedPreferences("free-practice-v1", 0).edit().clear().commit()
        tap("Idiomas")
        for (code in listOf("en", "es", "fr", "it", "de", "ja", "ko")) {
            io { repo.selectLearning(code, "A1") }
            compose.waitForIdle()
            tap("Estudo livre · sem nota ou minutos")
            compose.waitUntil(20_000) {
                shadowOf(Looper.getMainLooper()).idle()
                compose.onAllNodesWithText("Etapa 1 de ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            captureNativeScreenshot(compose.activity, "free-practice-$code", dialog = true)
            tap("Sair")
        }
    }

    @Test fun freePracticeReopensWithoutTouchingAssessedSessions() {
        app.getSharedPreferences("free-practice-v1", 0).edit().clear().commit()
        io { repo.changeProfile(br.com.pausa.core.Profile.NORMAL) }
        io { repo.selectLearning("en", "A1") }
        tap("Idiomas")
        val before = requireNotNull(repo.state.value)
        fun openPractice() {
            tap("Estudo livre · sem nota ou minutos")
            compose.waitUntil(20_000) {
                shadowOf(Looper.getMainLooper()).idle()
                compose.onAllNodesWithText("Etapa ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        openPractice()
        tap("Continuar prática")
        tap("Continuar prática")
        captureNativeScreenshot(compose.activity, "free-practice-question", dialog = true)
        tap("Preciso de ajuda")
        tap("Iniciar contato com cumprimento neutro")
        tap("Sair")
        app.testClock.advanceDays(7)
        val renewed = io { repo.refresh() }
        assertNotEquals(before.budget.generation, renewed.budget.generation)
        compose.waitForIdle()
        openPractice()
        compose.onNodeWithText("Iniciar contato com cumprimento neutro").assertIsSelected()
        compose.onNodeWithText("Pista").assertExists()
        tap("Registrar resposta")
        tap("Sair")
        openPractice()
        compose.onNodeWithText("Sua primeira resposta").assertExists()
        compose.onNodeWithText("Registrar resposta").assertDoesNotExist()
        tap("Sair")
        val after = requireNotNull(repo.state.value)
        assertEquals(renewed.budget, after.budget)
        assertEquals(before.sessions, after.sessions)
        assertEquals(before.completions, after.completions)
    }

    @Test fun upgradesKnown006DiaryWithoutMixingProfiles() {
        val prefs = app.getSharedPreferences("free-practice-v1", 0)
        prefs.edit().clear().commit()
        io { repo.changeProfile(br.com.pausa.core.Profile.NORMAL) }
        io { repo.selectLearning("en", "A1") }
        val generation = requireNotNull(repo.state.value).budget.generation
        val oldIdentity = "en-a1-01|2026-12-02.en-v3-ux-addenda|81f0a9ce1d0f6ad3c7fc88e2b8f232903ca460d6dafac74a2bf11de67fb90b1b"
        val key = java.security.MessageDigest.getInstance("SHA-256")
            .digest("NORMAL:$generation|$oldIdentity".toByteArray())
            .joinToString("") { "%02x".format(it) }
        val legacy = """{"position":2,"attempts":{"EN01-G":{"draft":"Informar nome e papel","presentedAt":1}}}"""
        assertTrue(prefs.edit().putString(key, legacy).commit())
        // First access after upgrade happens after the old budget generation was replaced.
        app.testClock.advanceDays(1)
        val renewed = io { repo.refresh() }
        assertNotEquals(generation, renewed.budget.generation)
        tap("Idiomas")
        fun openPractice() {
            tap("Estudo livre · sem nota ou minutos")
            compose.waitUntil(20_000) {
                shadowOf(Looper.getMainLooper()).idle()
                compose.onAllNodesWithText("Etapa ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        openPractice()
        compose.onNodeWithText("Informar nome próprio e papel do colega").assertIsSelected()
        tap("Sair")
        assertEquals(legacy, prefs.getString(key, null))
        app.testClock.advanceDays(7)
        io { repo.refresh() }
        compose.waitForIdle()
        openPractice()
        compose.onNodeWithText("Informar nome próprio e papel do colega").assertIsSelected()
        tap("Sair")
        io { repo.changeProfile(br.com.pausa.core.Profile.DEMO) }
        compose.waitForIdle()
        openPractice()
        compose.onNodeWithText("Etapa 1 de ", substring = true).assertExists()
        tap("Sair")
    }

    @Test fun editorialUpgradeCopiesAllFive007DiariesAndKeepsNewEdits() {
        val prefs = app.getSharedPreferences("free-practice-v1", 0)
        assertTrue(prefs.edit().clear().commit())
        io { repo.changeProfile(br.com.pausa.core.Profile.NORMAL) }
        tap("Idiomas")
        val before = requireNotNull(repo.state.value)
        for (language in listOf("fr", "it", "de", "ja", "ko")) {
            val migration = editorialDiaryMigration(language)
            val sourceKey = migration.key("NORMAL", "source")
            val targetKey = migration.key("NORMAL", "target")
            val unit = candidateAsset("competency-candidates/$language.json")
            val draft = when (language) {
                "ja" -> "こんにちは"
                "ko" -> "안녕하세요"
                else -> "Rascunho fictício"
            }
            val (journal, activeId) = editorialDraft(unit, draft)
            val original = journal.toString()
            assertTrue(prefs.edit().putString(sourceKey, original).commit())
            io { repo.selectLearning(language, "A1") }
            openEditorialPractice()
            assertEquals(language, original, prefs.getString(targetKey, null))
            compose.onNodeWithText(draft).assertExists()
            tap("Sair")

            // A later durable write in the new journal wins on re-open.
            journal.getJSONObject("attempts").getJSONObject(activeId).put("draft", "$draft!")
            val edited = journal.toString()
            assertTrue(prefs.edit().putString(targetKey, edited).commit())
            openEditorialPractice()
            compose.onNodeWithText("$draft!").assertExists()
            tap("Sair")
            assertEquals(edited, prefs.getString(targetKey, null))
            assertEquals(original, prefs.getString(sourceKey, null))
        }
        val after = requireNotNull(repo.state.value)
        assertEquals(before.sessions, after.sessions)
        assertEquals(before.completions, after.completions)
        assertEquals(before.budget, after.budget)
    }

    @Test fun editorialUpgradeKeepsDemoGenerationAndNormalSeparate() {
        val prefs = app.getSharedPreferences("free-practice-v1", 0)
        assertTrue(prefs.edit().clear().commit())
        io { repo.changeProfile(br.com.pausa.core.Profile.DEMO) }
        io { repo.selectLearning("it", "A1") }
        val generation = requireNotNull(repo.state.value).budget.generation
        val migration = editorialDiaryMigration("it")
        val unit = candidateAsset("competency-candidates/it.json")
        val currentDemo = editorialDraft(unit, "Demonstração atual").first.toString()
        val earlierDemo = editorialDraft(unit, "Demonstração anterior").first.toString()
        val normal = editorialDraft(unit, "Normal fictício").first.toString()
        val sourceDemo = migration.key("DEMO:$generation", "source")
        val sourceEarlier = migration.key("DEMO:geracao-anterior", "source")
        val targetDemo = migration.key("DEMO:$generation", "target")
        val targetNormal = migration.key("NORMAL", "target")
        assertTrue(prefs.edit().putString(sourceDemo, currentDemo).putString(sourceEarlier, earlierDemo)
            .putString(migration.key("NORMAL", "source"), normal).commit())
        tap("Idiomas")
        openEditorialPractice()
        compose.onNodeWithText("Demonstração atual").assertExists()
        assertEquals(currentDemo, prefs.getString(targetDemo, null))
        assertFalse(prefs.contains(targetNormal))
        assertFalse(prefs.contains(migration.key("DEMO:geracao-anterior", "target")))
        tap("Sair")

        io { repo.changeProfile(br.com.pausa.core.Profile.NORMAL) }
        openEditorialPractice()
        compose.onNodeWithText("Normal fictício").assertExists()
        assertEquals(normal, prefs.getString(targetNormal, null))
        assertEquals(currentDemo, prefs.getString(sourceDemo, null))
        assertEquals(earlierDemo, prefs.getString(sourceEarlier, null))
        tap("Sair")
    }

    @Test fun editorialUpgradeKeepsReviewWindowAndFirstAnswer() {
        val prefs = app.getSharedPreferences("free-practice-v1", 0)
        assertTrue(prefs.edit().clear().commit())
        io { repo.changeProfile(br.com.pausa.core.Profile.NORMAL) }
        io { repo.selectLearning("fr", "A1") }
        val unit = candidateAsset("competency-candidates/fr.json")
        val (journal, _) = editorialDraft(unit, "Réponse fictive", atSynthesis = true)
        val attempts = journal.getJSONObject("attempts")
        val time = System.currentTimeMillis() - 8 * 86_400_000L
        val review = unit.getJSONArray("reviewIds").getString(0)
        val synthesis = unit.getJSONObject("synthesis").getString("id")
        val opened = time + 7 * 86_400_000L
        attempts.getJSONObject(synthesis).put("presentedAt", time - 1)
            .put("answeredAt", time).put("initial", "Synthèse fictive")
        attempts.put(review, JSONObject().put("draft", "Réponse inchangée").put("initial", "Réponse inchangée")
            .put("presentedAt", opened).put("answeredAt", opened + 1).put("hint", 4).put("revealed", true))
        journal.put("position", unit.getJSONArray("sequence").length() + 1)
            .put("extra", review).put("intermediateStudy", "Não").put("reviewOpenedAt", opened)
        val migration = editorialDiaryMigration("fr")
        val source = migration.key("NORMAL", "source")
        val destination = migration.key("NORMAL", "target")
        val raw = journal.toString()
        assertTrue(prefs.edit().putString(source, raw).commit())
        tap("Idiomas")
        openEditorialPractice()
        compose.onNodeWithText("Sua primeira resposta").assertExists()
        compose.onNodeWithText("Réponse inchangée").assertExists()
        assertEquals(raw, prefs.getString(source, null))
        assertEquals(raw, prefs.getString(destination, null))
        tap("Sair")
    }

    @Test fun editorialUpgradeDoesNotReplaceUnreadable007DiaryOrAnExistingTarget() {
        val prefs = app.getSharedPreferences("free-practice-v1", 0)
        assertTrue(prefs.edit().clear().commit())
        io { repo.changeProfile(br.com.pausa.core.Profile.NORMAL) }
        io { repo.selectLearning("de", "A1") }
        val migration = editorialDiaryMigration("de")
        val source = migration.key("NORMAL", "source")
        val target = migration.key("NORMAL", "target")
        val unreadable = "{diário incompleto"
        assertTrue(prefs.edit().putString(source, unreadable).commit())
        tap("Idiomas")
        openEditorialPractice()
        compose.onNodeWithText("O registro anterior foi preservado.", substring = true).assertExists()
        assertEquals(unreadable, prefs.getString(source, null))
        assertFalse(prefs.contains(target))
        tap("Sair")
        val unit = candidateAsset("competency-candidates/de.json")
        val current = editorialDraft(unit, "Rascunho atual").first.toString()
        assertTrue(prefs.edit().putString(target, current).commit())
        openEditorialPractice()
        compose.onNodeWithText("Rascunho atual").assertExists()
        assertEquals(current, prefs.getString(target, null))
        assertEquals(unreadable, prefs.getString(source, null))
        tap("Sair")
    }

    private fun openEditorialPractice() {
        compose.waitForIdle()
        tap("Estudo livre · sem nota ou minutos")
        compose.waitUntil(20_000) {
            shadowOf(Looper.getMainLooper()).idle()
            listOf("A1 · Prática experimental sem nota ou minutos", "Não foi possível abrir a unidade", "Escolha o progresso")
                .any { compose.onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    private fun candidateAsset(path: String): JSONObject {
        val asset = "composeResources/br.com.acclivitas.prototype.shared.resources/files/$path"
        return JSONObject(app.assets.open(asset).bufferedReader().use { it.readText() })
    }

    private fun editorialDiaryMigration(language: String): JSONObject {
        val entries = candidateAsset("practice-migration/0.0.7.json").getJSONArray("units")
        return (0 until entries.length()).map(entries::getJSONObject).single { it.getString("language") == language }
    }

    private fun JSONObject.key(scope: String, side: String): String {
        val identity = getJSONObject(side)
        val input = listOf(scope, getString("unitId"), identity.getString("candidateVersion"),
            identity.getString("contentHash")).joinToString("|")
        return "v2:" + java.security.MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    private fun editorialDraft(unit: JSONObject, draft: String, atSynthesis: Boolean = false): Pair<JSONObject, String> {
        val attempts = JSONObject()
        val choices = JSONObject()
        val groups = unit.getJSONArray("alternativeRouteGroups")
        val sequence = unit.getJSONArray("sequence")
        val tasks = unit.getJSONObject("tasks")
        val position = if (atSynthesis) sequence.length() else (0 until sequence.length()).first {
            tasks.optJSONObject(sequence.getString(it))?.getJSONObject("initial")?.getString("format") == "SHORT"
        }
        for (index in 0 until groups.length()) {
            val group = groups.getJSONObject(index)
            val default = group.getString("defaultTaskId")
            val members = group.getJSONArray("taskIds")
            if ((0..position.coerceAtMost(sequence.length() - 1)).any { sequence.getString(it) == default }) {
                choices.put(default, (0 until members.length()).map(members::getString).first { it != default })
            }
        }
        for (index in 0 until position) {
            val slot = sequence.getString(index)
            val id = choices.optString(slot, slot)
            val prompt = tasks.optJSONObject(id)?.getJSONObject("initial") ?: continue
            val original = prompt.optJSONArray("options")?.getString(0) ?: "Primeira resposta fictícia"
            attempts.put(id, JSONObject().put("draft", original).put("initial", original)
                .put("presentedAt", 1).put("answeredAt", 2).put("assistedBefore", true))
        }
        val slot = if (atSynthesis) unit.getJSONObject("synthesis").getString("id") else sequence.getString(position)
        val active = choices.optString(slot, slot)
        attempts.put(active, JSONObject().put("draft", draft).put("presentedAt", 3)
            .put("selectionStart", 0).put("selectionEnd", draft.length).put("hint", 2).put("assistedBefore", true))
        return JSONObject().put("position", position).put("attempts", attempts).put("choices", choices) to active
    }

    @Config(qualifiers = "pt-rBR-w320dp-h640dp-night")
    @Test fun freePracticeJapaneseAndKoreanStayReachableAtDoubleTextOnASmallScreen() {
        app.getSharedPreferences("free-practice-v1", 0).edit().clear().commit()
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        tap("Idiomas")
        for (code in listOf("ja", "ko")) {
            io { repo.selectLearning(code, "A1") }
            compose.waitForIdle()
            tap("Estudo livre · sem nota ou minutos")
            compose.waitUntil(20_000) {
                shadowOf(Looper.getMainLooper()).idle()
                compose.onAllNodesWithText("Etapa 1 de ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            compose.onNodeWithText("Sair").assertIsDisplayed()
            compose.onNodeWithText("Continuar prática").performScrollTo().assertIsDisplayed()
            captureNativeScreenshot(compose.activity, "free-practice-320-font200-$code", dialog = true)
            tap("Sair")
        }
    }

    @Test fun freePracticeFocusFollowsTheStudentAndChoiceIsExposedAsOneRadioGroup() {
        app.getSharedPreferences("free-practice-v1", 0).edit().clear().commit()
        io { repo.selectLearning("en", "A1") }
        tap("Idiomas")
        fun openPractice() {
            tap("Estudo livre · sem nota ou minutos")
            compose.waitUntil(20_000) {
                shadowOf(Looper.getMainLooper()).idle()
                compose.onAllNodesWithText("Etapa ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
        }
        openPractice()
        compose.onNode(isFocused() and hasText("Iniciar contato", substring = true)).assertExists()
        tap("Continuar prática")
        tap("Continuar prática")
        compose.onNode(isFocused() and hasText("Qual função", substring = true)).assertExists()
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).assertCountEquals(3)
        val options = listOf("Iniciar contato com cumprimento neutro", "Informar nome próprio e papel do colega", "Encerrar contato ao final da conversa")
        tap(options[1])
        compose.onNodeWithText(options[1]).assertIsSelected()
        compose.onNodeWithText(options[0]).assertIsNotSelected()
        tap(options[0])
        compose.onNodeWithText(options[0]).assertIsSelected()
        compose.onNodeWithText(options[1]).assertIsNotSelected()
        tap("Preciso de ajuda")
        compose.onNode(isFocused() and hasText("Pista")).assertExists()
        tap("Sair")
        openPractice()
        // Ao reabrir, o foco volta ao enunciado e não à orientação já aberta.
        compose.onNode(isFocused() and hasText("Qual função", substring = true)).assertExists()
        compose.onNodeWithText(options[0]).assertIsSelected()
        tap("Registrar resposta")
        compose.onNodeWithText("Sua primeira resposta").assertIsFocused()
        tap("Sair")
    }

    @Test fun freePracticeReviewAndPreviewBackStayWithinTheJournal() {
        val prefs = app.getSharedPreferences("free-practice-v1", 0)
        prefs.edit().clear().commit()
        io { repo.changeProfile(br.com.pausa.core.Profile.NORMAL) }
        io { repo.selectLearning("en", "A1") }
        val asset = "composeResources/br.com.acclivitas.prototype.shared.resources/files/competency-candidates/en.json"
        val unit = org.json.JSONObject(app.assets.open(asset).bufferedReader().use { it.readText() })
        val identity = listOf("unitId", "candidateVersion", "contentHash").joinToString("|") { unit.getString(it) }
        val key = "v2:" + java.security.MessageDigest.getInstance("SHA-256")
            .digest("NORMAL|$identity".toByteArray()).joinToString("") { "%02x".format(it) }
        val attempts = org.json.JSONObject()
        val sequence = unit.getJSONArray("sequence")
        val tasks = unit.getJSONObject("tasks")
        val anchor = System.currentTimeMillis() - 8 * 86_400_000L
        fun answered(id: String) {
            attempts.put(id, org.json.JSONObject().put("draft", "Exemplo")
                .put("initial", "Exemplo").put("presentedAt", anchor - 1).put("answeredAt", anchor))
        }
        val choices = org.json.JSONObject()
        val groups = unit.getJSONArray("alternativeRouteGroups")
        for (index in 0 until groups.length()) {
            val id = groups.getJSONObject(index).getString("defaultTaskId")
            choices.put(id, id)
        }
        for (index in 0 until sequence.length()) {
            val id = sequence.getString(index)
            if (tasks.has(id)) answered(id)
        }
        answered(unit.getJSONObject("synthesis").getString("id"))
        val journal = org.json.JSONObject().put("position", sequence.length() + 1)
            .put("choices", choices).put("attempts", attempts)
        assertTrue(prefs.edit().putString(key, journal.toString()).commit())
        tap("Idiomas")
        tap("Estudo livre · sem nota ou minutos")
        compose.waitUntil(20_000) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodesWithText("Resumo da prática").fetchSemanticsNodes().isNotEmpty()
        }
        tap("Prévia de compartilhamento")
        compose.onNodeWithText("Escolher aplicativo").assertExists()
        fun back() {
            compose.activity.runOnUiThread {
                org.robolectric.shadows.ShadowDialog.getLatestDialog().onBackPressed()
            }
            compose.waitForIdle()
        }
        back()
        compose.onNodeWithText("Escolher aplicativo").assertDoesNotExist()
        tap("Prefiro não informar")
        val first = compose.onAllNodesWithText("Revisar 1 ·", substring = true)[0]
        first.performScrollTo().performClick()
        compose.onNodeWithText("Voltar ao resumo").assertExists()
        back()
        compose.onNodeWithText("Resumo da prática").assertExists()
        tap("Sair")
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
