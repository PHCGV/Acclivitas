package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.monitor.ExternalLaunchResult
import br.com.pausa.core.Budget
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.monitor.AppleThresholdEvent
import br.com.pausa.core.monitor.AppleThresholdResult
import br.com.pausa.core.monitor.ObservedConsumptionResult
import br.com.pausa.core.monitor.ObservedUsageInterval
import kotlinx.coroutines.flow.StateFlow

interface StudyRepository {
    val decks: br.com.acclivitas.prototype.shared.decks.DeckRepository? get() = null
    val catalog: StudyCatalog get() = PrototypeSampleCatalog
    val guidedLearning: GuidedLearningRepository? get() = null
    val learningEvidence: LearningEvidenceRepository? get() = null
    val state: StateFlow<StudySnapshot?>

    suspend fun initialize(): StudySnapshot

    suspend fun refresh(): StudySnapshot

    suspend fun selectLearning(language: String, level: String): StudySnapshot =
        throw UnsupportedOperationException("Seleção de curso indisponível.")

    suspend fun startStudy(request: StartStudy): StudySession

    suspend fun advanceMobileLesson(sessionId: String, revision: Int, command: MobileLessonCommand): StudySession =
        throw UnsupportedOperationException("Lição integrada indisponível.")

    suspend fun skipMobileSpeech(sessionId: String, revision: Int): StudySession =
        throw UnsupportedOperationException("Lição integrada indisponível.")

    suspend fun reviewMobileAnswer(sessionId: String, revision: Int, answer: StudyAnswer): StudySession =
        throw UnsupportedOperationException("Lição integrada indisponível.")

    suspend fun advanceCurriculumLesson(sessionId: String, revision: Int): StudySession =
        throw UnsupportedOperationException("Revisão da lição indisponível.")

    suspend fun reviewCurriculumAnswer(sessionId: String, revision: Int, answer: StudyAnswer): StudySession =
        throw UnsupportedOperationException("Revisão da lição indisponível.")

    suspend fun useCurriculumReviewWrittenAlternative(sessionId: String, revision: Int): StudySession =
        throw UnsupportedOperationException("Alternativa escrita de revisão indisponível.")

    suspend fun saveDraft(sessionId: String, itemId: String, answer: StudyAnswer?): StudySession

    suspend fun submitAnswer(sessionId: String, itemId: String, answer: StudyAnswer): StudySession

    suspend fun useWrittenAlternative(sessionId: String, itemId: String): StudySession =
        throw UnsupportedOperationException("Alternativa escrita indisponível.")

    suspend fun acknowledgeFeedback(sessionId: String, itemId: String): StudySession

    suspend fun claimReturn(sessionId: String): ReturnOutcome

    suspend fun changeProfile(profile: Profile): StudySnapshot

    suspend fun setSimulatedPolicy(
        active: Boolean? = null,
        selectedApps: Set<String>? = null,
        focusWindow: FocusWindow? = null,
    ): StudySnapshot

    suspend fun setFocusWindow(window: FocusWindow): StudySnapshot

    suspend fun consumeSimulatedTime(
        elapsedMs: Long,
        foregroundAppId: String?,
        screenUnlocked: Boolean = true,
        expectedGeneration: String? = null,
    ): Budget

    suspend fun setNativePolicy(
        active: Boolean? = null,
        selectedApps: Set<String>? = null,
        focusWindow: FocusWindow? = null,
        opaqueSelectionCount: Int? = null,
        opaqueSelectionRef: String? = null,
    ): StudySnapshot = throw UnsupportedOperationException("Native policy is not supported by this repository.")

    suspend fun allocateObserverEpoch(connectedAtMonotonicMs: Long): ObserverSessionContext =
        throw UnsupportedOperationException("Observer epoch allocation is not supported by this repository.")

    suspend fun consumeObservedInterval(
        interval: ObservedUsageInterval,
        screenUnlocked: Boolean,
    ): ObservedConsumptionResult =
        throw UnsupportedOperationException("Observed interval consumption is not supported by this repository.")

    suspend fun reconcileAppleThresholds(events: List<AppleThresholdEvent>): List<AppleThresholdResult> =
        throw UnsupportedOperationException("Apple threshold reconciliation is not supported by this repository.")

    suspend fun issueReturnPermit(sessionId: String): ReturnPermitOutcome =
        throw UnsupportedOperationException("Return permit issuance is not supported by this repository.")

    suspend fun consumeReturnPermit(permitId: String): ReturnPermitConsumeResult =
        throw UnsupportedOperationException("Return permit consumption is not supported by this repository.")

    suspend fun recordReturnLaunchResult(
        permitId: String,
        result: ExternalLaunchResult,
    ): ReturnOutcome =
        throw UnsupportedOperationException("Return launch recording is not supported by this repository.")
}
