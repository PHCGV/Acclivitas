package br.com.acclivitas.prototype.shared

import br.com.acclivitas.prototype.shared.data.RoomStudyRepository
import br.com.acclivitas.prototype.shared.data.StartStudy
import br.com.acclivitas.prototype.shared.data.StudyCatalog
import br.com.acclivitas.prototype.shared.data.StudyCatalogEntry
import br.com.acclivitas.prototype.shared.data.StudyRepository
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.data.ReturnStatus
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.acclivitas.prototype.shared.monitor.ExternalLaunchResult
import br.com.acclivitas.prototype.shared.monitor.MonitorAuthorization
import br.com.acclivitas.prototype.shared.monitor.NativeAuthorizationStatus
import br.com.acclivitas.prototype.shared.monitor.NativeMonitorBackend
import br.com.acclivitas.prototype.shared.monitor.ScreenTimeGateway
import br.com.acclivitas.prototype.shared.monitor.ScreenTimePolicySnapshot
import br.com.acclivitas.prototype.shared.monitor.SelectableApp
import br.com.acclivitas.prototype.shared.monitor.SettingsLaunchResult
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ReturnLaunchStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PrototypeGraphTest {

    private class DelegatingRefreshStudyRepository(
        private val delegate: RoomStudyRepository,
    ) : StudyRepository by delegate {
        var refreshFailure: Throwable? = null

        override suspend fun refresh(): StudySnapshot =
            refreshFailure?.let { throw it } ?: delegate.refresh()
    }

    private suspend fun awaitGraphIdle(scope: CoroutineScope) {
        val parentJob = checkNotNull(scope.coroutineContext[Job])
        withTimeout(5_000L) {
            while (parentJob.children.any { it.isActive }) {
                delay(10L)
            }
        }
    }

    @Test
    fun `refreshInBackground surfaces error in refreshError without touching startupError and clears on success`() = runBlocking {
        val tempDir = Files.createTempDirectory("acclivitas-graph-r4-")
        val dbPath = tempDir.resolve("graph-r4.db").toAbsolutePath().toString()
        val db = createAcclivitasDatabaseBuilder(dbPath).build()
        val realRepo = RoomStudyRepository(db)
        val delegatingRepo = DelegatingRefreshStudyRepository(realRepo)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val graph = PrototypeGraph(db, delegatingRepo, scope)
        try {
            graph.ensureInitialized()
            awaitGraphIdle(scope)
            assertNotNull(delegatingRepo.state.value)
            assertNull(graph.startupError.value)
            assertNull(graph.refreshError.value)

            delegatingRepo.refreshFailure = IllegalStateException("Falha simulada no refresh")
            graph.refreshInBackground()
            awaitGraphIdle(scope)

            assertNull(graph.startupError.value)
            assertEquals("Falha simulada no refresh", graph.refreshError.value)

            delegatingRepo.refreshFailure = null
            graph.refreshInBackground()
            awaitGraphIdle(scope)

            assertNull(graph.startupError.value)
            assertNull(graph.refreshError.value)
        } finally {
            graph.close()
            tempDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `clearRefreshError clears refreshError explicitly`() = runBlocking {
        val tempDir = Files.createTempDirectory("acclivitas-graph-r4-clear-")
        val dbPath = tempDir.resolve("graph-r4-clear.db").toAbsolutePath().toString()
        val db = createAcclivitasDatabaseBuilder(dbPath).build()
        val realRepo = RoomStudyRepository(db)
        val delegatingRepo = DelegatingRefreshStudyRepository(realRepo)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val graph = PrototypeGraph(db, delegatingRepo, scope)
        try {
            graph.ensureInitialized()
            awaitGraphIdle(scope)

            delegatingRepo.refreshFailure = IllegalStateException("Erro temporário")
            graph.refreshInBackground()
            awaitGraphIdle(scope)
            assertEquals("Erro temporário", graph.refreshError.value)

            graph.clearRefreshError()
            assertNull(graph.refreshError.value)
        } finally {
            graph.close()
            tempDir.toFile().deleteRecursively()
        }
    }

    private class FakeNativeAndroidGateway(
        var status: NativeAuthorizationStatus = NativeAuthorizationStatus.CONNECTED,
        var launchResult: ExternalLaunchResult = ExternalLaunchResult(ReturnLaunchStatus.LAUNCHED),
    ) : ScreenTimeGateway {
        override val backend: MonitorBackendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY
        private val mutableAuth = MutableStateFlow<MonitorAuthorization>(
            MonitorAuthorization.Native(NativeMonitorBackend.ANDROID_ACCESSIBILITY, status),
        )
        override val authorization: StateFlow<MonitorAuthorization> = mutableAuth.asStateFlow()
        var launchCalls = 0
            private set

        override suspend fun refreshAuthorization(): MonitorAuthorization {
            val updated = MonitorAuthorization.Native(NativeMonitorBackend.ANDROID_ACCESSIBILITY, status)
            mutableAuth.value = updated
            return updated
        }

        override fun openAuthorizationSettings(): SettingsLaunchResult = SettingsLaunchResult.OPENED

        override suspend fun listSelectableApps(): List<SelectableApp> = listOf(
            SelectableApp("com.social.real", "Social Real"),
        )

        override suspend fun syncPolicy(policy: ScreenTimePolicySnapshot) = Unit

        override suspend fun launchAuthorizedApp(targetAppId: String): ExternalLaunchResult {
            launchCalls += 1
            return launchResult
        }
    }

    private fun sampleNativeCatalog(): StudyCatalog {
        val items = (1..5).map { idx ->
            StudyItem(
                id = "g-$idx",
                kind = ExerciseKind.CHOICE,
                prompt = "Q$idx",
                reference = "A",
                options = listOf("A", "B"),
                correctIndex = 0,
                explanation = "A",
                language = "en",
            )
        }
        val entry = StudyCatalogEntry(
            source = StudySource.Lesson("g:0"),
            courseId = "gc",
            courseVersion = "v1",
            language = "en",
            title = "G",
            evaluationMode = EvaluationMode.VERIFIED,
            items = items,
        )
        return object : StudyCatalog {
            override fun findEntry(source: StudySource): StudyCatalogEntry? =
                if (source == entry.source) entry else null
        }
    }

    @Test
    fun `executeReturnClaim handles native launch failure and revocation without launching twice or regranting`() = runBlocking {
        val tempDir = Files.createTempDirectory("acclivitas-graph-permit-")
        val dbPath = tempDir.resolve("graph-permit.db").toAbsolutePath().toString()
        val db = createAcclivitasDatabaseBuilder(dbPath).build()
        val repo = RoomStudyRepository(
            database = db,
            catalog = sampleNativeCatalog(),
            backendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY,
        )
        val gateway = FakeNativeAndroidGateway(
            status = NativeAuthorizationStatus.CONNECTED,
            launchResult = ExternalLaunchResult(ReturnLaunchStatus.BLOCKED_BY_OS, "BAL bloqueou"),
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val graph = PrototypeGraph(db, repo, scope, gateway = gateway)
        try {
            graph.ensureInitialized()
            awaitGraphIdle(scope)
            repo.setNativePolicy(active = true, selectedApps = setOf("com.social.real"))
            val session = repo.startStudy(
                StartStudy(StudySource.Lesson("g:0"), countForBalance = true, originAppId = "com.social.real"),
            )
            session.items.forEach { repo.submitAnswer(session.id, it.id, StudyAnswer.Choice(0)) }

            val firstOutcome = graph.executeReturnClaim(session.id)
            assertFalse(firstOutcome.authorized)
            assertEquals(ReturnStatus.DENIED_LAUNCH_FAILED, firstOutcome.status)
            assertEquals(1, gateway.launchCalls)
            assertEquals(90_000L, repo.state.value!!.budget.remainingMs)
            assertEquals(1, repo.state.value!!.budget.rewardCount)

            val retryOutcome = graph.executeReturnClaim(session.id)
            assertFalse(retryOutcome.authorized)
            assertEquals(ReturnStatus.ALREADY_HANDLED, retryOutcome.status)
            assertEquals(1, gateway.launchCalls)
        } finally {
            graph.close()
            tempDir.toFile().deleteRecursively()
        }
    }
}
