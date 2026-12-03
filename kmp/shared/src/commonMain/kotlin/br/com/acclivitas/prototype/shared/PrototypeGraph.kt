package br.com.acclivitas.prototype.shared

import br.com.acclivitas.prototype.shared.media.*
import br.com.acclivitas.prototype.shared.decks.DeckImportService
import br.com.acclivitas.prototype.shared.decks.UnavailableDeckImportService
import br.com.acclivitas.prototype.shared.data.ReturnOutcome
import br.com.acclivitas.prototype.shared.data.ReturnStatus
import br.com.acclivitas.prototype.shared.data.StudyRepository
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.monitor.ExternalLaunchResult
import br.com.acclivitas.prototype.shared.monitor.MonitorAuthorization
import br.com.acclivitas.prototype.shared.monitor.NativeAuthorizationStatus
import br.com.acclivitas.prototype.shared.monitor.NativeSelectionState
import br.com.acclivitas.prototype.shared.monitor.ScreenTimeGateway
import br.com.acclivitas.prototype.shared.monitor.ScreenTimePolicySnapshot
import br.com.acclivitas.prototype.shared.monitor.SelectableApp
import br.com.acclivitas.prototype.shared.monitor.SimulatedScreenTimeGateway
import br.com.acclivitas.prototype.shared.presentation.AppearancePreferencesStore
import br.com.acclivitas.prototype.shared.presentation.InMemoryAppearancePreferencesStore
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ReturnLaunchStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared process/controller graph holding the single [AcclivitasDatabase], [StudyRepository],
 * [ScreenTimeGateway], [AppearancePreferencesStore], coroutine scope, and error states.
 */
class PrototypeGraph(
    val database: AcclivitasDatabase,
    val repository: StudyRepository,
    private val coroutineScope: CoroutineScope,
    val appearanceStore: AppearancePreferencesStore = InMemoryAppearancePreferencesStore(),
    val gateway: ScreenTimeGateway = SimulatedScreenTimeGateway(),
    val speechGateway: SpeechGateway = UnavailableSpeechGateway,
    val ttsGateway: TtsGateway = UnavailableTtsGateway,
    val deckImports: DeckImportService = UnavailableDeckImportService,
    val localMedia: LocalMediaGateway = UnavailableLocalMediaGateway,
) {
    private val mutableStartupError = MutableStateFlow<String?>(null)
    val startupError: StateFlow<String?> = mutableStartupError.asStateFlow()

    private val mutableRefreshError = MutableStateFlow<String?>(null)
    val refreshError: StateFlow<String?> = mutableRefreshError.asStateFlow()

    private val mutableInitializing = MutableStateFlow(false)
    val initializing: StateFlow<Boolean> = mutableInitializing.asStateFlow()

    private val mutableSelectableApps = MutableStateFlow<List<SelectableApp>>(emptyList())
    val selectableApps: StateFlow<List<SelectableApp>> = mutableSelectableApps.asStateFlow()

    fun ensureInitialized() {
        if (repository.state.value != null || mutableInitializing.value) return
        retryInitialize()
    }

    fun retryInitialize() {
        if (mutableInitializing.value) return
        mutableInitializing.value = true
        mutableStartupError.value = null
        coroutineScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    repository.initialize().also { snap ->
                        gateway.refreshAuthorization()
                        mutableSelectableApps.value = gateway.listSelectableApps()
                        syncPolicyToGateway(snap)
                    }
                }
                if (snapshot.backend != gateway.backend) {
                    mutableStartupError.value = "Incompatibilidade entre backend do repositório e gateway."
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                mutableStartupError.value = error.message?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível abrir os dados locais. Tente novamente."
            } finally {
                mutableInitializing.value = false
            }
        }
    }

    fun refreshInBackground() {
        if (repository.state.value == null || mutableInitializing.value) return
        coroutineScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val snapshot = repository.refresh()
                    gateway.refreshAuthorization()
                    syncPolicyToGateway(snapshot)
                }
                mutableRefreshError.value = null
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                mutableRefreshError.value = error.message?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível atualizar os dados locais."
            }
        }
    }

    suspend fun refreshAppsAndAuthorization() {
        withContext(Dispatchers.IO) {
            gateway.refreshAuthorization()
            mutableSelectableApps.value = gateway.listSelectableApps()
        }
    }

    /**
     * Executes the single-use native return permit flow:
     * issue permit -> consume permit in Room BEFORE OS launch -> verify live authorization ->
     * launch via gateway -> record launch outcome without ever re-granting bonus on failure.
     */
    suspend fun executeReturnClaim(sessionId: String): ReturnOutcome {
        if (gateway.backend == MonitorBackendKind.SIMULATED) {
            return repository.claimReturn(sessionId)
        }
        val issued = repository.issueReturnPermit(sessionId)
        val permit = issued.permit ?: return issued.outcome

        val auth = gateway.refreshAuthorization() as? MonitorAuthorization.Native
        if (auth?.status != NativeAuthorizationStatus.CONNECTED) {
            // Do not launch externally when OS permission/connection was revoked; consume safely via record.
            val consumed = repository.consumeReturnPermit(permit.permitId)
            val consumedPermit = consumed.permit ?: return consumed.outcome
            return repository.recordReturnLaunchResult(
                consumedPermit.permitId,
                ExternalLaunchResult(
                    status = ReturnLaunchStatus.CANCELLED_REVOKED,
                    message = "Permissão nativa ausente ou desconectada; abra o aplicativo manualmente.",
                ),
            )
        }

        val consumed = repository.consumeReturnPermit(permit.permitId)
        val consumedPermit = consumed.permit ?: return consumed.outcome

        val launchResult = gateway.launchAuthorizedApp(consumedPermit.originId)
        return repository.recordReturnLaunchResult(consumedPermit.permitId, launchResult)
    }

    private suspend fun syncPolicyToGateway(snapshot: StudySnapshot) {
        if (snapshot.backend == MonitorBackendKind.SIMULATED) {
            gateway.syncPolicy(
                ScreenTimePolicySnapshot(
                    backend = MonitorBackendKind.SIMULATED,
                    active = snapshot.settings.simulatedPolicy.active,
                    policyRevision = 1L,
                    profile = snapshot.budget.profile,
                    period = snapshot.budget.period,
                    budgetGeneration = snapshot.budget.generation,
                    remainingMs = snapshot.budget.remainingMs,
                    focusWindow = snapshot.settings.simulatedPolicy.focusWindow,
                    selection = NativeSelectionState.PackageList(snapshot.settings.simulatedPolicy.selectedApps),
                    accessDecision = snapshot.accessDecision,
                ),
            )
        } else {
            val native = snapshot.settings.nativePolicy ?: return
            val selection = if (snapshot.backend == MonitorBackendKind.APPLE_SCREEN_TIME) {
                NativeSelectionState.OpaqueAppleTokens(selectedCount = native.opaqueSelectionCount)
            } else {
                NativeSelectionState.PackageList(native.selectedApps)
            }
            gateway.syncPolicy(
                ScreenTimePolicySnapshot(
                    backend = snapshot.backend,
                    active = native.active,
                    policyRevision = native.policyRevision,
                    profile = snapshot.budget.profile,
                    period = snapshot.budget.period,
                    budgetGeneration = snapshot.budget.generation,
                    remainingMs = snapshot.budget.remainingMs,
                    focusWindow = native.focusWindow,
                    selection = selection,
                    accessDecision = snapshot.accessDecision,
                ),
            )
        }
    }

    fun clearRefreshError() {
        mutableRefreshError.value = null
    }

    fun close() {
        deckImports.close()
        localMedia.close()
        speechGateway.close()
        ttsGateway.close()
        coroutineScope.cancel()
        database.close()
    }
}
