package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StudyRepositoryJourneyTest {

    private class FakeStudyClock(
        var nowMs: Long = 1_700_000_000_000L,
        var currentLocalNow: LocalDateTime = LocalDateTime.parse("2026-11-27T10:00:00"),
    ) : StudyClock {
        override fun nowMillis(): Long = nowMs
        override fun today(): LocalDate = currentLocalNow.date
        override fun localNow(): LocalDateTime = currentLocalNow
    }

    private class SequentialIds(private val prefix: String = "id") : IdGenerator {
        private var counter = 0
        override fun nextId(): String {
            counter += 1
            return "$prefix-$counter"
        }
    }

    private class MutableTestCatalog(
        entries: Map<String, StudyCatalogEntry>,
    ) : StudyCatalog {
        val entriesByKey = entries.toMutableMap()

        override fun findEntry(source: StudySource): StudyCatalogEntry? = when (source) {
            is StudySource.Lesson -> entriesByKey["LESSON:${source.id}"]
            is StudySource.Deck -> entriesByKey["DECK:${source.id}"]
            StudySource.Review -> entriesByKey["REVIEW"]
        }
    }

    private fun verifiedLessonItems(prefix: String = "item", count: Int = 5): List<StudyItem> =
        (1..count).map { index ->
            when (index % 3) {
                1 -> StudyItem(
                    id = "$prefix-$index",
                    kind = ExerciseKind.CHOICE,
                    prompt = "Select greeting $index",
                    reference = "Hello $index",
                    options = listOf("Wrong", "Hello $index", "Other", "None"),
                    correctIndex = 1,
                    explanation = "Hello $index is the expected greeting.",
                    language = "en",
                )
                2 -> StudyItem(
                    id = "$prefix-$index",
                    kind = ExerciseKind.TEXT,
                    prompt = "Translate phrase $index",
                    reference = "Good morning $index",
                    accepted = listOf("Good morning $index"),
                    explanation = "Good morning $index is the reference answer.",
                    language = "en",
                )
                else -> StudyItem(
                    id = "$prefix-$index",
                    kind = ExerciseKind.GAP,
                    prompt = "Complete: Nice to ____ $index",
                    reference = "Nice to meet $index",
                    accepted = listOf("meet", "Nice to meet $index"),
                    explanation = "Use 'meet' in this greeting.",
                    language = "en",
                )
            }
        }

    private fun selfFlashcardItems(prefix: String = "flash", count: Int = 5): List<StudyItem> =
        (1..count).map { index ->
            StudyItem(
                id = "$prefix-$index",
                kind = ExerciseKind.FLASHCARD,
                prompt = "Term $index",
                reference = "Meaning $index",
                explanation = "Self-rated flashcard $index.",
                language = "en",
            )
        }

    private fun correctAnswerFor(item: StudyItem): StudyAnswer = when (item.kind) {
        ExerciseKind.CHOICE, ExerciseKind.LISTEN -> StudyAnswer.Choice(item.correctIndex)
        ExerciseKind.TEXT, ExerciseKind.GAP, ExerciseKind.SPEAK -> StudyAnswer.Text(item.accepted.first())
        ExerciseKind.FLASHCARD -> StudyAnswer.SelfRating(true)
    }

    private fun wrongAnswerFor(item: StudyItem): StudyAnswer = when (item.kind) {
        ExerciseKind.CHOICE, ExerciseKind.LISTEN -> StudyAnswer.Choice((item.correctIndex + 1) % item.options.size)
        ExerciseKind.TEXT, ExerciseKind.GAP, ExerciseKind.SPEAK -> StudyAnswer.Text("completely wrong answer")
        ExerciseKind.FLASHCARD -> StudyAnswer.SelfRating(false)
    }

    private fun defaultTestCatalog(): MutableTestCatalog {
        val lesson5 = StudyCatalogEntry(
            source = StudySource.Lesson("test-en-5:0"),
            courseId = "test-en-course",
            courseVersion = "v1",
            language = "en",
            title = "Test EN Verified 5",
            evaluationMode = EvaluationMode.VERIFIED,
            items = verifiedLessonItems("v5", 5),
            preparation = StudyPreparation(
                title = "Prep 5",
                summary = "Synthetic test preparation",
                notes = listOf("Hello = Olá"),
                isSyntheticSample = true,
            ),
        )
        val lesson3 = StudyCatalogEntry(
            source = StudySource.Lesson("test-en-3:0"),
            courseId = "test-en-course",
            courseVersion = "v1",
            language = "en",
            title = "Test EN Short 3",
            evaluationMode = EvaluationMode.VERIFIED,
            items = verifiedLessonItems("v3", 3),
        )
        val selfDeck = StudyCatalogEntry(
            source = StudySource.Deck("test-self-5"),
            courseId = null,
            courseVersion = "deck-v1",
            language = "en",
            title = "Test Self Flashcards",
            evaluationMode = EvaluationMode.SELF,
            items = selfFlashcardItems("self5", 5),
        )
        return MutableTestCatalog(
            mapOf(
                "LESSON:test-en-5:0" to lesson5,
                "LESSON:test-en-3:0" to lesson3,
                "DECK:test-self-5" to selfDeck,
            ),
        )
    }

    private suspend fun withTempDir(block: suspend (Path) -> Unit) {
        val tempDir = Files.createTempDirectory("acclivitas-e2a-journey-")
        try {
            block(tempDir)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    private fun openDb(tempDir: Path, fileName: String = "test.db"): AcclivitasDatabase =
        createAcclivitasDatabaseBuilder(tempDir.resolve(fileName).toAbsolutePath().toString()).build()

    @Test
    fun `three of five grants zero while four and five grant profile bonus`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val db = openDb(tempDir)
            try {
                val repo = RoomStudyRepository(db, defaultTestCatalog(), clock, SequentialIds("s"))
                repo.initialize()
                repo.setSimulatedPolicy(active = true, selectedApps = setOf("com.example.social"))
                repo.consumeSimulatedTime(60_000L, "com.example.social", screenUnlocked = true)
                assertEquals(0L, repo.state.value!!.budget.remainingMs)

                // 3/5 -> no bonus, no completion
                val s3 = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                assertTrue(s3.rewardEligible)
                s3.items.forEachIndexed { idx, item ->
                    val ans = if (idx < 3) correctAnswerFor(item) else wrongAnswerFor(item)
                    repo.submitAnswer(s3.id, item.id, ans)
                }
                val after3 = repo.state.value!!
                assertEquals(3, after3.activeSession!!.score)
                assertEquals(0L, after3.activeSession!!.grantedMs)
                assertEquals(0L, after3.budget.remainingMs)
                assertEquals(0, after3.budget.rewardCount)
                assertTrue(after3.bonusGrants.isEmpty())
                assertTrue(after3.completions.isEmpty())

                // 4/5 DEMO -> +30s bonus + lesson completion
                val s4 = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                s4.items.forEachIndexed { idx, item ->
                    val ans = if (idx < 4) correctAnswerFor(item) else wrongAnswerFor(item)
                    repo.submitAnswer(s4.id, item.id, ans)
                }
                val after4 = repo.state.value!!
                assertEquals(4, after4.activeSession!!.score)
                assertEquals(30_000L, after4.activeSession!!.grantedMs)
                assertEquals(30_000L, after4.budget.remainingMs)
                assertEquals(1, after4.budget.rewardCount)
                assertEquals(1, after4.bonusGrants.size)
                assertEquals(1, after4.completions.size)
                val firstCompletionAt = after4.completions.single().completedAtMs

                // 5/5 NORMAL -> +5 min (300_000 ms), preserves completion timestamp per profile
                clock.nowMs += 5_000L
                repo.changeProfile(Profile.NORMAL)
                val s5 = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                s5.items.forEach { item -> repo.submitAnswer(s5.id, item.id, correctAnswerFor(item)) }
                val after5 = repo.state.value!!
                assertEquals(5, after5.activeSession!!.score)
                assertEquals(300_000L, after5.activeSession!!.grantedMs)
                assertEquals(1_800_000L + 300_000L, after5.budget.remainingMs)
                assertEquals(1, after5.budget.rewardCount)
                assertEquals(1, after5.completions.size)

                // Re-completing in DEMO preserves original completion timestamp
                repo.changeProfile(Profile.DEMO)
                clock.nowMs += 5_000L
                val s4Again = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                s4Again.items.forEach { item -> repo.submitAnswer(s4Again.id, item.id, correctAnswerFor(item)) }
                assertEquals(firstCompletionAt, repo.state.value!!.completions.single().completedAtMs)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `free study self mode under five items and seventh bonus do not grant`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val db = openDb(tempDir)
            try {
                val repo = RoomStudyRepository(db, defaultTestCatalog(), clock, SequentialIds("f"))
                repo.initialize()
                repo.setSimulatedPolicy(active = true, selectedApps = setOf("com.example.social"))
                repo.consumeSimulatedTime(60_000L, "com.example.social")
                assertEquals(0L, repo.state.value!!.budget.remainingMs)

                // 1. Free study ("só estudar"): no bonus, still records verified progress + lesson completion
                val freeSession = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = false))
                assertFalse(freeSession.countForBalance)
                assertFalse(freeSession.rewardEligible)
                freeSession.items.forEach { repo.submitAnswer(freeSession.id, it.id, correctAnswerFor(it)) }
                val afterFree = repo.state.value!!
                assertEquals(5, afterFree.activeSession!!.score)
                assertEquals(0L, afterFree.activeSession!!.grantedMs)
                assertEquals(0L, afterFree.budget.remainingMs)
                assertEquals(0, afterFree.budget.rewardCount)
                assertEquals(5, afterFree.progress.sumOf { it.verified.seen })
                assertEquals(1, afterFree.completions.size)

                // 2. SELF mode: separates declarations from verified grade/progress and never grants
                val selfSession = repo.startStudy(StartStudy(StudySource.Deck("test-self-5"), countForBalance = true))
                assertEquals(EvaluationMode.SELF, selfSession.evaluationMode)
                assertFalse(selfSession.rewardEligible)
                selfSession.items.forEachIndexed { idx, item ->
                    repo.submitAnswer(selfSession.id, item.id, StudyAnswer.SelfRating(idx < 4))
                }
                val afterSelf = repo.state.value!!
                assertNull(afterSelf.activeSession!!.score)
                assertEquals(4, afterSelf.activeSession!!.declaredRememberedCount)
                assertEquals(0L, afterSelf.activeSession!!.grantedMs)
                assertEquals(0, afterSelf.budget.rewardCount)
                val selfProgress = afterSelf.progress.filter { it.verified.questionId.startsWith("self5-") }
                assertEquals(5, selfProgress.sumOf { it.declaredSeen })
                assertEquals(4, selfProgress.sumOf { it.declaredCorrect })
                assertEquals(0, selfProgress.sumOf { it.verified.seen })
                assertEquals(0, selfProgress.sumOf { it.verified.correct })

                // 3. Under 5 items (<5): ineligible and never grants
                val shortSession = repo.startStudy(StartStudy(StudySource.Lesson("test-en-3:0"), countForBalance = true))
                assertEquals(3, shortSession.items.size)
                assertFalse(shortSession.rewardEligible)
                shortSession.items.forEach { repo.submitAnswer(shortSession.id, it.id, correctAnswerFor(it)) }
                val afterShort = repo.state.value!!
                assertEquals(0L, afterShort.activeSession!!.grantedMs)
                assertEquals(0, afterShort.budget.rewardCount)
                assertEquals(1, afterShort.completions.size) // 3-item lesson does not meet 5-item lesson completion or wait - check rule!

                // 4. Cap of 6 bonuses: 6 grants succeed, 7th does not grant
                repeat(6) {
                    val s = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                    assertTrue(s.rewardEligible)
                    s.items.forEach { item -> repo.submitAnswer(s.id, item.id, correctAnswerFor(item)) }
                }
                val atCap = repo.state.value!!
                assertEquals(6, atCap.budget.rewardCount)
                assertEquals(6 * 30_000L, atCap.budget.remainingMs)
                assertEquals(6, atCap.bonusGrants.size)

                val seventh = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                assertFalse(seventh.rewardEligible)
                seventh.items.forEach { item -> repo.submitAnswer(seventh.id, item.id, correctAnswerFor(item)) }
                val afterSeventh = repo.state.value!!
                assertEquals(6, afterSeventh.budget.rewardCount)
                assertEquals(6 * 30_000L, afterSeventh.budget.remainingMs)
                assertEquals(0L, afterSeventh.activeSession!!.grantedMs)
                assertEquals(6, afterSeventh.bonusGrants.size)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `inactive simulated monitor still grants bonus while return is denied and consumes claim`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val db = openDb(tempDir)
            try {
                val repo = RoomStudyRepository(db, defaultTestCatalog(), clock, SequentialIds("m"))
                repo.initialize()
                // Select app while monitor stays inactive (paused)
                repo.setSimulatedPolicy(active = false, selectedApps = setOf("com.example.social"))
                assertFalse(repo.state.value!!.settings.simulatedPolicy.active)
                assertEquals(AccessDecision.PAUSED, repo.state.value!!.accessDecision)

                val session = repo.startStudy(
                    StartStudy(
                        source = StudySource.Lesson("test-en-5:0"),
                        countForBalance = true,
                        originAppId = "com.example.social",
                    ),
                )
                assertTrue(session.rewardEligible)
                session.items.forEach { repo.submitAnswer(session.id, it.id, correctAnswerFor(it)) }

                val afterFinish = repo.state.value!!
                assertEquals(30_000L, afterFinish.activeSession!!.grantedMs)
                assertEquals(60_000L + 30_000L, afterFinish.budget.remainingMs)
                assertEquals(1, afterFinish.budget.rewardCount)
                assertEquals(1, afterFinish.bonusGrants.size)

                val returnOutcome = repo.claimReturn(session.id)
                assertFalse(returnOutcome.authorized)
                assertEquals(ReturnStatus.DENIED_PAUSED, returnOutcome.status)
                assertNull(returnOutcome.authorizedAppId)
                assertTrue(returnOutcome.claimConsumed)
                assertTrue(returnOutcome.isSimulated)

                // Activating monitor afterwards does NOT allow re-claiming the already-consumed return
                repo.setSimulatedPolicy(active = true)
                val secondClaim = repo.claimReturn(session.id)
                assertFalse(secondClaim.authorized)
                assertEquals(ReturnStatus.ALREADY_HANDLED, secondClaim.status)
                assertNull(secondClaim.authorizedAppId)
                assertFalse(secondClaim.claimConsumed)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `reopening database preserves frozen snapshot last feedback pending ack and grant`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val catalog = defaultTestCatalog()
            lateinit var sessionId: String
            lateinit var lastItemId: String

            val db1 = openDb(tempDir, "reopen.db")
            try {
                val repo1 = RoomStudyRepository(db1, catalog, clock, SequentialIds("r"))
                repo1.initialize()
                repo1.setSimulatedPolicy(active = true, selectedApps = setOf("com.example.social"))

                val session = repo1.startStudy(
                    StartStudy(
                        source = StudySource.Lesson("test-en-5:0"),
                        countForBalance = true,
                        originAppId = "com.example.social",
                    ),
                )
                sessionId = session.id
                lastItemId = session.items.last().id

                // Answer items 0..3 and acknowledge feedback for 0..3
                session.items.take(4).forEach { item ->
                    repo1.submitAnswer(session.id, item.id, correctAnswerFor(item))
                    repo1.acknowledgeFeedback(session.id, item.id)
                }
                // Answer final item 4 WITHOUT acknowledging final feedback yet
                val completed = repo1.submitAnswer(session.id, lastItemId, correctAnswerFor(session.items.last()))
                assertTrue(completed.isCompleted)
                assertEquals(5, completed.score)
                assertEquals(30_000L, completed.grantedMs)
                assertEquals(4, completed.feedbackAcknowledgedCount)
                assertTrue(completed.awaitingFinalFeedbackAck)
                assertFalse(completed.isResultReady)
            } finally {
                db1.close()
            }

            // Mutate catalog to v2 before reopening!
            catalog.entriesByKey["LESSON:test-en-5:0"] = StudyCatalogEntry(
                source = StudySource.Lesson("test-en-5:0"),
                courseId = "test-en-course",
                courseVersion = "v2-changed",
                language = "en",
                title = "Changed Catalog Title",
                evaluationMode = EvaluationMode.VERIFIED,
                items = verifiedLessonItems("changed-v2", 5),
            )

            val db2 = openDb(tempDir, "reopen.db")
            try {
                val repo2 = RoomStudyRepository(db2, catalog, clock, SequentialIds("r2"))
                val reopened = repo2.initialize()

                assertEquals(setOf("com.example.social"), reopened.settings.simulatedPolicy.selectedApps)
                assertTrue(reopened.settings.simulatedPolicy.active)
                assertEquals(90_000L, reopened.budget.remainingMs)
                assertEquals(1, reopened.budget.rewardCount)
                assertEquals(1, reopened.bonusGrants.size)

                val reopenedSession = reopened.activeSession
                assertNotNull(reopenedSession)
                assertEquals(sessionId, reopenedSession.id)
                assertEquals("v1", reopenedSession.courseVersion)
                assertEquals("v5-1", reopenedSession.items.first().id)
                assertEquals("Select greeting 1", reopenedSession.items.first().prompt)
                assertEquals(5, reopenedSession.answers.size)
                assertEquals(4, reopenedSession.feedbackAcknowledgedCount)
                assertTrue(reopenedSession.awaitingFinalFeedbackAck)
                assertEquals(lastItemId, reopenedSession.lastAnsweredItem?.id)

                // Acknowledging last feedback unlocks result WITHOUT granting a second bonus
                val afterAck = repo2.acknowledgeFeedback(sessionId, lastItemId)
                assertEquals(5, afterAck.feedbackAcknowledgedCount)
                assertFalse(afterAck.awaitingFinalFeedbackAck)
                assertTrue(afterAck.isResultReady)
                assertEquals(90_000L, repo2.state.value!!.budget.remainingMs)
                assertEquals(1, repo2.state.value!!.budget.rewardCount)
                assertEquals(1, repo2.state.value!!.bonusGrants.size)

                // Idempotent repeated ack
                val ackAgain = repo2.acknowledgeFeedback(sessionId, lastItemId)
                assertEquals(5, ackAgain.feedbackAcknowledgedCount)
            } finally {
                db2.close()
            }
        }
    }

    @Test
    fun `focus preserves bonus prevents consumption and denied claim consumes return`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock(
                currentLocalNow = LocalDateTime.parse("2026-11-27T09:30:00"),
            )
            val db = openDb(tempDir)
            try {
                val repo = RoomStudyRepository(db, defaultTestCatalog(), clock, SequentialIds("fc"))
                repo.initialize()
                repo.setSimulatedPolicy(
                    active = true,
                    selectedApps = setOf("com.example.social"),
                    focusWindow = FocusWindow.create(enabled = true, startMinute = 9 * 60, endMinute = 10 * 60),
                )
                assertEquals(AccessDecision.FOCUS, repo.state.value!!.accessDecision)

                // Consumption during focus must NOT reduce remaining balance
                val budgetDuringFocus = repo.consumeSimulatedTime(45_000L, "com.example.social", screenUnlocked = true)
                assertEquals(60_000L, budgetDuringFocus.remainingMs)
                assertEquals(0L, budgetDuringFocus.consumedMs)

                // Study & earn bonus during focus
                val session = repo.startStudy(
                    StartStudy(
                        source = StudySource.Lesson("test-en-5:0"),
                        countForBalance = true,
                        originAppId = "com.example.social",
                    ),
                )
                // Pending session claim does NOT consume claim!
                val pendingClaim = repo.claimReturn(session.id)
                assertEquals(ReturnStatus.NOT_COMPLETED, pendingClaim.status)
                assertFalse(pendingClaim.claimConsumed)

                session.items.forEach { repo.submitAnswer(session.id, it.id, correctAnswerFor(it)) }
                assertEquals(90_000L, repo.state.value!!.budget.remainingMs)

                // Claim return during focus -> denied, bonus preserved, claim CONSUMED
                val denied = repo.claimReturn(session.id)
                assertFalse(denied.authorized)
                assertEquals(ReturnStatus.DENIED_FOCUS, denied.status)
                assertNull(denied.authorizedAppId)
                assertTrue(denied.claimConsumed)
                assertEquals(90_000L, repo.state.value!!.budget.remainingMs)

                // Advance clock past focus window (10:05) -> claim already consumed, still NOT authorized
                clock.currentLocalNow = LocalDateTime.parse("2026-11-27T10:05:00")
                val refreshed = repo.refresh()
                assertEquals(AccessDecision.ALLOWED, refreshed.accessDecision)
                val retryAfterFocus = repo.claimReturn(session.id)
                assertFalse(retryAfterFocus.authorized)
                assertEquals(ReturnStatus.ALREADY_HANDLED, retryAfterFocus.status)
                assertNull(retryAfterFocus.authorizedAppId)

                // Session without origin never authorizes return
                val noOrigin = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), originAppId = null))
                noOrigin.items.forEach { repo.submitAnswer(noOrigin.id, it.id, correctAnswerFor(it)) }
                val noOriginClaim = repo.claimReturn(noOrigin.id)
                assertFalse(noOriginClaim.authorized)
                assertEquals(ReturnStatus.NO_ORIGIN, noOriginClaim.status)
                assertNull(noOriginClaim.authorizedAppId)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `normal day backward does not renew new day renews once and rejects old attempt`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock(
                nowMs = 1_700_000_000_000L,
                currentLocalNow = LocalDateTime.parse("2026-11-27T14:00:00"),
            )
            val db = openDb(tempDir)
            try {
                val repo = RoomStudyRepository(db, defaultTestCatalog(), clock, SequentialIds("day"))
                repo.initialize()
                repo.changeProfile(Profile.NORMAL)
                repo.setSimulatedPolicy(active = true, selectedApps = setOf("com.example.social"))

                val day1Budget = repo.state.value!!.budget
                assertEquals("2026-11-27", day1Budget.period)
                val gen1 = day1Budget.generation

                // Consume 300s and earn 1 bonus on day 1
                repo.consumeSimulatedTime(300_000L, "com.example.social")
                val completedDay1 = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0")))
                completedDay1.items.forEach { repo.submitAnswer(completedDay1.id, it.id, correctAnswerFor(it)) }
                assertEquals(1, repo.state.value!!.budget.rewardCount)
                assertEquals(1_800_000L, repo.state.value!!.budget.remainingMs)

                // Start a second session on day 1 and answer 4/5
                val oldAttempt = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0")))
                oldAttempt.items.take(4).forEach { repo.submitAnswer(oldAttempt.id, it.id, correctAnswerFor(it)) }

                // Clock moves BACKWARD to 2026-11-26 -> NO renewal!
                clock.currentLocalNow = LocalDateTime.parse("2026-11-26T23:00:00")
                val afterBackward = repo.refresh()
                assertEquals("2026-11-27", afterBackward.budget.period)
                assertEquals(gen1, afterBackward.budget.generation)
                assertEquals(1, afterBackward.budget.rewardCount)
                assertEquals(1_800_000L, afterBackward.budget.remainingMs)

                // Clock moves FORWARD to 2026-11-28 -> renews ONCE!
                clock.currentLocalNow = LocalDateTime.parse("2026-11-28T08:00:00")
                val afterNewDay = repo.refresh()
                val gen2 = afterNewDay.budget.generation
                assertEquals("2026-11-28", afterNewDay.budget.period)
                assertNotEquals(gen1, gen2)
                assertEquals(1_800_000L, afterNewDay.budget.remainingMs)
                assertEquals(0, afterNewDay.budget.rewardCount)
                assertEquals(0L, afterNewDay.budget.consumedMs)

                // Refresh again on same day 2026-11-28 -> does NOT renew again
                repo.consumeSimulatedTime(60_000L, "com.example.social")
                val sameDayRefresh = repo.refresh()
                assertEquals(gen2, sameDayRefresh.budget.generation)
                assertEquals(1_740_000L, sameDayRefresh.budget.remainingMs)

                // Old attempt from gen1 CANNOT submit 5th answer or grant bonus in gen2
                val lastItem = oldAttempt.items.last()
                assertFailsWith<IllegalStateException> {
                    repo.submitAnswer(oldAttempt.id, lastItem.id, correctAnswerFor(lastItem))
                }
                assertEquals(gen2, repo.state.value!!.budget.generation)
                assertEquals(0, repo.state.value!!.budget.rewardCount)
                assertEquals(1_740_000L, repo.state.value!!.budget.remainingMs)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `invalid or blank input does not mutate state and duplicate answer is idempotent`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val db = openDb(tempDir)
            try {
                val repo = RoomStudyRepository(db, defaultTestCatalog(), clock, SequentialIds("inv"))
                repo.initialize()
                val session = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0")))
                val item0 = session.items[0] // CHOICE
                val item1 = session.items[1] // TEXT

                // Out-of-range choice index does not record answer or progress
                assertFailsWith<IllegalArgumentException> {
                    repo.submitAnswer(session.id, item0.id, StudyAnswer.Choice(99))
                }
                assertEquals(0, repo.state.value!!.activeSession!!.answers.size)
                assertTrue(repo.state.value!!.progress.isEmpty())

                // Incompatible SelfRating on VERIFIED session fails cleanly
                assertFailsWith<IllegalArgumentException> {
                    repo.submitAnswer(session.id, item0.id, StudyAnswer.SelfRating(true))
                }
                assertEquals(0, repo.state.value!!.activeSession!!.answers.size)

                // Answering item0 works and repeating item0 is idempotent
                repo.submitAnswer(session.id, item0.id, correctAnswerFor(item0))
                val afterRepeat = repo.submitAnswer(session.id, item0.id, wrongAnswerFor(item0))
                assertEquals(1, afterRepeat.answers.size)
                assertTrue(afterRepeat.answers.single().correct)
                assertEquals(1, repo.state.value!!.progress.single().verified.seen)

                // Blank text input on item1 fails without recording a wrong answer
                assertFailsWith<IllegalArgumentException> {
                    repo.submitAnswer(session.id, item1.id, StudyAnswer.Text("   "))
                }
                assertEquals(1, repo.state.value!!.activeSession!!.answers.size)
                assertEquals(1, repo.state.value!!.progress.single().verified.seen)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `prototype sample english catalog completes five items end to end`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val db = openDb(tempDir)
            try {
                val entry = PrototypeSampleCatalog.findEntry(StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID))
                assertNotNull(entry)
                assertEquals(5, entry.items.size)
                assertEquals(setOf(ExerciseKind.CHOICE, ExerciseKind.TEXT, ExerciseKind.GAP), entry.items.map { it.kind }.toSet())
                assertNotNull(entry.preparation)
                assertTrue(entry.preparation!!.isSyntheticSample)
                assertTrue(entry.preparation!!.notes.isNotEmpty())
                assertTrue(entry.items.all { it.explanation.isNotBlank() })

                val repo = RoomStudyRepository(db, PrototypeSampleCatalog, clock, SequentialIds("sample"))
                repo.initialize()
                val session = repo.startStudy(StartStudy(entry.source, countForBalance = true))
                assertEquals(PrototypeSampleCatalog.COURSE_VERSION, session.courseVersion)

                val answers = listOf(
                    StudyAnswer.Choice(1),
                    StudyAnswer.Text("I'm fine, thank you!"),
                    StudyAnswer.Text("meet"),
                    StudyAnswer.Choice(1),
                    StudyAnswer.Text("How are you?"),
                )
                session.items.zip(answers).forEach { (item, ans) ->
                    repo.submitAnswer(session.id, item.id, ans)
                }
                val finalSnapshot = repo.state.value!!
                assertEquals(5, finalSnapshot.activeSession!!.score)
                assertEquals(30_000L, finalSnapshot.activeSession!!.grantedMs)
                assertEquals(1, finalSnapshot.completions.size)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `completed recent session awaiting final feedback stays activeSession despite older pending session`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val catalog = defaultTestCatalog()
            val lessonSource = StudySource.Lesson("test-en-5:0")
            lateinit var sessionAId: String
            lateinit var sessionBId: String

            val db1 = openDb(tempDir, "active-session-regression.db")
            try {
                val repo1 = RoomStudyRepository(db1, catalog, clock, SequentialIds("reg1"))
                repo1.initialize()

                val sessionA = repo1.startStudy(StartStudy(lessonSource, countForBalance = true))
                sessionAId = sessionA.id
                repo1.submitAnswer(sessionA.id, sessionA.items.first().id, correctAnswerFor(sessionA.items.first()))

                val sessionB = repo1.startStudy(StartStudy(lessonSource, countForBalance = false))
                sessionBId = sessionB.id
                assertNotEquals(sessionAId, sessionBId)

                lateinit var completedB: StudySession
                sessionB.items.forEach { item ->
                    completedB = repo1.submitAnswer(sessionB.id, item.id, correctAnswerFor(item))
                }
                assertTrue(completedB.isCompleted)
                assertTrue(completedB.awaitingFinalFeedbackAck)

                val refreshed = repo1.refresh()
                assertEquals(sessionBId, refreshed.activeSession?.id)
                assertTrue(refreshed.activeSession!!.awaitingFinalFeedbackAck)
            } finally {
                db1.close()
            }

            val db2 = openDb(tempDir, "active-session-regression.db")
            try {
                val repo2 = RoomStudyRepository(db2, catalog, clock, SequentialIds("reg2"))
                val reopened = repo2.initialize()
                assertEquals(sessionBId, reopened.activeSession?.id)
                assertTrue(reopened.activeSession!!.awaitingFinalFeedbackAck)
            } finally {
                db2.close()
            }
        }
    }

    @Test
    fun `activeSession pointer isolates profiles across reopen and clears on normal day rollover without deleting sessions`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock(
                nowMs = 1_795_737_600_000L,
                currentLocalNow = LocalDateTime.parse("2026-11-27T10:00:00"),
            )
            val catalog = defaultTestCatalog()
            lateinit var demoSessionId: String
            lateinit var normalSessionId: String

            val db1 = openDb(tempDir, "active-pointer-profiles.db")
            try {
                val repo1 = RoomStudyRepository(db1, catalog, clock, SequentialIds("ap1"))
                repo1.initialize()

                val demoSession = repo1.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                demoSessionId = demoSession.id

                repo1.changeProfile(Profile.NORMAL)
                assertNull(repo1.state.value!!.activeSession)

                val normalSession = repo1.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = false))
                normalSessionId = normalSession.id
                assertEquals(normalSessionId, repo1.state.value!!.activeSession?.id)

                repo1.changeProfile(Profile.DEMO)
                assertEquals(demoSessionId, repo1.state.value!!.activeSession?.id)
            } finally {
                db1.close()
            }

            val db2 = openDb(tempDir, "active-pointer-profiles.db")
            try {
                val repo2 = RoomStudyRepository(db2, catalog, clock, SequentialIds("ap2"))
                val reopenedDemo = repo2.initialize()
                assertEquals(Profile.DEMO, reopenedDemo.settings.activeProfile)
                assertEquals(demoSessionId, reopenedDemo.activeSession?.id)

                val switchedNormal = repo2.changeProfile(Profile.NORMAL)
                assertEquals(normalSessionId, switchedNormal.activeSession?.id)

                clock.currentLocalNow = LocalDateTime.parse("2026-11-28T08:00:00")
                val rolledOver = repo2.refresh()
                assertNull(rolledOver.activeSession)
                assertEquals(1, rolledOver.sessions.size)
                assertEquals(normalSessionId, rolledOver.sessions.single().id)
            } finally {
                db2.close()
            }
        }
    }

    @Test
    fun `draft choice and text persist across reopen delete on submit and never resurrect`() = runTest {
        withTempDir { tempDir ->
            val clock = FakeStudyClock()
            val catalog = defaultTestCatalog()
            lateinit var sessionId: String
            lateinit var item0Id: String
            lateinit var item1Id: String

            val db1 = openDb(tempDir, "draft-reopen.db")
            try {
                val repo1 = RoomStudyRepository(db1, catalog, clock, SequentialIds("dr1"))
                repo1.initialize()
                val session = repo1.startStudy(StartStudy(StudySource.Lesson("test-en-5:0"), countForBalance = true))
                sessionId = session.id
                item0Id = session.items[0].id // CHOICE
                item1Id = session.items[1].id // TEXT

                // Saving draft for future item fails without mutating answers or progress
                assertFailsWith<IllegalStateException> {
                    repo1.saveDraft(sessionId, item1Id, StudyAnswer.Text("too early"))
                }

                // Save CHOICE draft on item0 -> persists without recording answer/progress/grant
                val withChoiceDraft = repo1.saveDraft(sessionId, item0Id, StudyAnswer.Choice(1))
                assertEquals(StudyAnswer.Choice(1), withChoiceDraft.currentDraft?.answer)
                assertTrue(withChoiceDraft.answers.isEmpty())
                assertTrue(repo1.state.value!!.progress.isEmpty())
                assertTrue(repo1.state.value!!.bonusGrants.isEmpty())
            } finally {
                db1.close()
            }

            val db2 = openDb(tempDir, "draft-reopen.db")
            try {
                val repo2 = RoomStudyRepository(db2, catalog, clock, SequentialIds("dr2"))
                val reopened = repo2.initialize()
                val restored = reopened.activeSession!!
                assertEquals(sessionId, restored.id)
                assertEquals(item0Id, restored.currentDraft?.itemId)
                assertEquals(StudyAnswer.Choice(1), restored.currentDraft?.answer)

                // Submit item0 -> deletes item0 draft in the same TX
                val afterItem0 = repo2.submitAnswer(sessionId, item0Id, StudyAnswer.Choice(1))
                assertEquals(1, afterItem0.answers.size)
                assertNull(afterItem0.currentDraft)

                // Late saveDraft on already-answered item0 NEVER resurrects draft
                val afterLateSave = repo2.saveDraft(sessionId, item0Id, StudyAnswer.Choice(2))
                assertNull(afterLateSave.currentDraft)
                assertEquals(1, afterLateSave.answers.size)

                // Save TEXT draft on item1 -> persists across reopen
                val withTextDraft = repo2.saveDraft(sessionId, item1Id, StudyAnswer.Text("Good morning"))
                assertEquals(StudyAnswer.Text("Good morning"), withTextDraft.currentDraft?.answer)
            } finally {
                db2.close()
            }

            val db3 = openDb(tempDir, "draft-reopen.db")
            try {
                val repo3 = RoomStudyRepository(db3, catalog, clock, SequentialIds("dr3"))
                val reopened3 = repo3.initialize()
                assertEquals(StudyAnswer.Text("Good morning"), reopened3.activeSession?.currentDraft?.answer)

                // Clearing draft removes it cleanly
                val cleared = repo3.saveDraft(sessionId, item1Id, null)
                assertNull(cleared.currentDraft)
            } finally {
                db3.close()
            }
        }
    }

    @Serializable
    private data class RoomSchemaFile(
        val database: RoomSchemaDatabase,
    )

    @Serializable
    private data class RoomSchemaDatabase(
        val entities: List<RoomSchemaEntity>,
        val setupQueries: List<String> = emptyList(),
    )

    @Serializable
    private data class RoomSchemaEntity(
        val tableName: String,
        val createSql: String,
        val indices: List<RoomSchemaIndex> = emptyList(),
    )

    @Serializable
    private data class RoomSchemaIndex(
        val createSql: String,
    )

    @Test
    fun `migration from v1 database to v2 preserves existing data and enables drafts`() = runTest {
        withTempDir { tempDir ->
            val schemaResource = "br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase/1.json"
            val schemaJson = checkNotNull(
                this@StudyRepositoryJourneyTest::class.java.classLoader.getResourceAsStream(schemaResource),
            ) { "Missing checked-in Room schema v1 resource: $schemaResource" }
                .bufferedReader()
                .use { it.readText() }
            val schema = Json { ignoreUnknownKeys = true }.decodeFromString<RoomSchemaFile>(schemaJson)

            val ddlStatements = buildList {
                schema.database.entities.forEach { entity ->
                    add(entity.createSql.replace("\${TABLE_NAME}", entity.tableName))
                    entity.indices.forEach { index ->
                        add(index.createSql.replace("\${TABLE_NAME}", entity.tableName))
                    }
                }
                addAll(schema.database.setupQueries)
            }

            val dbPath = tempDir.resolve("v1-upgrade.db").toAbsolutePath().toString()
            val driver = androidx.sqlite.driver.bundled.BundledSQLiteDriver()
            val v1Conn = driver.open(dbPath)
            try {
                (
                    ddlStatements + listOf(
                        "INSERT INTO `settings` VALUES (1, 'NORMAL', 1, '[\"com.example.social\"]', 1, 540, 600, 30)",
                        "INSERT INTO `budgets` VALUES ('DEMO', '2026-11-27', 'gen-demo-legacy', 60000, 60000, 0, 0)",
                        "INSERT INTO `budgets` VALUES ('NORMAL', '2026-11-27', 'gen-legacy', 1800000, 123000, 1677000, 0)",
                        "PRAGMA user_version = 1",
                    )
                ).forEach { sql ->
                    val stmt = v1Conn.prepare(sql)
                    try {
                        stmt.step()
                    } finally {
                        stmt.close()
                    }
                }
            } finally {
                v1Conn.close()
            }

            val clock = FakeStudyClock(
                nowMs = 1_795_737_600_000L,
                currentLocalNow = LocalDateTime.parse("2026-11-27T10:00:00"),
            )
            lateinit var draftedSessionId: String

            val migratedDb = createAcclivitasDatabaseBuilder(dbPath).build()
            try {
                val repo = RoomStudyRepository(migratedDb, defaultTestCatalog(), clock, SequentialIds("mig"))
                val snapshot = repo.initialize()
                assertEquals(Profile.NORMAL, snapshot.settings.activeProfile)
                assertTrue(snapshot.settings.simulatedPolicy.active)
                assertEquals(setOf("com.example.social"), snapshot.settings.simulatedPolicy.selectedApps)
                assertEquals(FocusWindow.create(true, 540, 600), snapshot.settings.simulatedPolicy.focusWindow)

                assertEquals(Profile.NORMAL, snapshot.budget.profile)
                assertEquals("2026-11-27", snapshot.budget.period)
                assertEquals("gen-legacy", snapshot.budget.generation)
                assertEquals(1_800_000L, snapshot.budget.baseMs)
                assertEquals(123_000L, snapshot.budget.remainingMs)
                assertEquals(1_677_000L, snapshot.budget.consumedMs)
                assertEquals(0, snapshot.budget.rewardCount)

                val session = repo.startStudy(StartStudy(StudySource.Lesson("test-en-5:0")))
                draftedSessionId = session.id
                val drafted = repo.saveDraft(session.id, session.items[0].id, StudyAnswer.Choice(1))
                assertEquals(StudyAnswer.Choice(1), drafted.currentDraft?.answer)
            } finally {
                migratedDb.close()
            }

            val reopenedDb = createAcclivitasDatabaseBuilder(dbPath).build()
            try {
                val repo2 = RoomStudyRepository(reopenedDb, defaultTestCatalog(), clock, SequentialIds("mig2"))
                val reopened = repo2.initialize()
                assertEquals(123_000L, reopened.budget.remainingMs)
                assertEquals(draftedSessionId, reopened.activeSession?.id)
                assertEquals(StudyAnswer.Choice(1), reopened.activeSession?.currentDraft?.answer)
            } finally {
                reopenedDb.close()
            }
        }
    }
}
