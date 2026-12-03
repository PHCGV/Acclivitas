package br.com.acclivitas.prototype.shared.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface AcclivitasDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLearningHelp(entity: LearningHelpEntity)

    @Query("SELECT * FROM learning_help WHERE ownerId = :ownerId AND itemId = :itemId")
    suspend fun learningHelp(ownerId: String, itemId: String): List<LearningHelpEntity>

    @Upsert
    suspend fun saveSkillAttempt(entity: SkillAttemptEntity)

    @Query("SELECT * FROM skill_attempts WHERE id = :id")
    suspend fun skillAttempt(id: String): SkillAttemptEntity?

    @Query("SELECT * FROM skill_attempts WHERE profile = :profile ORDER BY createdAtMs, rowid")
    suspend fun skillAttempts(profile: String): List<SkillAttemptEntity>

    @Query("SELECT * FROM local_decks WHERE profile = :profile ORDER BY importedAtMs DESC, id")
    suspend fun localDecks(profile: String): List<LocalDeckEntity>

    @Query("SELECT * FROM local_decks WHERE id = :id")
    suspend fun localDeck(id: String): LocalDeckEntity?

    @Upsert
    suspend fun saveLocalDeck(entity: LocalDeckEntity)

    @Query("DELETE FROM local_deck_items WHERE deckId = :id")
    suspend fun deleteLocalDeckItems(id: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLocalDeckItems(entities: List<LocalDeckItemEntity>)

    @Query("SELECT i.* FROM local_deck_items i LEFT JOIN question_progress p ON p.questionId = i.itemId AND p.profile = :profile " +
        "WHERE i.deckId = :id ORDER BY CASE WHEN p.due IS NOT NULL AND p.due <= :today THEN 0 WHEN p.seen IS NULL OR p.seen = 0 THEN 1 ELSE 2 END, " +
        "p.due, p.lastAnsweredMs, i.position LIMIT 5")
    suspend fun localDeckStudyItems(id: String, profile: String, today: String): List<LocalDeckItemEntity>

    @Query("SELECT * FROM guided_progress WHERE profile = :profile AND progressKey = :progressKey")
    suspend fun guidedProgress(profile: String, progressKey: String): GuidedProgressEntity?

    @Upsert
    suspend fun saveGuidedProgress(entity: GuidedProgressEntity)

    @Query("SELECT * FROM guided_reflections WHERE profile = :profile AND progressKey = :progressKey AND entryId = :entryId")
    suspend fun guidedReflection(profile: String, progressKey: String, entryId: String): GuidedReflectionEntity?

    @Upsert
    suspend fun saveGuidedReflection(entity: GuidedReflectionEntity)

    @Query("SELECT * FROM curriculum_completions WHERE profile = :profile ORDER BY completedAtMs ASC")
    suspend fun curriculumCompletions(profile: String): List<CurriculumCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCurriculumCompletion(entity: CurriculumCompletionEntity)

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun settings(): SettingsEntity?

    @Upsert
    suspend fun saveSettings(entity: SettingsEntity)

    @Query("SELECT * FROM budgets")
    suspend fun budgets(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE profile = :profile")
    suspend fun budget(profile: String): BudgetEntity?

    @Upsert
    suspend fun saveBudget(entity: BudgetEntity)

    @Query("SELECT * FROM study_sessions WHERE id = :id")
    suspend fun session(id: String): SessionEntity?

    @Query("SELECT * FROM study_sessions WHERE profile = :profile ORDER BY createdAtMs DESC, rowid DESC")
    suspend fun sessionsForProfile(profile: String): List<SessionEntity>

    @Upsert
    suspend fun saveSession(entity: SessionEntity)

    @Query("SELECT * FROM session_answers WHERE sessionId = :sessionId ORDER BY position ASC")
    suspend fun answersForSession(sessionId: String): List<AnswerEntity>

    @Query(
        "SELECT * FROM session_answers " +
            "WHERE sessionId IN (SELECT id FROM study_sessions WHERE profile = :profile) " +
            "ORDER BY sessionId, position ASC",
    )
    suspend fun answersForProfile(profile: String): List<AnswerEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAnswer(entity: AnswerEntity)

    @Query("SELECT * FROM bonus_grants WHERE sessionId = :sessionId")
    suspend fun grantForSession(sessionId: String): BonusGrantEntity?

    @Query("SELECT * FROM bonus_grants WHERE profile = :profile ORDER BY grantedAtMs DESC, rowid DESC")
    suspend fun grantsForProfile(profile: String): List<BonusGrantEntity>

    @Query("SELECT * FROM bonus_grants ORDER BY grantedAtMs DESC, rowid DESC")
    suspend fun allGrants(): List<BonusGrantEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGrant(entity: BonusGrantEntity)

    @Query("SELECT * FROM question_progress WHERE profile = :profile")
    suspend fun progressForProfile(profile: String): List<QuestionProgressEntity>

    @Query("SELECT * FROM question_progress WHERE profile = :profile AND questionId = :questionId")
    suspend fun progressForItem(profile: String, questionId: String): QuestionProgressEntity?

    @Upsert
    suspend fun saveProgress(entity: QuestionProgressEntity)

    @Query("SELECT * FROM lesson_completions WHERE profile = :profile ORDER BY completedAtMs ASC")
    suspend fun completionsForProfile(profile: String): List<LessonCompletionEntity>

    @Query("SELECT * FROM lesson_completions WHERE profile = :profile AND lessonId = :lessonId")
    suspend fun completion(profile: String, lessonId: String): LessonCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletionIgnore(entity: LessonCompletionEntity)

    @Query("SELECT * FROM active_sessions WHERE profile = :profile")
    suspend fun activeSession(profile: String): ActiveSessionEntity?

    @Upsert
    suspend fun saveActiveSession(entity: ActiveSessionEntity)

    @Query("SELECT * FROM session_drafts WHERE sessionId = :sessionId")
    suspend fun draftsForSession(sessionId: String): List<DraftEntity>

    @Query(
        "SELECT * FROM session_drafts " +
            "WHERE sessionId IN (SELECT id FROM study_sessions WHERE profile = :profile)",
    )
    suspend fun draftsForProfile(profile: String): List<DraftEntity>

    @Upsert
    suspend fun saveDraft(entity: DraftEntity)

    @Query("DELETE FROM session_drafts WHERE sessionId = :sessionId AND itemId = :itemId")
    suspend fun deleteDraft(sessionId: String, itemId: String)

    @Query("SELECT * FROM native_policies WHERE backend = :backend")
    suspend fun nativePolicy(backend: String): NativePolicyEntity?

    @Upsert
    suspend fun saveNativePolicy(entity: NativePolicyEntity)

    @Query("SELECT * FROM observer_cursors WHERE backend = :backend")
    suspend fun observerCursor(backend: String): ObserverCursorEntity?

    @Upsert
    suspend fun saveObserverCursor(entity: ObserverCursorEntity)

    @Query("SELECT * FROM apple_threshold_cursors WHERE monitorId = :monitorId")
    suspend fun appleThresholdCursor(monitorId: String): AppleThresholdCursorEntity?

    @Upsert
    suspend fun saveAppleThresholdCursor(entity: AppleThresholdCursorEntity)

    @Query("SELECT * FROM return_permits WHERE permitId = :permitId")
    suspend fun returnPermit(permitId: String): ReturnPermitEntity?

    @Query("SELECT * FROM return_permits WHERE sessionId = :sessionId")
    suspend fun returnPermitForSession(sessionId: String): ReturnPermitEntity?

    @Upsert
    suspend fun saveReturnPermit(entity: ReturnPermitEntity)
}
