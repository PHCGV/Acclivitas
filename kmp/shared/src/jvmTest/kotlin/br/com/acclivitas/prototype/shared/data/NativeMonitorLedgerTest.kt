package br.com.acclivitas.prototype.shared.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import br.com.acclivitas.prototype.shared.data.db.PROTOTYPE_DATABASE_NAME
import br.com.acclivitas.prototype.shared.data.db.PROTOTYPE_NATIVE_DATABASE_NAME
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.acclivitas.prototype.shared.data.db.databaseNameForBackend
import br.com.acclivitas.prototype.shared.monitor.ExternalLaunchResult
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import br.com.pausa.core.monitor.AppleThresholdEvent
import br.com.pausa.core.monitor.AppleThresholdStatus
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ObservedConsumptionStatus
import br.com.pausa.core.monitor.ObservedUsageInterval
import br.com.pausa.core.monitor.ReturnLaunchStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NativeMonitorLedgerTest {

    private class MutableClock(
        var nowMs: Long = 1_795_824_000_000L,
        var currentLocalNow: LocalDateTime = LocalDateTime.parse("2026-11-28T10:00:00"),
    ) : StudyClock {
        override fun nowMillis(): Long = nowMs
        override fun today(): LocalDate = currentLocalNow.date
        override fun localNow(): LocalDateTime = currentLocalNow
    }

    private class SequentialIds(private val prefix: String) : IdGenerator {
        private var count = 0
        @Synchronized
        override fun nextId(): String {
            count += 1
            return "$prefix-$count"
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

    private fun testCatalog(): StudyCatalog {
        val items = (1..5).map { idx ->
            StudyItem(
                id = "nat-$idx",
                kind = ExerciseKind.CHOICE,
                prompt = "Prompt $idx",
                reference = "A",
                options = listOf("A", "B", "C", "D"),
                correctIndex = 0,
                explanation = "A is correct",
                language = "en",
            )
        }
        val entry = StudyCatalogEntry(
            source = StudySource.Lesson("nat-en:0"),
            courseId = "nat-course",
            courseVersion = "v1",
            language = "en",
            title = "Native Test Lesson",
            evaluationMode = EvaluationMode.VERIFIED,
            items = items,
        )
        return object : StudyCatalog {
            override fun findEntry(source: StudySource): StudyCatalogEntry? =
                if (source == entry.source) entry else null
        }
    }

    private suspend fun withTempDir(block: suspend (Path) -> Unit) {
        val tempDir = Files.createTempDirectory("acclivitas-e3-ledger-")
        try {
            block(tempDir)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    private fun buildDbFromSchema(dbPath: String, version: Int, seedSql: List<String>) {
        val resource = "br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase/$version.json"
        val schemaJson = checkNotNull(
            this::class.java.classLoader.getResourceAsStream(resource),
        ) { "Missing Room schema v$version resource: $resource" }
            .bufferedReader()
            .use { it.readText() }
        val schema = Json { ignoreUnknownKeys = true }.decodeFromString<RoomSchemaFile>(schemaJson)
        val ddl = buildList {
            schema.database.entities.forEach { entity ->
                add(entity.createSql.replace("\${TABLE_NAME}", entity.tableName))
                entity.indices.forEach { index ->
                    add(index.createSql.replace("\${TABLE_NAME}", entity.tableName))
                }
            }
            addAll(schema.database.setupQueries)
        }
        val conn = BundledSQLiteDriver().open(dbPath)
        try {
            (ddl + seedSql + listOf("PRAGMA user_version = $version")).forEach { sql ->
                val stmt = conn.prepare(sql)
                try {
                    stmt.step()
                } finally {
                    stmt.close()
                }
            }
        } finally {
            conn.close()
        }
    }

    @Test
    fun `databaseNameForBackend isolates simulated and native compositions`() {
        assertEquals(PROTOTYPE_DATABASE_NAME, databaseNameForBackend(MonitorBackendKind.SIMULATED))
        assertEquals(PROTOTYPE_NATIVE_DATABASE_NAME, databaseNameForBackend(MonitorBackendKind.ANDROID_ACCESSIBILITY))
        assertEquals(PROTOTYPE_NATIVE_DATABASE_NAME, databaseNameForBackend(MonitorBackendKind.APPLE_SCREEN_TIME))
        assertNotEquals(
            databaseNameForBackend(MonitorBackendKind.SIMULATED),
            databaseNameForBackend(MonitorBackendKind.ANDROID_ACCESSIBILITY),
        )
    }

    @Test
    fun `migration chain v1 to v3 and v2 to v3 preserves data and enables native ledger`() = runTest {
        withTempDir { dir ->
            val v1Path = dir.resolve("v1-to-v3.db").toAbsolutePath().toString()
            buildDbFromSchema(
                dbPath = v1Path,
                version = 1,
                seedSql = listOf(
                    "INSERT INTO `settings` VALUES (1, 'NORMAL', 0, '[]', 0, 540, 600, 30)",
                    "INSERT INTO `budgets` VALUES ('DEMO', '2026-11-28', 'gen-d', 60000, 60000, 0, 0)",
                    "INSERT INTO `budgets` VALUES ('NORMAL', '2026-11-28', 'gen-n', 1800000, 500000, 1300000, 1)",
                ),
            )
            val clock = MutableClock()
            val dbFromV1 = createAcclivitasDatabaseBuilder(v1Path).build()
            try {
                val repo = RoomStudyRepository(
                    database = dbFromV1,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("v1"),
                    backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                )
                val snap = repo.initialize()
                assertEquals(500_000L, snap.budget.remainingMs)
                assertEquals(1, snap.budget.rewardCount)
                assertEquals(MonitorBackendKind.ANDROID_ACCESSIBILITY, snap.backend)
                assertFalse(snap.isSimulatedMonitor)
                assertNotNull(snap.settings.nativePolicy)
            } finally {
                dbFromV1.close()
            }

            val v2Path = dir.resolve("v2-to-v3.db").toAbsolutePath().toString()
            buildDbFromSchema(
                dbPath = v2Path,
                version = 2,
                seedSql = listOf(
                    "INSERT INTO `settings` VALUES (1, 'NORMAL', 1, '[\"com.example.sim\"]', 0, 540, 600, 30)",
                    "INSERT INTO `budgets` VALUES ('DEMO', '2026-11-28', 'gen-d2', 60000, 60000, 0, 0)",
                    "INSERT INTO `budgets` VALUES ('NORMAL', '2026-11-28', 'gen-n2', 1800000, 400000, 1400000, 2)",
                ),
            )
            val dbFromV2 = createAcclivitasDatabaseBuilder(v2Path).build()
            try {
                val repo = RoomStudyRepository(
                    database = dbFromV2,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("v2"),
                    backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                )
                val snap = repo.initialize()
                assertEquals(400_000L, snap.budget.remainingMs)
                // Simulated selection must NOT leak into native policy
                assertFalse(snap.settings.nativePolicy!!.active)
                assertTrue(snap.settings.nativePolicy!!.selectedApps.isEmpty())
            } finally {
                dbFromV2.close()
            }
        }
    }

    @Test
    fun `observer epoch consumption and concurrent instances persist budget and cursor atomically`() = runTest {
        withTempDir { dir ->
            val dbPath = dir.resolve("native-conc.db").toAbsolutePath().toString()
            val clock = MutableClock()
            val db1 = createAcclivitasDatabaseBuilder(dbPath).build()
            val db2 = createAcclivitasDatabaseBuilder(dbPath).build()
            try {
                val repo1 = RoomStudyRepository(
                    database = db1,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("n1"),
                    backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                )
                val repo2 = RoomStudyRepository(
                    database = db2,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("n2"),
                    backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                )
                repo1.initialize()
                repo2.initialize()
                val updated = repo1.setNativePolicy(
                    active = true,
                    selectedApps = setOf("com.social.real"),
                )
                val rev = updated.settings.nativePolicy!!.policyRevision

                val ctx = repo1.allocateObserverEpoch(connectedAtMonotonicMs = 1_000L)
                assertEquals(1L, ctx.context.observerEpoch)
                assertEquals(rev, ctx.context.policyRevision)

                val gen = updated.budget.generation
                val interval1 = ObservedUsageInterval(
                    observerEpoch = 1L,
                    sequence = 1L,
                    profile = Profile.DEMO,
                    budgetGeneration = gen,
                    policyRevision = rev,
                    packageName = "com.social.real",
                    startMonotonicMs = 1_000L,
                    endMonotonicMs = 3_000L,
                )
                val concurrentResults = withContext(Dispatchers.IO) {
                    (0 until 6).map { idx ->
                        val target = if (idx % 2 == 0) repo1 else repo2
                        async { target.consumeObservedInterval(interval1, screenUnlocked = true) }
                    }.awaitAll()
                }
                assertEquals(1, concurrentResults.count { it.applied })
                assertEquals(5, concurrentResults.count { it.status == ObservedConsumptionStatus.REJECTED_DUPLICATE_SEQUENCE })

                val snapAfter = repo2.refresh()
                assertEquals(58_000L, snapAfter.budget.remainingMs)
                assertEquals(1L, snapAfter.observerCursor!!.lastSequence)
                assertEquals(3_000L, snapAfter.observerCursor!!.lastEndMonotonicMs)

                // Reconnect allocates strictly higher epoch and rejects old epoch intervals
                val ctx2 = repo1.allocateObserverEpoch(connectedAtMonotonicMs = 10_000L)
                assertEquals(2L, ctx2.context.observerEpoch)
                val staleEpochResult = repo1.consumeObservedInterval(
                    interval1.copy(sequence = 2L, startMonotonicMs = 3_000L, endMonotonicMs = 5_000L),
                    screenUnlocked = true,
                )
                assertEquals(ObservedConsumptionStatus.REJECTED_EPOCH_MISMATCH, staleEpochResult.status)
                assertEquals(58_000L, repo1.refresh().budget.remainingMs)
            } finally {
                db1.close()
                db2.close()
            }
        }
    }

    @Test
    fun `single use return permit consumes before launch and records failure without regrant`() = runTest {
        withTempDir { dir ->
            val dbPath = dir.resolve("permit.db").toAbsolutePath().toString()
            val clock = MutableClock()
            val db = createAcclivitasDatabaseBuilder(dbPath).build()
            try {
                val repo = RoomStudyRepository(
                    database = db,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("p"),
                    backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                )
                repo.initialize()
                repo.setNativePolicy(active = true, selectedApps = setOf("com.social.real"))
                val session = repo.startStudy(
                    StartStudy(
                        source = StudySource.Lesson("nat-en:0"),
                        countForBalance = true,
                        originAppId = "com.social.real",
                    ),
                )
                session.items.forEach { item ->
                    repo.submitAnswer(session.id, item.id, StudyAnswer.Choice(0))
                }
                assertEquals(90_000L, repo.state.value!!.budget.remainingMs)
                assertEquals(1, repo.state.value!!.budget.rewardCount)

                val issued = repo.issueReturnPermit(session.id)
                assertTrue(issued.outcome.authorized)
                val permit = assertNotNull(issued.permit)
                assertFalse(permit.isConsumed)

                val consumed = repo.consumeReturnPermit(permit.permitId)
                assertTrue(consumed.outcome.authorized)
                assertTrue(consumed.permit!!.isConsumed)

                // Second consume attempt is rejected even before launch completes
                val secondConsume = repo.consumeReturnPermit(permit.permitId)
                assertFalse(secondConsume.outcome.authorized)
                assertEquals(ReturnStatus.ALREADY_HANDLED, secondConsume.outcome.status)

                // Launch fails externally -> recorded without re-granting bonus or creating new permit
                val recorded = repo.recordReturnLaunchResult(
                    permit.permitId,
                    ExternalLaunchResult(ReturnLaunchStatus.BLOCKED_BY_OS, "BAL bloqueou abertura"),
                )
                assertFalse(recorded.authorized)
                assertEquals(ReturnStatus.DENIED_LAUNCH_FAILED, recorded.status)
                assertEquals(1, repo.state.value!!.budget.rewardCount)
                assertEquals(90_000L, repo.state.value!!.budget.remainingMs)

                val reissue = repo.issueReturnPermit(session.id)
                assertNull(reissue.permit)
                assertEquals(ReturnStatus.ALREADY_HANDLED, reissue.outcome.status)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `return permit revalidates focus at consumption without spending the earned bonus`() = runTest {
        withTempDir { dir ->
            val db = createAcclivitasDatabaseBuilder(dir.resolve("permit-focus.db").toAbsolutePath().toString()).build()
            val clock = MutableClock(currentLocalNow = LocalDateTime.parse("2026-11-28T10:00:00"))
            try {
                val repo = RoomStudyRepository(
                    database = db,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("focus"),
                    backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                )
                repo.initialize()
                repo.setNativePolicy(
                    active = true,
                    selectedApps = setOf("com.social.real"),
                    focusWindow = FocusWindow.create(enabled = true, startMinute = 11 * 60, endMinute = 12 * 60),
                )
                val session = repo.startStudy(
                    StartStudy(StudySource.Lesson("nat-en:0"), countForBalance = true, originAppId = "com.social.real"),
                )
                session.items.forEach { repo.submitAnswer(session.id, it.id, StudyAnswer.Choice(0)) }
                val permit = assertNotNull(repo.issueReturnPermit(session.id).permit)
                val earned = repo.state.value!!.budget

                clock.currentLocalNow = LocalDateTime.parse("2026-11-28T11:15:00")
                clock.nowMs += 1_000L
                val denied = repo.consumeReturnPermit(permit.permitId)

                assertEquals(ReturnStatus.DENIED_FOCUS, denied.outcome.status)
                assertNull(denied.permit)
                assertEquals(earned.remainingMs, repo.state.value!!.budget.remainingMs)
                assertEquals(earned.rewardCount, repo.state.value!!.budget.rewardCount)
                assertTrue(repo.state.value!!.sessions.first { it.id == session.id }.returnHandled)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `return permit from previous normal calendar day cannot be consumed after rollover`() = runTest {
        withTempDir { dir ->
            val db = createAcclivitasDatabaseBuilder(dir.resolve("permit-calendar.db").toAbsolutePath().toString()).build()
            val clock = MutableClock(currentLocalNow = LocalDateTime.parse("2026-11-28T23:59:30"))
            try {
                val repo = RoomStudyRepository(
                    database = db,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("calendar"),
                    backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                )
                repo.initialize()
                repo.changeProfile(Profile.NORMAL)
                repo.setNativePolicy(active = true, selectedApps = setOf("com.social.real"))
                val session = repo.startStudy(
                    StartStudy(StudySource.Lesson("nat-en:0"), countForBalance = true, originAppId = "com.social.real"),
                )
                session.items.forEach { repo.submitAnswer(session.id, it.id, StudyAnswer.Choice(0)) }
                val permit = assertNotNull(repo.issueReturnPermit(session.id).permit)
                val oldGeneration = permit.budgetGeneration

                clock.currentLocalNow = LocalDateTime.parse("2026-11-29T00:00:05")
                clock.nowMs += 35_000L
                val denied = repo.consumeReturnPermit(permit.permitId)

                assertEquals(ReturnStatus.DENIED_EXPIRED_SESSION, denied.outcome.status)
                assertEquals("2026-11-29", repo.state.value!!.budget.period)
                assertNotEquals(oldGeneration, repo.state.value!!.budget.generation)
                assertEquals(30 * 60_000L, repo.state.value!!.budget.remainingMs)
                assertEquals(0, repo.state.value!!.budget.rewardCount)
                assertTrue(repo.state.value!!.sessions.first { it.id == session.id }.returnHandled)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `apple threshold reconciliation deducts incremental cumulative delta idempotently`() = runTest {
        withTempDir { dir ->
            val dbPath = dir.resolve("apple-ledger.db").toAbsolutePath().toString()
            val clock = MutableClock()
            val db = createAcclivitasDatabaseBuilder(dbPath).build()
            try {
                val repo = RoomStudyRepository(
                    database = db,
                    catalog = testCatalog(),
                    clock = clock,
                    ids = SequentialIds("ap"),
                    backendKind = MonitorBackendKind.APPLE_SCREEN_TIME,
                )
                repo.initialize()
                repo.changeProfile(Profile.NORMAL)
                val snap = repo.setNativePolicy(active = true, opaqueSelectionCount = 2)
                val rev = snap.settings.nativePolicy!!.policyRevision
                val gen = snap.budget.generation

                val results = repo.reconcileAppleThresholds(
                    listOf(
                        AppleThresholdEvent("mon-a", "e1", "2026-11-28", Profile.NORMAL, gen, rev, 60_000L),
                        AppleThresholdEvent("mon-a", "e1", "2026-11-28", Profile.NORMAL, gen, rev, 120_000L),
                        AppleThresholdEvent("mon-a", "e2", "2026-11-28", Profile.NORMAL, gen, rev, 180_000L),
                        AppleThresholdEvent("mon-a", "e-old", "2026-11-27", Profile.NORMAL, gen, rev, 240_000L),
                    ),
                )
                assertEquals(AppleThresholdStatus.APPLIED, results[0].status)
                assertEquals(AppleThresholdStatus.REJECTED_DUPLICATE_EVENT, results[1].status)
                assertEquals(AppleThresholdStatus.APPLIED, results[2].status)
                assertEquals(AppleThresholdStatus.REJECTED_PERIOD_MISMATCH, results[3].status)
                assertEquals(1_620_000L, repo.refresh().budget.remainingMs)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `simulated and native repositories using separate dbs remain isolated`() = runTest {
        withTempDir { dir ->
            val simPath = dir.resolve(databaseNameForBackend(MonitorBackendKind.SIMULATED)).toAbsolutePath().toString()
            val natPath = dir.resolve(databaseNameForBackend(MonitorBackendKind.ANDROID_ACCESSIBILITY)).toAbsolutePath().toString()
            val clock = MutableClock()
            val simDb = createAcclivitasDatabaseBuilder(simPath).build()
            val natDb = createAcclivitasDatabaseBuilder(natPath).build()
            try {
                val simRepo = RoomStudyRepository(simDb, testCatalog(), clock, SequentialIds("s"), MonitorBackendKind.SIMULATED)
                val natRepo = RoomStudyRepository(natDb, testCatalog(), clock, SequentialIds("n"), MonitorBackendKind.ANDROID_ACCESSIBILITY)
                simRepo.initialize()
                natRepo.initialize()

                simRepo.setSimulatedPolicy(active = true, selectedApps = setOf("com.example.social"))
                simRepo.consumeSimulatedTime(15_000L, "com.example.social", screenUnlocked = true)

                val natSnap = natRepo.refresh()
                assertEquals(60_000L, natSnap.budget.remainingMs)
                assertFalse(natSnap.settings.nativePolicy!!.active)
                assertTrue(natSnap.settings.nativePolicy!!.selectedApps.isEmpty())
            } finally {
                simDb.close()
                natDb.close()
            }
        }
    }
}
