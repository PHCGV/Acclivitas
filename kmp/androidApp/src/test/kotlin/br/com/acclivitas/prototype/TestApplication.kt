package br.com.acclivitas.prototype

import android.content.ContentProvider
import android.content.pm.ProviderInfo
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import br.com.acclivitas.prototype.shared.data.RoomStudyRepository
import br.com.acclivitas.prototype.shared.data.StudyClock
import br.com.acclivitas.prototype.shared.data.StudyRepository
import br.com.acclivitas.prototype.shared.data.db.ACCLIVITAS_MIGRATIONS
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.presentation.AndroidAppearancePreferencesStore
import br.com.acclivitas.prototype.shared.presentation.AppearancePreferencesStore
import br.com.pausa.core.StudyAnswer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import java.io.File
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class MutableTestStudyClock(
    var nowMs: Long = 1_795_773_600_000L, // 2026-11-27T10:00:00Z
    var currentLocalNow: LocalDateTime = LocalDateTime.parse("2026-11-27T10:00:00"),
) : StudyClock {
    override fun nowMillis(): Long = nowMs
    override fun today(): LocalDate = currentLocalNow.date
    override fun localNow(): LocalDateTime = currentLocalNow

    fun advanceDays(days: Int) {
        nowMs += days.toLong() * 86_400_000L
        currentLocalNow = LocalDateTime(
            date = currentLocalNow.date.plus(days, DateTimeUnit.DAY),
            time = currentLocalNow.time,
        )
    }
}

class FaultInjectingStudyRepository(
    private val delegate: StudyRepository,
) : StudyRepository by delegate {
    @Volatile
    var saveDraftFailure: String? = null

    val saveDraftEvents = CopyOnWriteArrayList<String>()

    private val sequence = AtomicInteger(0)
    private val gateLock = Any()
    private var pendingSuccessGate: CompletableDeferred<Unit>? = null
    private var delegateCompletedSignal: CompletableDeferred<Unit>? = null

    /**
     * Arms a single-use gate that suspends AFTER the next successful delegate.saveDraft()
     * completes (outside any DB transaction), returning (delegateDoneSignal, releaseGate).
     */
    fun armNextSuccessGate(): Pair<CompletableDeferred<Unit>, CompletableDeferred<Unit>> {
        val delegateDone = CompletableDeferred<Unit>()
        val releaseGate = CompletableDeferred<Unit>()
        synchronized(gateLock) {
            delegateCompletedSignal?.cancel()
            pendingSuccessGate?.complete(Unit)
            delegateCompletedSignal = delegateDone
            pendingSuccessGate = releaseGate
        }
        return delegateDone to releaseGate
    }

    fun clearHooks() {
        saveDraftFailure = null
        synchronized(gateLock) {
            pendingSuccessGate?.complete(Unit)
            pendingSuccessGate = null
            delegateCompletedSignal?.cancel()
            delegateCompletedSignal = null
        }
        saveDraftEvents.clear()
    }

    override suspend fun saveDraft(
        sessionId: String,
        itemId: String,
        answer: StudyAnswer?,
    ) = run {
        val seq = sequence.incrementAndGet()
        saveDraftEvents.add("attempt#$seq item=$itemId")
        val forcedFailure = saveDraftFailure
        if (forcedFailure != null) {
            saveDraftEvents.add("failed#$seq item=$itemId msg=$forcedFailure")
            throw IllegalStateException(forcedFailure)
        }
        val persisted = delegate.saveDraft(sessionId, itemId, answer)
        saveDraftEvents.add("delegate_ok#$seq item=$itemId")

        val armed: Pair<CompletableDeferred<Unit>, CompletableDeferred<Unit>?>? = synchronized(gateLock) {
            val gate = pendingSuccessGate
            val doneSignal = delegateCompletedSignal
            pendingSuccessGate = null
            delegateCompletedSignal = null
            if (gate != null) gate to doneSignal else null
        }
        if (armed != null) {
            val (gate, doneSignal) = armed
            doneSignal?.complete(Unit)
            saveDraftEvents.add("gated#$seq item=$itemId")
            try {
                gate.await()
                saveDraftEvents.add("released#$seq item=$itemId")
            } catch (cancellation: CancellationException) {
                saveDraftEvents.add("cancelled#$seq item=$itemId")
                throw cancellation
            }
        }
        persisted
    }
}

/**
 * Robolectric-only application overriding the SQLite driver to AndroidSQLiteDriver
 * when BundledSQLiteDriver's native Linux/GLIBC artifact is not used on the test host,
 * keeping BundledSQLiteDriver intact in product code and JVM persistence tests.
 */
open class TestApplication : NativeAndroidApplication() {
    lateinit var testDbFile: File
        private set

    val testClock = MutableTestStudyClock()

    lateinit var faultRepo: FaultInjectingStudyRepository
        private set

    val appearancePrefsName: String = "acclivitas_proto_test_prefs_${UUID.randomUUID()}"

    override fun createDatabaseBuilder(): RoomDatabase.Builder<AcclivitasDatabase> {
        val dir = File(filesDir, "robolectric-dbs").apply { mkdirs() }
        testDbFile = File(dir, "proto-test-${UUID.randomUUID()}.db")
        return Room.databaseBuilder<AcclivitasDatabase>(
            context = applicationContext,
            name = testDbFile.absolutePath,
        )
            .setDriver(AndroidSQLiteDriver())
            .addMigrations(*ACCLIVITAS_MIGRATIONS)
            .setQueryCoroutineContext(Dispatchers.IO)
    }

    protected open fun createCatalog(): br.com.acclivitas.prototype.shared.data.StudyCatalog =
        br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog

    override fun createRepository(database: AcclivitasDatabase): StudyRepository {
        val realRepo = RoomStudyRepository(
            database = database,
            catalog = createCatalog(),
            backendKind = selectedBackend(),
            clock = testClock,
        )
        faultRepo = FaultInjectingStudyRepository(realRepo)
        return faultRepo
    }

    override fun createAppearanceStore(): AppearancePreferencesStore =
        AndroidAppearancePreferencesStore(this, appearancePrefsName)

    override fun onCreate() {
        android.provider.Settings.Global.putFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        ensureComposeResourcesContextInitialized()
        super.onCreate()
    }

    private fun ensureComposeResourcesContextInitialized() {
        val appPackageName = packageName
        val provider = Class.forName(ANDROID_CONTEXT_PROVIDER_CLASS)
            .asSubclass(ContentProvider::class.java)
            .getConstructor()
            .newInstance()
        val info = ProviderInfo().apply {
            authority = "$appPackageName.resources.AndroidContextProvider"
            packageName = appPackageName
            name = ANDROID_CONTEXT_PROVIDER_CLASS
            enabled = true
            exported = false
        }
        provider.attachInfo(this, info)
    }

    override fun onTerminate() {
        if (::faultRepo.isInitialized) {
            faultRepo.clearHooks()
        }
        super.onTerminate()
        getSharedPreferences(appearancePrefsName, MODE_PRIVATE).edit().clear().apply()
        if (::testDbFile.isInitialized) {
            testDbFile.delete()
        }
    }

    private companion object {
        const val ANDROID_CONTEXT_PROVIDER_CLASS = "org.jetbrains.compose.resources.AndroidContextProvider"
    }
}

class NativeTestApplication : TestApplication() {
    override fun selectedBackend(): br.com.pausa.core.monitor.MonitorBackendKind =
        br.com.pausa.core.monitor.MonitorBackendKind.ANDROID_ACCESSIBILITY
}
