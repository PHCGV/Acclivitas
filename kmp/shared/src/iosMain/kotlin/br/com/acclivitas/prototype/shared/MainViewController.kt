package br.com.acclivitas.prototype.shared

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import br.com.acclivitas.prototype.shared.data.PackagedCurriculumCatalog
import br.com.acclivitas.prototype.shared.data.RoomStudyRepository
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.acclivitas.prototype.shared.presentation.IosAppearancePreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import platform.UIKit.UIViewController

private object IosPrototypeRuntime {
    val graph: PrototypeGraph by lazy {
        val database = createAcclivitasDatabaseBuilder().build()
        val repository = RoomStudyRepository(database, br.com.acclivitas.prototype.shared.decks.LocalStudyCatalog(
            PackagedCurriculumCatalog(), br.com.acclivitas.prototype.shared.decks.RoomDeckRepository(database)))
        val appearanceStore = IosAppearancePreferencesStore()
        PrototypeGraph(
            database = database,
            repository = repository,
            coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            appearanceStore = appearanceStore,
        )
    }
}

fun updateIosMotion(reducedMotion: Boolean) {
    br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setReducedMotion(reducedMotion)
}

fun onIosBackgroundInactive() {
    br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setForeground(false)
}

fun onIosForegroundActive() {
    br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime.setForeground(true)
    val graph = IosPrototypeRuntime.graph
    graph.ensureInitialized()
    graph.refreshInBackground()
}

fun MainViewController(): UIViewController {
    val graph = IosPrototypeRuntime.graph
    graph.ensureInitialized()
    return ComposeUIViewController {
        val startupError by graph.startupError.collectAsState()
        val refreshError by graph.refreshError.collectAsState()
        App(
            repository = graph.repository,
            startupError = startupError,
            onRetryStartup = graph::retryInitialize,
            refreshError = refreshError,
            onRetryRefresh = graph::refreshInBackground,
            onDismissRefreshError = graph::clearRefreshError,
            appearanceStore = graph.appearanceStore,
        )
    }
}
