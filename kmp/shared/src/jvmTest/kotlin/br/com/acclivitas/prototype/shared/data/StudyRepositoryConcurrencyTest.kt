package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StudyRepositoryConcurrencyTest {

    private class FixedClock : StudyClock {
        override fun nowMillis(): Long = 1_700_000_000_000L
        override fun today(): LocalDate = LocalDate.parse("2026-11-27")
        override fun localNow(): LocalDateTime = LocalDateTime.parse("2026-11-27T12:00:00")
    }

    private class AtomicSequentialIds(private val prefix: String) : IdGenerator {
        private var counter = 0
        @Synchronized
        override fun nextId(): String {
            counter += 1
            return "$prefix-$counter"
        }
    }

    private fun testCatalog(): StudyCatalog {
        val items = (1..5).map { idx ->
            StudyItem(
                id = "conc-$idx",
                kind = ExerciseKind.CHOICE,
                prompt = "Question $idx",
                reference = "Option A",
                options = listOf("Option A", "Option B", "Option C", "Option D"),
                correctIndex = 0,
                explanation = "Option A is correct.",
                language = "en",
            )
        }
        val entry = StudyCatalogEntry(
            source = StudySource.Lesson("conc-en:0"),
            courseId = "conc-course",
            courseVersion = "v1",
            language = "en",
            title = "Concurrency Test Lesson",
            evaluationMode = EvaluationMode.VERIFIED,
            items = items,
        )
        return object : StudyCatalog {
            override fun findEntry(source: StudySource): StudyCatalogEntry? =
                if (source == entry.source) entry else null
        }
    }

    private suspend fun withTempDir(block: suspend (Path) -> Unit) {
        val tempDir = Files.createTempDirectory("acclivitas-e2a-conc-")
        try {
            block(tempDir)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    private fun openDb(path: Path): AcclivitasDatabase =
        createAcclivitasDatabaseBuilder(path.toAbsolutePath().toString()).build()

    @Test
    fun `eight concurrent final submissions across two instances yield five answers and one grant`() = runTest {
        withTempDir { tempDir ->
            val dbPath = tempDir.resolve("shared-concurrency.db")
            val catalog = testCatalog()
            val clock = FixedClock()
            val db1 = openDb(dbPath)
            val db2 = openDb(dbPath)
            try {
                val repo1 = RoomStudyRepository(db1, catalog, clock, AtomicSequentialIds("r1"))
                val repo2 = RoomStudyRepository(db2, catalog, clock, AtomicSequentialIds("r2"))
                repo1.initialize()
                repo2.initialize()

                val session = repo1.startStudy(StartStudy(StudySource.Lesson("conc-en:0"), countForBalance = true))
                session.items.take(4).forEach { item ->
                    repo1.submitAnswer(session.id, item.id, StudyAnswer.Choice(0))
                }
                repo2.refresh()

                val lastItem = session.items.last()
                val results = withContext(Dispatchers.IO) {
                    (0 until 8).map { idx ->
                        val targetRepo = if (idx % 2 == 0) repo1 else repo2
                        async {
                            targetRepo.submitAnswer(session.id, lastItem.id, StudyAnswer.Choice(0))
                        }
                    }.awaitAll()
                }

                assertTrue(results.all { it.isCompleted && it.score == 5 && it.grantedMs == 30_000L })

                val snap1 = repo1.refresh()
                val snap2 = repo2.refresh()
                assertEquals(5, snap1.activeSession!!.answers.size)
                assertEquals(5, snap2.activeSession!!.answers.size)
                assertEquals(1, snap1.bonusGrants.size)
                assertEquals(1, snap2.bonusGrants.size)
                assertEquals(1, snap1.budget.rewardCount)
                assertEquals(90_000L, snap1.budget.remainingMs)
                assertEquals(1, snap2.budget.rewardCount)
                assertEquals(90_000L, snap2.budget.remainingMs)

                // Also verify directly via DAO row count
                assertEquals(5, db1.dao().answersForSession(session.id).size)
                assertEquals(1, db1.dao().allGrants().size)
            } finally {
                db1.close()
                db2.close()
            }
        }
    }

    @Test
    fun `concurrent claimReturn across two instances authorizes at most once`() = runTest {
        withTempDir { tempDir ->
            val dbPath = tempDir.resolve("claim-concurrency.db")
            val catalog = testCatalog()
            val clock = FixedClock()
            val db1 = openDb(dbPath)
            val db2 = openDb(dbPath)
            try {
                val repo1 = RoomStudyRepository(db1, catalog, clock, AtomicSequentialIds("c1"))
                val repo2 = RoomStudyRepository(db2, catalog, clock, AtomicSequentialIds("c2"))
                repo1.initialize()
                repo2.initialize()

                repo1.setSimulatedPolicy(active = true, selectedApps = setOf("com.example.social"))
                val session = repo1.startStudy(
                    StartStudy(
                        source = StudySource.Lesson("conc-en:0"),
                        countForBalance = true,
                        originAppId = "com.example.social",
                    ),
                )
                session.items.forEach { item ->
                    repo1.submitAnswer(session.id, item.id, StudyAnswer.Choice(0))
                }
                repo2.refresh()

                val outcomes = withContext(Dispatchers.IO) {
                    (0 until 8).map { idx ->
                        val targetRepo = if (idx % 2 == 0) repo1 else repo2
                        async {
                            targetRepo.claimReturn(session.id)
                        }
                    }.awaitAll()
                }

                val authorized = outcomes.filter { it.authorized }
                val alreadyHandled = outcomes.filter { it.status == ReturnStatus.ALREADY_HANDLED }
                assertEquals(1, authorized.size)
                assertEquals("com.example.social", authorized.single().authorizedAppId)
                assertTrue(authorized.single().isSimulated)
                assertEquals(7, alreadyHandled.size)
                assertTrue(alreadyHandled.all { it.authorizedAppId == null && !it.claimConsumed })
            } finally {
                db1.close()
                db2.close()
            }
        }
    }
}
