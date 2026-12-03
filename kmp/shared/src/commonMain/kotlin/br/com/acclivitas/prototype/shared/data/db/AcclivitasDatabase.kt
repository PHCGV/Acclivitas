package br.com.acclivitas.prototype.shared.data.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import br.com.pausa.core.monitor.MonitorBackendKind

const val PROTOTYPE_DATABASE_NAME = "acclivitas-prototype.db"
const val PROTOTYPE_NATIVE_DATABASE_NAME = "acclivitas-native-prototype.db"

fun databaseNameForBackend(backend: MonitorBackendKind): String = when (backend) {
    MonitorBackendKind.SIMULATED -> PROTOTYPE_DATABASE_NAME
    MonitorBackendKind.ANDROID_ACCESSIBILITY,
    MonitorBackendKind.APPLE_SCREEN_TIME,
    -> PROTOTYPE_NATIVE_DATABASE_NAME
}

private fun executeStatements(connection: SQLiteConnection, statements: List<String>) {
    statements.forEach { sql ->
        val statement = connection.prepare(sql)
        try {
            statement.step()
        } finally {
            statement.close()
        }
    }
}

val ACCLIVITAS_MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        executeStatements(
            connection,
            listOf(
                "CREATE TABLE IF NOT EXISTS `session_drafts` (" +
                    "`sessionId` TEXT NOT NULL, " +
                    "`itemId` TEXT NOT NULL, " +
                    "`answerKind` TEXT NOT NULL, " +
                    "`choiceIndex` INTEGER, " +
                    "`textValue` TEXT, " +
                    "`updatedAtMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`sessionId`, `itemId`), " +
                    "FOREIGN KEY(`sessionId`) REFERENCES `study_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                    ")",
            ),
        )
    }
}

val ACCLIVITAS_MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        executeStatements(
            connection,
            listOf(
                "CREATE TABLE IF NOT EXISTS `native_policies` (" +
                    "`backend` TEXT NOT NULL, " +
                    "`active` INTEGER NOT NULL, " +
                    "`policyRevision` INTEGER NOT NULL, " +
                    "`selectedAppsJson` TEXT NOT NULL, " +
                    "`opaqueSelectionCount` INTEGER NOT NULL, " +
                    "`opaqueSelectionRef` TEXT, " +
                    "`updatedAtMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`backend`)" +
                    ")",
                "CREATE TABLE IF NOT EXISTS `observer_cursors` (" +
                    "`backend` TEXT NOT NULL, " +
                    "`nextEpoch` INTEGER NOT NULL, " +
                    "`observerEpoch` INTEGER NOT NULL, " +
                    "`connectedAtMonotonicMs` INTEGER NOT NULL, " +
                    "`lastSequence` INTEGER NOT NULL, " +
                    "`lastEndMonotonicMs` INTEGER NOT NULL, " +
                    "`activeProfile` TEXT, " +
                    "`budgetGeneration` TEXT, " +
                    "`policyRevision` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`backend`)" +
                    ")",
                "CREATE TABLE IF NOT EXISTS `apple_threshold_cursors` (" +
                    "`monitorId` TEXT NOT NULL, " +
                    "`period` TEXT NOT NULL, " +
                    "`budgetGeneration` TEXT NOT NULL, " +
                    "`policyRevision` INTEGER NOT NULL, " +
                    "`appliedCumulativeMs` INTEGER NOT NULL, " +
                    "`appliedEventIdsJson` TEXT NOT NULL, " +
                    "PRIMARY KEY(`monitorId`)" +
                    ")",
                "CREATE TABLE IF NOT EXISTS `return_permits` (" +
                    "`permitId` TEXT NOT NULL, " +
                    "`sessionId` TEXT NOT NULL, " +
                    "`backend` TEXT NOT NULL, " +
                    "`originId` TEXT NOT NULL, " +
                    "`profile` TEXT NOT NULL, " +
                    "`budgetGeneration` TEXT NOT NULL, " +
                    "`policyRevision` INTEGER NOT NULL, " +
                    "`issuedAtMs` INTEGER NOT NULL, " +
                    "`expiresAtMs` INTEGER NOT NULL, " +
                    "`consumedAtMs` INTEGER, " +
                    "`launchStatus` TEXT NOT NULL, " +
                    "`launchMessage` TEXT, " +
                    "PRIMARY KEY(`permitId`), " +
                    "FOREIGN KEY(`sessionId`) REFERENCES `study_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                    ")",
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_return_permits_sessionId` ON `return_permits` (`sessionId`)",
                "CREATE INDEX IF NOT EXISTS `index_return_permits_issuedAtMs` ON `return_permits` (`issuedAtMs`)",
            ),
        )
    }
}

val ACCLIVITAS_MIGRATION_3_4: Migration = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        executeStatements(connection, listOf(
            "ALTER TABLE `study_sessions` ADD COLUMN `preparationJson` TEXT",
            "ALTER TABLE `settings` ADD COLUMN `learningLanguage` TEXT NOT NULL DEFAULT 'en'",
            "ALTER TABLE `settings` ADD COLUMN `learningLevel` TEXT NOT NULL DEFAULT 'A1'",
            "CREATE TABLE IF NOT EXISTS `guided_progress` (`profile` TEXT NOT NULL, `progressKey` TEXT NOT NULL, `nextIndex` INTEGER NOT NULL, `updatedAtMs` INTEGER NOT NULL, PRIMARY KEY(`profile`, `progressKey`))",
            "CREATE TABLE IF NOT EXISTS `guided_reflections` (`profile` TEXT NOT NULL, `progressKey` TEXT NOT NULL, `entryId` TEXT NOT NULL, `text` TEXT NOT NULL, `updatedAtMs` INTEGER NOT NULL, PRIMARY KEY(`profile`, `progressKey`, `entryId`))",
            "CREATE TABLE IF NOT EXISTS `curriculum_completions` (`profile` TEXT NOT NULL, `courseId` TEXT NOT NULL, `courseVersion` TEXT NOT NULL, `lessonId` TEXT NOT NULL, `completedAtMs` INTEGER NOT NULL, `sessionId` TEXT NOT NULL, PRIMARY KEY(`profile`, `courseId`, `courseVersion`, `lessonId`))",
        ))
    }
}

val ACCLIVITAS_MIGRATION_4_5: Migration = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        executeStatements(connection, listOf(
            "CREATE TABLE IF NOT EXISTS `local_decks` (`id` TEXT NOT NULL, `profile` TEXT NOT NULL, `name` TEXT NOT NULL, `sourceKey` TEXT NOT NULL, `mode` TEXT NOT NULL, `version` TEXT NOT NULL, `cardCount` INTEGER NOT NULL, `importedAtMs` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE INDEX IF NOT EXISTS `index_local_decks_profile` ON `local_decks` (`profile`)",
            "CREATE TABLE IF NOT EXISTS `local_deck_items` (`deckId` TEXT NOT NULL, `itemId` TEXT NOT NULL, `position` INTEGER NOT NULL, `itemJson` TEXT NOT NULL, PRIMARY KEY(`deckId`, `itemId`), FOREIGN KEY(`deckId`) REFERENCES `local_decks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_local_deck_items_deckId_position` ON `local_deck_items` (`deckId`, `position`)",
        ))
    }
}

val ACCLIVITAS_MIGRATION_5_6: Migration = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        executeStatements(connection, listOf(
            "ALTER TABLE `study_sessions` ADD COLUMN `assistanceTracked` INTEGER NOT NULL DEFAULT 0",
            "CREATE TABLE IF NOT EXISTS `learning_help` (`ownerId` TEXT NOT NULL, `itemId` TEXT NOT NULL, `kind` TEXT NOT NULL, `lexicalId` TEXT NOT NULL, `timing` TEXT NOT NULL, `profile` TEXT NOT NULL, `createdAtMs` INTEGER NOT NULL, `reviewDue` TEXT, PRIMARY KEY(`ownerId`, `itemId`, `kind`, `lexicalId`, `timing`))",
            "CREATE TABLE IF NOT EXISTS `skill_attempts` (`id` TEXT NOT NULL, `profile` TEXT NOT NULL, `language` TEXT NOT NULL, `courseId` TEXT NOT NULL, `courseVersion` TEXT NOT NULL, `skillId` TEXT NOT NULL, `planVersion` TEXT NOT NULL, `planJson` TEXT NOT NULL, `variantIndex` INTEGER NOT NULL, `mode` TEXT NOT NULL, `createdAtMs` INTEGER NOT NULL, `answeredAtMs` INTEGER, `choiceIndex` INTEGER, `correct` INTEGER, `assisted` INTEGER NOT NULL, `due` TEXT, PRIMARY KEY(`id`))",
        ))
    }
}

val ACCLIVITAS_MIGRATIONS: Array<Migration> = arrayOf(
    ACCLIVITAS_MIGRATION_1_2,
    ACCLIVITAS_MIGRATION_2_3,
    ACCLIVITAS_MIGRATION_3_4,
    ACCLIVITAS_MIGRATION_4_5,
    ACCLIVITAS_MIGRATION_5_6,
)

@Database(
    entities = [
        SettingsEntity::class,
        BudgetEntity::class,
        SessionEntity::class,
        AnswerEntity::class,
        BonusGrantEntity::class,
        QuestionProgressEntity::class,
        LessonCompletionEntity::class,
        ActiveSessionEntity::class,
        DraftEntity::class,
        NativePolicyEntity::class,
        ObserverCursorEntity::class,
        AppleThresholdCursorEntity::class,
        ReturnPermitEntity::class,
        GuidedProgressEntity::class,
        GuidedReflectionEntity::class,
        CurriculumCompletionEntity::class,
        LocalDeckEntity::class,
        LocalDeckItemEntity::class,
        LearningHelpEntity::class,
        SkillAttemptEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
@ConstructedBy(AcclivitasDatabaseConstructor::class)
abstract class AcclivitasDatabase : RoomDatabase() {
    abstract fun dao(): AcclivitasDao
}

// Room KSP generates the actual constructor per target (jvm, android, iosArm64, iosSimulatorArm64).
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object AcclivitasDatabaseConstructor : RoomDatabaseConstructor<AcclivitasDatabase> {
    override fun initialize(): AcclivitasDatabase
}
