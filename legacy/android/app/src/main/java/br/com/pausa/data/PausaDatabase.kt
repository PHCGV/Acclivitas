package br.com.pausa.data

import androidx.room.*
import br.com.pausa.core.StudyCourse
import br.com.pausa.core.Budget
import br.com.pausa.core.Profile
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.QuestionProgress
import java.time.LocalDate
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val profile: String = Profile.DEMO.name,
    val disclosureAccepted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val progressBackfilled: Boolean = false,
    @ColumnInfo(defaultValue = "''") val displayName: String = "",
    @ColumnInfo(defaultValue = "'wave'") val avatar: String = "wave",
    @ColumnInfo(defaultValue = "'DAILY'") val goal: String = "DAILY",
    @ColumnInfo(defaultValue = "0") val reduceMotion: Boolean = false,
    @ColumnInfo(defaultValue = "1") val offerListening: Boolean = true,
    @ColumnInfo(defaultValue = "1") val offerSpeaking: Boolean = true,
    @ColumnInfo(defaultValue = "1") val onboardingCompleted: Boolean = false,
    @ColumnInfo(defaultValue = "'SYSTEM'") val themeMode: String = "SYSTEM",
    @ColumnInfo(defaultValue = "1") val soundEffects: Boolean = true,
    @ColumnInfo(defaultValue = "'en'") val studyLanguage: String = "en",
    @ColumnInfo(defaultValue = "'english-cefr-1'") val englishCourse: String = StudyCourse.ENGLISH.id,
    @ColumnInfo(defaultValue = "'BLUE'") val avatarColor: String = "BLUE",
    @ColumnInfo(defaultValue = "'NONE'") val avatarAccessory: String = "NONE",
    @ColumnInfo(defaultValue = "'RIGHT'") val avatarHand: String = "RIGHT",
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val profile: String,
    val period: String,
    val generation: String,
    val baseMs: Long,
    val remainingMs: Long,
    val consumedMs: Long = 0,
    val rewardCount: Int = 0,
    val selectedPackages: List<String> = emptyList(),
    val active: Boolean = false,
) {
    fun budget() = Budget(Profile.valueOf(profile), period, generation, baseMs, remainingMs, consumedMs, rewardCount)
    fun withBudget(value: Budget) = copy(
        period = value.period, generation = value.generation, baseMs = value.baseMs,
        remainingMs = value.remainingMs, consumedMs = value.consumedMs, rewardCount = value.rewardCount,
    )
    companion object {
        fun from(value: Budget) = BudgetEntity(
            value.profile.name, value.period, value.generation, value.baseMs, value.remainingMs,
            value.consumedMs, value.rewardCount,
        )
    }
}

@Entity(tableName = "attempts", indices = [Index("profile")])
data class AttemptEntity(
    @PrimaryKey val id: String,
    val profile: String,
    val generation: String,
    val questionIds: List<String>,
    val answers: List<Int> = emptyList(),
    val rewardEligible: Boolean,
    val createdAt: Long,
    val completedAt: Long? = null,
    val correct: Int? = null,
    val grantedMs: Long = 0,
    val originPackage: String? = null,
    @ColumnInfo(defaultValue = "0") val returnHandled: Boolean = false,
    @ColumnInfo(defaultValue = "'LEGACY'") val source: String = "LEGACY",
    val sourceId: String? = null,
    @ColumnInfo(defaultValue = "'VERIFIED'") val evaluation: String = "VERIFIED",
    val itemsJson: String? = null,
    val bonusReason: String? = null,
    val returnMessage: String? = null,
    @ColumnInfo(defaultValue = "1") val countForBalance: Boolean = true,
    @ColumnInfo(defaultValue = "1") val speakingAllowed: Boolean = true,
    @ColumnInfo(defaultValue = "'[]'") val typedAnswers: String = "[]",
    @ColumnInfo(defaultValue = "NULL") val language: String? = null,
    @ColumnInfo(defaultValue = "NULL") val courseId: String? = null,
    @ColumnInfo(defaultValue = "'[]'") val helpedItemIds: List<String> = emptyList(),

)

@Entity(tableName = "focus_windows")
data class FocusEntity(
    @PrimaryKey val profile: String,
    val enabled: Boolean = false,
    val startMinute: Int = 540,
    val endMinute: Int = 600,
) {
    fun window() = FocusWindow(enabled, startMinute, endMinute)
}

@Entity(tableName = "question_progress", primaryKeys = ["profile", "questionId"])
data class QuestionProgressEntity(
    val profile: String, val questionId: String, val seen: Int, val correct: Int, val errors: Int,
    val streak: Int, val due: String?, val lastAnswered: Long,
    @ColumnInfo(defaultValue = "0") val declaredSeen: Int = 0,
    @ColumnInfo(defaultValue = "0") val declaredCorrect: Int = 0,
) {
    fun progress() = QuestionProgress(questionId, seen, correct, errors, streak, due?.let(LocalDate::parse), lastAnswered)
    companion object {
        fun from(profile: String, p: QuestionProgress) = QuestionProgressEntity(
            profile, p.questionId, p.seen, p.correct, p.errors, p.streak, p.due?.toString(), p.lastAnswered)
    }
}

@Entity(tableName = "decks", indices = [Index("profile")])
data class DeckEntity(@PrimaryKey val id: String, val profile: String, val name: String, val evaluation: String,
    val importedAt: Long, val sourceKey: String, val cardCount: Int, val verifiedCount: Int)

@Entity(tableName = "imported_cards", primaryKeys = ["deckId", "id"])
data class ImportedCardEntity(val deckId: String, val id: String, val itemJson: String, val verified: Boolean, val customAnswers: String? = null)

@Entity(tableName = "course_state", primaryKeys = ["profile", "courseId"])
data class CourseStateEntity(val profile: String, val level: String = "A1", @ColumnInfo(defaultValue = "'en'") val language: String = "en",
    @ColumnInfo(defaultValue = "'english-cefr-1'") val courseId: String = StudyCourse.selected(language))

@Entity(tableName = "lesson_completions", primaryKeys = ["profile", "lessonId"])
data class LessonCompletionEntity(val profile: String, val lessonId: String, val completedAt: Long)

@Entity(tableName = "application_records", indices = [Index("profile")])
data class ApplicationRecordEntity(@PrimaryKey val id: String, val profile: String, val taskId: String,
    val language: String, val taskJson: String, val response: String = "", val modality: String = "TEXT",
    val ratingsJson: String = "[-1,-1,-1,-1]", val createdAt: Long, val updatedAt: Long,
    val completedAt: Long? = null,
    @ColumnInfo(defaultValue = "'spanish-cefr-1'") val courseId: String = StudyCourse.SPANISH.id)

@Entity(tableName = "diagnostics", indices = [Index("profile")])
data class DiagnosticEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profile: String,
    val timestamp: Long,
    val message: String,
)

class Converters {
    @TypeConverter fun stringsToJson(value: List<String>): String = JSONArray(value).toString()
    @TypeConverter fun jsonToStrings(value: String): List<String> = JSONArray(value).let { a -> List(a.length()) { a.getString(it) } }
    @TypeConverter fun intsToJson(value: List<Int>): String = JSONArray(value).toString()
    @TypeConverter fun jsonToInts(value: String): List<Int> = JSONArray(value).let { a -> List(a.length()) { a.getInt(it) } }
}

@Dao
interface PausaDao {
    @Query("SELECT * FROM settings WHERE id = 1") suspend fun settings(): SettingsEntity?
    @Upsert suspend fun saveSettings(value: SettingsEntity)
    @Query("SELECT * FROM budgets") suspend fun budgets(): List<BudgetEntity>
    @Query("SELECT * FROM budgets WHERE profile = :profile") suspend fun budget(profile: String): BudgetEntity?
    @Upsert suspend fun saveBudget(value: BudgetEntity)
    @Query("UPDATE budgets SET active = 0") suspend fun pauseAll()
    @Query("SELECT * FROM attempts WHERE id = :id") suspend fun attempt(id: String): AttemptEntity?
    @Query("SELECT * FROM attempts WHERE profile = :profile ORDER BY createdAt DESC, rowid DESC")
    suspend fun attempts(profile: String): List<AttemptEntity>
    @Query("SELECT * FROM attempts ORDER BY createdAt ASC, rowid ASC") suspend fun allAttempts(): List<AttemptEntity>
    @Query("SELECT * FROM focus_windows WHERE profile = :profile") suspend fun focus(profile: String): FocusEntity?
    @Upsert suspend fun saveFocus(value: FocusEntity)
    @Query("SELECT * FROM question_progress WHERE profile = :profile") suspend fun progress(profile: String): List<QuestionProgressEntity>
    @Upsert suspend fun saveProgress(value: QuestionProgressEntity)
    @Query("DELETE FROM question_progress WHERE profile = :profile") suspend fun deleteProgress(profile: String)
    @Query("DELETE FROM question_progress") suspend fun clearProgress()
    @Query("SELECT * FROM decks WHERE profile = :profile ORDER BY name") suspend fun decks(profile: String): List<DeckEntity>
    @Query("SELECT * FROM decks WHERE id = :id") suspend fun deck(id: String): DeckEntity?
    @Upsert suspend fun saveDeck(value: DeckEntity)
    @Query("SELECT * FROM imported_cards WHERE deckId = :deckId") suspend fun cards(deckId: String): List<ImportedCardEntity>
    @Upsert suspend fun saveCards(values: List<ImportedCardEntity>)
    @Query("DELETE FROM imported_cards WHERE deckId = :deckId") suspend fun deleteCards(deckId: String)
    @Query("SELECT * FROM course_state WHERE profile = :profile AND courseId = :courseId") suspend fun courseState(profile: String, courseId: String = StudyCourse.ENGLISH.id): CourseStateEntity?
    @Upsert suspend fun saveCourseState(value: CourseStateEntity)
    @Query("SELECT * FROM lesson_completions WHERE profile = :profile") suspend fun completions(profile: String): List<LessonCompletionEntity>
    @Upsert suspend fun saveCompletion(value: LessonCompletionEntity)
    @Query("DELETE FROM lesson_completions WHERE profile = :profile") suspend fun deleteCompletions(profile: String)
    @Query("DELETE FROM imported_cards") suspend fun clearCards()
    @Query("DELETE FROM decks") suspend fun clearDecks()
    @Query("DELETE FROM lesson_completions") suspend fun clearCompletions()
    @Query("DELETE FROM course_state") suspend fun clearCourseState()
    @Query("SELECT * FROM application_records WHERE profile = :profile ORDER BY updatedAt DESC") suspend fun applications(profile: String): List<ApplicationRecordEntity>
    @Query("SELECT * FROM application_records WHERE id = :id") suspend fun application(id: String): ApplicationRecordEntity?
    @Upsert suspend fun saveApplication(value: ApplicationRecordEntity)
    @Query("DELETE FROM application_records WHERE profile = :profile") suspend fun deleteApplications(profile: String)
    @Query("DELETE FROM application_records") suspend fun clearApplications()
    @Upsert suspend fun saveAttempt(value: AttemptEntity)
    @Query("DELETE FROM attempts WHERE profile = :profile") suspend fun deleteAttempts(profile: String)
    @Insert suspend fun insertEvent(value: DiagnosticEntity)
    @Query("SELECT * FROM diagnostics WHERE profile = :profile ORDER BY id DESC LIMIT 40")
    suspend fun events(profile: String): List<DiagnosticEntity>
    @Query("DELETE FROM diagnostics WHERE profile = :profile") suspend fun deleteEvents(profile: String)
    @Query("DELETE FROM diagnostics WHERE id NOT IN (SELECT id FROM diagnostics ORDER BY id DESC LIMIT 200)")
    suspend fun trimEvents()
    @Query("DELETE FROM attempts") suspend fun clearAttempts()
    @Query("DELETE FROM diagnostics") suspend fun clearEvents()
}

@Database(entities = [SettingsEntity::class, BudgetEntity::class, AttemptEntity::class, DiagnosticEntity::class, FocusEntity::class, QuestionProgressEntity::class, DeckEntity::class, ImportedCardEntity::class, CourseStateEntity::class, LessonCompletionEntity::class, ApplicationRecordEntity::class], version = 8, exportSchema = true,
    autoMigrations = [AutoMigration(from = 7, to = 8)])
@TypeConverters(Converters::class)
abstract class PausaDatabase : RoomDatabase() {
    abstract fun dao(): PausaDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE settings ADD COLUMN progressBackfilled INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE attempts ADD COLUMN originPackage TEXT")
        db.execSQL("ALTER TABLE attempts ADD COLUMN returnHandled INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE TABLE IF NOT EXISTS focus_windows (profile TEXT NOT NULL, enabled INTEGER NOT NULL, startMinute INTEGER NOT NULL, endMinute INTEGER NOT NULL, PRIMARY KEY(profile))")
        db.execSQL("CREATE TABLE IF NOT EXISTS question_progress (profile TEXT NOT NULL, questionId TEXT NOT NULL, seen INTEGER NOT NULL, correct INTEGER NOT NULL, errors INTEGER NOT NULL, streak INTEGER NOT NULL, due TEXT, lastAnswered INTEGER NOT NULL, PRIMARY KEY(profile, questionId))")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE question_progress ADD COLUMN declaredSeen INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE question_progress ADD COLUMN declaredCorrect INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE attempts ADD COLUMN source TEXT NOT NULL DEFAULT 'LEGACY'")
        db.execSQL("ALTER TABLE attempts ADD COLUMN sourceId TEXT")
        db.execSQL("ALTER TABLE attempts ADD COLUMN evaluation TEXT NOT NULL DEFAULT 'VERIFIED'")
        db.execSQL("ALTER TABLE attempts ADD COLUMN itemsJson TEXT")
        db.execSQL("ALTER TABLE attempts ADD COLUMN typedAnswers TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("CREATE TABLE IF NOT EXISTS decks (id TEXT NOT NULL, profile TEXT NOT NULL, name TEXT NOT NULL, evaluation TEXT NOT NULL, importedAt INTEGER NOT NULL, sourceKey TEXT NOT NULL, cardCount INTEGER NOT NULL, verifiedCount INTEGER NOT NULL, PRIMARY KEY(id))")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_decks_profile ON decks(profile)")
        db.execSQL("CREATE TABLE IF NOT EXISTS imported_cards (deckId TEXT NOT NULL, id TEXT NOT NULL, itemJson TEXT NOT NULL, verified INTEGER NOT NULL, customAnswers TEXT, PRIMARY KEY(deckId, id))")
        db.execSQL("CREATE TABLE IF NOT EXISTS course_state (profile TEXT NOT NULL, level TEXT NOT NULL, PRIMARY KEY(profile))")
        db.execSQL("CREATE TABLE IF NOT EXISTS lesson_completions (profile TEXT NOT NULL, lessonId TEXT NOT NULL, completedAt INTEGER NOT NULL, PRIMARY KEY(profile, lessonId))")
    }
}

/** Existing installations have already met the product; their setup and data stay intact. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE settings ADD COLUMN displayName TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE settings ADD COLUMN avatar TEXT NOT NULL DEFAULT 'wave'")
        db.execSQL("ALTER TABLE settings ADD COLUMN goal TEXT NOT NULL DEFAULT 'DAILY'")
        db.execSQL("ALTER TABLE settings ADD COLUMN reduceMotion INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE settings ADD COLUMN offerListening INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE settings ADD COLUMN offerSpeaking INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE settings ADD COLUMN onboardingCompleted INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE attempts ADD COLUMN bonusReason TEXT")
        db.execSQL("ALTER TABLE attempts ADD COLUMN returnMessage TEXT")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE settings ADD COLUMN themeMode TEXT NOT NULL DEFAULT 'SYSTEM'")
        db.execSQL("ALTER TABLE settings ADD COLUMN soundEffects INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE attempts ADD COLUMN countForBalance INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE attempts ADD COLUMN speakingAllowed INTEGER NOT NULL DEFAULT 1")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE settings ADD COLUMN studyLanguage TEXT NOT NULL DEFAULT 'en'")
        db.execSQL("ALTER TABLE attempts ADD COLUMN language TEXT DEFAULT NULL")
        db.execSQL("UPDATE attempts SET language = 'en' WHERE source IN ('LEGACY','LESSON','REVIEW')")
        db.execSQL("CREATE TABLE course_state_new (profile TEXT NOT NULL, level TEXT NOT NULL, language TEXT NOT NULL DEFAULT 'en', PRIMARY KEY(profile,language))")
        db.execSQL("INSERT INTO course_state_new(profile,level,language) SELECT profile,level,'en' FROM course_state")
        db.execSQL("DROP TABLE course_state")
        db.execSQL("ALTER TABLE course_state_new RENAME TO course_state")
        db.execSQL("CREATE TABLE IF NOT EXISTS application_records (id TEXT NOT NULL, profile TEXT NOT NULL, taskId TEXT NOT NULL, language TEXT NOT NULL, taskJson TEXT NOT NULL, response TEXT NOT NULL, modality TEXT NOT NULL, ratingsJson TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, completedAt INTEGER, PRIMARY KEY(id))")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_application_records_profile ON application_records(profile)")
    }
}

// Historical snapshots remain untouched; only their course ownership is added.
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE settings ADD COLUMN englishCourse TEXT NOT NULL DEFAULT 'english-cefr-1'")
        db.execSQL("ALTER TABLE attempts ADD COLUMN courseId TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE attempts ADD COLUMN helpedItemIds TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("UPDATE attempts SET courseId = CASE language WHEN 'es' THEN 'spanish-cefr-1' WHEN 'en' THEN 'english-legacy' END WHERE source IN ('LEGACY','LESSON','REVIEW')")
        db.execSQL("CREATE TABLE course_state_new (profile TEXT NOT NULL, level TEXT NOT NULL, language TEXT NOT NULL DEFAULT 'en', courseId TEXT NOT NULL DEFAULT 'english-cefr-1', PRIMARY KEY(profile,courseId))")
        db.execSQL("INSERT INTO course_state_new SELECT profile,level,language,CASE language WHEN 'es' THEN 'spanish-cefr-1' ELSE 'english-legacy' END FROM course_state")
        db.execSQL("INSERT INTO course_state_new SELECT profile,level,'en','english-cefr-1' FROM course_state WHERE language='en'")
        db.execSQL("DROP TABLE course_state")
        db.execSQL("ALTER TABLE course_state_new RENAME TO course_state")
        db.execSQL("ALTER TABLE application_records ADD COLUMN courseId TEXT NOT NULL DEFAULT 'spanish-cefr-1'")
    }
}
