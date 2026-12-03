package br.com.acclivitas.prototype.shared.data.db

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.pausa.core.Budget
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.QuestionProgress
import kotlinx.datetime.LocalDate

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val activeProfile: String = Profile.DEMO.name,
    val simulatedMonitorActive: Boolean = false,
    val simulatedSelectedAppsJson: String = "[]",
    val focusEnabled: Boolean = false,
    val focusStartMinute: Int = 540,
    val focusEndMinute: Int = 600,
    val normalQuotaMinutes: Int = 30,
    @ColumnInfo(defaultValue = "'en'") val learningLanguage: String = "en",
    @ColumnInfo(defaultValue = "'A1'") val learningLevel: String = "A1",
) {
    fun focusWindow(): FocusWindow = FocusWindow.restore(focusEnabled, focusStartMinute, focusEndMinute)
}

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val profile: String,
    val period: String,
    val generation: String,
    val baseMs: Long,
    val remainingMs: Long,
    val consumedMs: Long = 0,
    val rewardCount: Int = 0,
) {
    fun toCore(): Budget = Budget(
        profile = Profile.valueOf(profile),
        period = period,
        generation = generation,
        baseMs = baseMs,
        remainingMs = remainingMs,
        consumedMs = consumedMs,
        rewardCount = rewardCount,
    )

    companion object {
        fun from(budget: Budget): BudgetEntity = BudgetEntity(
            profile = budget.profile.name,
            period = budget.period,
            generation = budget.generation,
            baseMs = budget.baseMs,
            remainingMs = budget.remainingMs,
            consumedMs = budget.consumedMs,
            rewardCount = budget.rewardCount,
        )
    }
}

@Entity(
    tableName = "study_sessions",
    indices = [
        Index("profile"),
        Index("createdAtMs"),
    ],
)
data class SessionEntity(
    @PrimaryKey val id: String,
    val profile: String,
    val generation: String,
    val sourceKind: String,
    val sourceId: String?,
    val courseId: String?,
    val courseVersion: String?,
    val language: String?,
    val itemsSnapshotJson: String,
    val itemCount: Int,
    val evaluationMode: String,
    val countForBalance: Boolean,
    val rewardEligible: Boolean,
    val bonusIneligibleReason: String? = null,
    val originAppId: String? = null,
    val createdAtMs: Long,
    val completedAtMs: Long? = null,
    val score: Int? = null,
    val declaredRememberedCount: Int? = null,
    val grantedMs: Long = 0,
    val feedbackAcknowledgedCount: Int = 0,
    val returnHandled: Boolean = false,
    val returnAuthorized: Boolean = false,
    val returnMessage: String? = null,
    val preparationJson: String? = null,
    @ColumnInfo(defaultValue = "0") val assistanceTracked: Boolean = false,
)

@Entity(tableName = "guided_progress", primaryKeys = ["profile", "progressKey"])
data class GuidedProgressEntity(
    val profile: String, val progressKey: String, val nextIndex: Int, val updatedAtMs: Long,
)

@Entity(tableName = "guided_reflections", primaryKeys = ["profile", "progressKey", "entryId"])
data class GuidedReflectionEntity(
    val profile: String, val progressKey: String, val entryId: String, val text: String, val updatedAtMs: Long,
)

@Entity(tableName = "curriculum_completions", primaryKeys = ["profile", "courseId", "courseVersion", "lessonId"])
data class CurriculumCompletionEntity(
    val profile: String, val courseId: String, val courseVersion: String, val lessonId: String,
    val completedAtMs: Long, val sessionId: String,
)

@Entity(tableName = "local_decks", indices = [Index("profile")])
data class LocalDeckEntity(
    @PrimaryKey val id: String, val profile: String, val name: String, val sourceKey: String,
    val mode: String, val version: String, val cardCount: Int, val importedAtMs: Long,
)

@Entity(tableName = "local_deck_items", primaryKeys = ["deckId", "itemId"],
    indices = [Index(value = ["deckId", "position"], unique = true)],
    foreignKeys = [ForeignKey(entity = LocalDeckEntity::class, parentColumns = ["id"], childColumns = ["deckId"], onDelete = ForeignKey.CASCADE)])
data class LocalDeckItemEntity(val deckId: String, val itemId: String, val position: Int, val itemJson: String)

@Entity(
    tableName = "session_answers",
    primaryKeys = ["sessionId", "itemId"],
    indices = [
        Index(value = ["sessionId", "position"], unique = true),
    ],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class AnswerEntity(
    val sessionId: String,
    val itemId: String,
    val position: Int,
    val answerKind: String,
    val choiceIndex: Int? = null,
    val textValue: String? = null,
    val spokenFinal: Boolean? = null,
    val selfRemembered: Boolean? = null,
    val correct: Boolean,
    val answeredAtMs: Long,
)

@Entity(
    tableName = "bonus_grants",
    indices = [
        Index("profile"),
        Index("period"),
    ],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class BonusGrantEntity(
    @PrimaryKey val sessionId: String,
    val profile: String,
    val period: String,
    val generation: String,
    val grantedMs: Long,
    val grantedAtMs: Long,
)

@Entity(
    tableName = "question_progress",
    primaryKeys = ["profile", "questionId"],
)
data class QuestionProgressEntity(
    val profile: String,
    val questionId: String,
    val seen: Int = 0,
    val correct: Int = 0,
    val errors: Int = 0,
    val streak: Int = 0,
    val due: String? = null,
    val lastAnsweredMs: Long = 0,
    val declaredSeen: Int = 0,
    val declaredCorrect: Int = 0,
    val declaredLastAnsweredMs: Long = 0,
) {
    fun toCore(): QuestionProgress = QuestionProgress(
        questionId = questionId,
        seen = seen,
        correct = correct,
        errors = errors,
        streak = streak,
        due = due?.let(LocalDate::parse),
        lastAnswered = lastAnsweredMs,
    )

    companion object {
        fun fromVerified(
            profile: String,
            progress: QuestionProgress,
            declaredSeen: Int,
            declaredCorrect: Int,
            declaredLastAnsweredMs: Long,
        ): QuestionProgressEntity = QuestionProgressEntity(
            profile = profile,
            questionId = progress.questionId,
            seen = progress.seen,
            correct = progress.correct,
            errors = progress.errors,
            streak = progress.streak,
            due = progress.due?.toString(),
            lastAnsweredMs = progress.lastAnswered,
            declaredSeen = declaredSeen,
            declaredCorrect = declaredCorrect,
            declaredLastAnsweredMs = declaredLastAnsweredMs,
        )
    }
}

@Entity(
    tableName = "lesson_completions",
    primaryKeys = ["profile", "lessonId"],
)
data class LessonCompletionEntity(
    val profile: String,
    val lessonId: String,
    val completedAtMs: Long,
    val sessionId: String,
    val courseVersion: String?,
)

@Entity(
    tableName = "active_sessions",
    indices = [
        Index("sessionId"),
    ],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ActiveSessionEntity(
    @PrimaryKey val profile: String,
    val sessionId: String,
)

@Entity(
    tableName = "session_drafts",
    primaryKeys = ["sessionId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class DraftEntity(
    val sessionId: String,
    val itemId: String,
    val answerKind: String,
    val choiceIndex: Int? = null,
    val textValue: String? = null,
    val updatedAtMs: Long,
)

@Entity(tableName = "native_policies")
data class NativePolicyEntity(
    @PrimaryKey val backend: String,
    val active: Boolean = false,
    val policyRevision: Long = 1L,
    val selectedAppsJson: String = "[]",
    val opaqueSelectionCount: Int = 0,
    val opaqueSelectionRef: String? = null,
    val updatedAtMs: Long = 0L,
)

@Entity(tableName = "observer_cursors")
data class ObserverCursorEntity(
    @PrimaryKey val backend: String,
    val nextEpoch: Long = 1L,
    val observerEpoch: Long = 0L,
    val connectedAtMonotonicMs: Long = 0L,
    val lastSequence: Long = 0L,
    val lastEndMonotonicMs: Long = 0L,
    val activeProfile: String? = null,
    val budgetGeneration: String? = null,
    val policyRevision: Long = 0L,
)

@Entity(tableName = "apple_threshold_cursors")
data class AppleThresholdCursorEntity(
    @PrimaryKey val monitorId: String,
    val period: String,
    val budgetGeneration: String,
    val policyRevision: Long,
    val appliedCumulativeMs: Long = 0L,
    val appliedEventIdsJson: String = "[]",
)

@Entity(
    tableName = "return_permits",
    indices = [
        Index("sessionId", unique = true),
        Index("issuedAtMs"),
    ],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ReturnPermitEntity(
    @PrimaryKey val permitId: String,
    val sessionId: String,
    val backend: String,
    val originId: String,
    val profile: String,
    val budgetGeneration: String,
    val policyRevision: Long,
    val issuedAtMs: Long,
    val expiresAtMs: Long,
    val consumedAtMs: Long? = null,
    val launchStatus: String,
    val launchMessage: String? = null,
)


@Entity(tableName = "learning_help", primaryKeys = ["ownerId", "itemId", "kind", "lexicalId", "timing"])
data class LearningHelpEntity(
    val ownerId: String, val itemId: String, val kind: String, val lexicalId: String,
    val timing: String, val profile: String, val createdAtMs: Long, val reviewDue: String? = null,
)

@Entity(tableName = "skill_attempts")
data class SkillAttemptEntity(
    @PrimaryKey val id: String, val profile: String, val language: String,
    val courseId: String, val courseVersion: String, val skillId: String,
    val planVersion: String, val planJson: String, val variantIndex: Int, val mode: String,
    val createdAtMs: Long, val answeredAtMs: Long? = null,
    val choiceIndex: Int? = null, val correct: Boolean? = null, val assisted: Boolean = false,
    val due: String? = null,
)
