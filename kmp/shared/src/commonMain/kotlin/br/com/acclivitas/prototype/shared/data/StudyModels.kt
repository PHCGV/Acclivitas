package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Budget
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.QuestionProgress
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ObservedUsageContext
import br.com.pausa.core.monitor.ObservedUsageCursor
import br.com.pausa.core.monitor.ReturnPermit
import kotlinx.serialization.Serializable

/**
 * Explicit simulated screen-time policy persisted locally for offline E2a validation.
 * Never grants or implies real Android Accessibility or Apple FamilyControls authorization.
 */
data class SimulatedScreenTimePolicy(
    val active: Boolean = false,
    val selectedApps: Set<String> = emptySet(),
    val focusWindow: FocusWindow = FocusWindow.create(),
    val isSimulatedOnly: Boolean = true,
) {
    init {
        require(isSimulatedOnly)
    }
}

data class NativeScreenTimePolicy(
    val backend: MonitorBackendKind,
    val active: Boolean = false,
    val policyRevision: Long = 1L,
    val selectedApps: Set<String> = emptySet(),
    val opaqueSelectionCount: Int = 0,
    val focusWindow: FocusWindow = FocusWindow.create(),
) {
    init {
        require(backend != MonitorBackendKind.SIMULATED) {
            "NativeScreenTimePolicy cannot represent SIMULATED backend."
        }
        require(policyRevision >= 1L)
        require(opaqueSelectionCount >= 0)
    }

    val hasAnySelection: Boolean
        get() = selectedApps.isNotEmpty() || opaqueSelectionCount > 0
}

data class ObserverSessionContext(
    val context: ObservedUsageContext,
    val cursor: ObservedUsageCursor,
)

data class StudySettings(
    val activeProfile: Profile,
    val simulatedPolicy: SimulatedScreenTimePolicy,
    val normalQuotaMinutes: Int = 30,
    val backend: MonitorBackendKind = MonitorBackendKind.SIMULATED,
    val nativePolicy: NativeScreenTimePolicy? = null,
    val learningLanguage: String = "en",
    val learningLevel: String = "A1",
)

@Serializable
data class StudyPreparation(
    val title: String,
    val summary: String,
    val notes: List<String>,
    val isSyntheticSample: Boolean = true,
    val mobileLesson: MobileLessonProgress? = null,
    val mobilePresentation: MobileCurriculumPresentation? = null,
    val mobileProgress: MobileCurriculumProgress? = null,
)

data class StudyCatalogEntry(
    val source: StudySource,
    val courseId: String?,
    val courseVersion: String?,
    val language: String?,
    val title: String,
    val evaluationMode: EvaluationMode,
    val items: List<StudyItem>,
    val preparation: StudyPreparation? = null,
    val profile: Profile? = null,
)

interface StudyCatalog {
    fun findEntry(source: StudySource): StudyCatalogEntry?

    suspend fun initialize() {}

    suspend fun loadEntry(source: StudySource): StudyCatalogEntry? = findEntry(source)
}

data class StartStudy(
    val source: StudySource,
    val countForBalance: Boolean = true,
    val originAppId: String? = null,
    val useWrittenAlternatives: Boolean = false,
    val integratedMobileLesson: Boolean = false,
    val curriculumMobilePresentation: Boolean = false,
)

data class RecordedAnswer(
    val sessionId: String,
    val itemId: String,
    val position: Int,
    val answer: StudyAnswer,
    val correct: Boolean,
    val answeredAtMs: Long,
)

data class SessionDraft(
    val sessionId: String,
    val itemId: String,
    val answer: StudyAnswer,
    val updatedAtMs: Long,
)

data class StudySession(
    val id: String,
    val profile: Profile,
    val generation: String,
    val sourceKind: String,
    val sourceId: String?,
    val courseId: String?,
    val courseVersion: String?,
    val language: String?,
    val items: List<StudyItem>,
    val evaluationMode: EvaluationMode,
    val countForBalance: Boolean,
    val rewardEligible: Boolean,
    val bonusIneligibleReason: String?,
    val originAppId: String?,
    val createdAtMs: Long,
    val completedAtMs: Long?,
    val score: Int?,
    val declaredRememberedCount: Int?,
    val grantedMs: Long,
    val feedbackAcknowledgedCount: Int,
    val returnHandled: Boolean,
    val returnAuthorized: Boolean,
    val returnMessage: String?,
    val answers: List<RecordedAnswer>,
    val currentDraft: SessionDraft? = null,
    val preparation: StudyPreparation? = null,
    val assistanceTracked: Boolean = false,
) {
    val isCompleted: Boolean get() = completedAtMs != null
    val awaitingFinalFeedbackAck: Boolean get() = isCompleted && feedbackAcknowledgedCount < items.size
    val isResultReady: Boolean get() = isCompleted && feedbackAcknowledgedCount >= items.size &&
        (preparation?.mobileLesson == null || preparation.mobileLesson.phase == MobileLessonPhase.RESULT) &&
        ((preparation?.mobilePresentation == null) == (preparation?.mobileProgress == null)) &&
        (preparation?.mobileProgress == null || preparation.mobileProgress.phase == MobileCurriculumPhase.RESULT)
    val currentItem: StudyItem? get() = items.getOrNull(answers.size)
    val lastAnswer: RecordedAnswer? get() = answers.lastOrNull()
    val lastAnsweredItem: StudyItem? get() = lastAnswer?.let { answer -> items.getOrNull(answer.position) }
}

data class BonusGrant(
    val sessionId: String,
    val profile: Profile,
    val period: String,
    val generation: String,
    val grantedMs: Long,
    val grantedAtMs: Long,
)

data class QuestionProgressRecord(
    val profile: Profile,
    val verified: QuestionProgress,
    val declaredSeen: Int,
    val declaredCorrect: Int,
    val declaredLastAnsweredMs: Long,
)

data class LessonCompletion(
    val profile: Profile,
    val lessonId: String,
    val completedAtMs: Long,
    val sessionId: String,
    val courseVersion: String?,
)

enum class ReturnStatus {
    AUTHORIZED_SIMULATED,
    AUTHORIZED_NATIVE,
    NO_ORIGIN,
    ALREADY_HANDLED,
    NOT_COMPLETED,
    DENIED_EXPIRED_SESSION,
    DENIED_INSUFFICIENT_SCORE,
    DENIED_NO_GRANT,
    DENIED_PAUSED,
    DENIED_UNSELECTED,
    DENIED_FOCUS,
    DENIED_EXHAUSTED,
    DENIED_LAUNCH_FAILED,
    MISSING_SESSION,
}

data class ReturnOutcome(
    val sessionId: String,
    val status: ReturnStatus,
    val authorizedAppId: String? = null,
    val message: String? = null,
    val isSimulated: Boolean = true,
    val claimConsumed: Boolean = false,
) {
    val authorized: Boolean
        get() = status == ReturnStatus.AUTHORIZED_SIMULATED || status == ReturnStatus.AUTHORIZED_NATIVE
}

data class ReturnPermitOutcome(
    val outcome: ReturnOutcome,
    val permit: ReturnPermit? = null,
)

data class ReturnPermitConsumeResult(
    val permit: ReturnPermit? = null,
    val outcome: ReturnOutcome,
)

data class StudySnapshot(
    val settings: StudySettings,
    val budget: Budget,
    val budgetsByProfile: Map<Profile, Budget>,
    val activeSession: StudySession?,
    val sessions: List<StudySession>,
    val progress: List<QuestionProgressRecord>,
    val completions: List<LessonCompletion>,
    val bonusGrants: List<BonusGrant>,
    val accessDecision: AccessDecision,
    val isSimulatedMonitor: Boolean = true,
    val backend: MonitorBackendKind = MonitorBackendKind.SIMULATED,
    val observerCursor: ObservedUsageCursor? = null,
    val currentLocalDate: String = budget.period,
)
