package br.com.acclivitas.prototype

import android.app.Activity
import android.animation.ValueAnimator
import android.os.Bundle
import android.app.Application
import androidx.room.RoomDatabase
import br.com.acclivitas.prototype.monitor.AcclivitasAccessibilityService
import br.com.acclivitas.prototype.shared.media.*
import br.com.acclivitas.prototype.shared.decks.LocalStudyCatalog
import br.com.acclivitas.prototype.shared.decks.RoomDeckRepository
import br.com.acclivitas.prototype.shared.decks.UnavailableDeckImportService
import br.com.acclivitas.prototype.decks.AndroidDeckImportService
import br.com.acclivitas.prototype.media.AndroidLocalMediaGateway
import br.com.acclivitas.prototype.shared.PrototypeGraph
import br.com.acclivitas.prototype.shared.data.PackagedCurriculumCatalog
import br.com.acclivitas.prototype.shared.data.RoomStudyRepository
import br.com.acclivitas.prototype.shared.data.StudyRepository
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.acclivitas.prototype.shared.data.db.databaseNameForBackend
import br.com.acclivitas.prototype.shared.monitor.AndroidScreenTimeGateway
import br.com.acclivitas.prototype.shared.monitor.ScreenTimeGateway
import br.com.acclivitas.prototype.shared.monitor.SimulatedScreenTimeGateway
import br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime
import br.com.acclivitas.prototype.shared.presentation.AndroidAppearancePreferencesStore
import br.com.acclivitas.prototype.shared.presentation.AppearancePreferencesStore
import br.com.pausa.core.monitor.MonitorBackendKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

open class NativeAndroidApplication : Application() {
    lateinit var graph: PrototypeGraph
        private set

    fun isGraphReady(): Boolean = ::graph.isInitialized

    protected open fun selectedBackend(): MonitorBackendKind =
        if (BuildConfig.DEFAULT_NATIVE_MONITOR) {
            MonitorBackendKind.ANDROID_ACCESSIBILITY
        } else {
            MonitorBackendKind.SIMULATED
        }

    protected open fun createDatabaseBuilder(): RoomDatabase.Builder<AcclivitasDatabase> =
        createAcclivitasDatabaseBuilder(
            context = this,
            dbName = databaseNameForBackend(selectedBackend()),
        )

    protected open fun createRepository(database: AcclivitasDatabase): StudyRepository =
        RoomStudyRepository(
            database = database,
            catalog = LocalStudyCatalog(PackagedCurriculumCatalog(), RoomDeckRepository(database)),
            backendKind = selectedBackend(),
            beforeNormalRenewal = { generation ->
                br.com.acclivitas.prototype.shared.data.recordLegacyNormalPracticeGeneration(this, generation)
            },
        )

    protected open fun createAppearanceStore(): AppearancePreferencesStore =
        AndroidAppearancePreferencesStore(this)

    protected open fun createSpeechGateway(): SpeechGateway = AndroidSpeechGateway(this)
    protected open fun createTtsGateway(): TtsGateway = AndroidTtsGateway(this)

    protected open fun createGateway(): ScreenTimeGateway =
        if (selectedBackend() == MonitorBackendKind.ANDROID_ACCESSIBILITY) {
            AndroidScreenTimeGateway(
                context = this,
                serviceClassName = AcclivitasAccessibilityService::class.java.name,
            )
        } else {
            SimulatedScreenTimeGateway()
        }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private var started = 0
            override fun onActivityStarted(activity: Activity) {
                started++
                LivaMotionRuntime.setForeground(true)
            }
            override fun onActivityStopped(activity: Activity) {
                started = (started - 1).coerceAtLeast(0)
                if (started == 0) {
                    LivaMotionRuntime.setForeground(false)
                    if (isGraphReady()) { graph.speechGateway.cancel(); graph.ttsGateway.stop(); graph.localMedia.stop() }
                }
            }
            override fun onActivityResumed(activity: Activity) {
                LivaMotionRuntime.setReducedMotion(!ValueAnimator.areAnimatorsEnabled() ||
                    android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f)
            }
            override fun onActivityCreated(activity: Activity, state: Bundle?) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
        val database = createDatabaseBuilder().build()
        val repository = createRepository(database)
        val appearanceStore = createAppearanceStore()
        val gateway = createGateway()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        graph = PrototypeGraph(
            database = database,
            repository = repository,
            coroutineScope = scope,
            appearanceStore = appearanceStore,
            gateway = gateway,
            speechGateway = createSpeechGateway(),
            ttsGateway = createTtsGateway(),
            deckImports = repository.decks?.let { AndroidDeckImportService(this, repository, it) } ?: UnavailableDeckImportService,
            localMedia = AndroidLocalMediaGateway(this),
        )
        graph.ensureInitialized()
    }

    override fun onTerminate() {
        if (::graph.isInitialized) {
            graph.close()
        }
        super.onTerminate()
    }
}
