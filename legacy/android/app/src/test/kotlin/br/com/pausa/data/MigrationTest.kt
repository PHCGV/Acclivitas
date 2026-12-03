package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class MigrationTest {
    @Test fun `real v1 schema migrates preserves data backfills all answers exactly once without rewards`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-stage2.db"
        context.deleteDatabase(name)
        val schema = JSONObject(File("schemas/br.com.pausa.data.PausaDatabase/1.json").readText()).getJSONObject("database")
        val legacy = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name).callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = schema.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val entity = entities.getJSONObject(i)
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                        val indices = entity.optJSONArray("indices") ?: org.json.JSONArray()
                        for (j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql")
                            .replace("\${TABLE_NAME}", entity.getString("tableName")))
                    }
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = error("Unexpected legacy upgrade")
            }).build())
        val bank = QuestionBank.load(context)
        val questions = bank.questions.take(5)
        val ids = org.json.JSONArray(questions.map { it.id }).toString()
        val answers = org.json.JSONArray(questions.map { it.answerIndex }).toString()
        val timestamp = LocalDateTime.parse("2026-11-03T09:30").atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        legacy.writableDatabase.apply {
            execSQL("INSERT INTO settings VALUES (1, 'DEMO', 1)")
            execSQL("INSERT INTO budgets VALUES ('DEMO', '2026-11-03', 'old-generation', 60000, 40000, 20000, 2, '[\"test.social\"]', 1)")
            for (i in 1..31) execSQL("INSERT INTO attempts VALUES (?, 'DEMO', 'old-generation', ?, ?, 1, ?, ?, 5, 30000)",
                arrayOf<Any>("old-$i", ids, answers, timestamp + i, timestamp + i))
            execSQL("INSERT INTO diagnostics VALUES (1, 'DEMO', ?, 'Evento preservado')", arrayOf(timestamp))
        }
        legacy.close()
        fun open() = Room.databaseBuilder(context, PausaDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,MIGRATION_4_5,MIGRATION_5_6,MIGRATION_6_7).build()
        var db = open()
        try {
            var repo = StudyRepository(db, bank, { "2026-11-03" }, { timestamp })
            repo.initialize()
            val state = repo.snapshot.value!!
            assertTrue(state.settings.disclosureAccepted)
            assertEquals(40_000L, state.current.remainingMs)
            assertEquals(20_000L, state.current.consumedMs)
            assertEquals(2, state.current.rewardCount)
            assertEquals("old-generation", state.current.generation)
            assertEquals(listOf("test.social"), state.current.selectedPackages)
            assertFalse(state.current.active)
            assertFalse(state.focus.enabled)
            assertEquals(31, state.attempts.size)
            assertEquals(155, state.progress.sumOf { it.seen })
            assertTrue(state.events.any { it.message == "Evento preservado" })
            assertTrue(state.attempts.all { it.grantedMs == 30_000L && it.originPackage == null })
            db.close()
            db = open()
            repo = StudyRepository(db, bank, { "2026-11-03" }, { timestamp })
            repo.initialize()
            assertEquals(155, repo.snapshot.value!!.progress.sumOf { it.seen })
            assertEquals(40_000L, repo.snapshot.value!!.current.remainingMs)
            assertEquals(2, repo.snapshot.value!!.current.rewardCount)
        } finally { db.close(); context.deleteDatabase(name) }
    }
    @Test fun `v2 migration preserves focus progress old attempts and balance without retroactive course completion`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val name="migration-v2-v3.db";context.deleteDatabase(name)
        val schema=JSONObject(File("schemas/br.com.pausa.data.PausaDatabase/2.json").readText()).getJSONObject("database")
        val old=FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object: SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities=schema.getJSONArray("entities")
                    for(i in 0 until entities.length()) {
                        val entity=entities.getJSONObject(i);val table=entity.getString("tableName")
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}",table))
                        val indices=entity.optJSONArray("indices") ?: org.json.JSONArray()
                        for(j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
                    }
                }
                override fun onUpgrade(db: SupportSQLiteDatabase,oldVersion: Int,newVersion: Int)=error("Unexpected upgrade")
            }).build())
        val bank=QuestionBank.load(context)
        val ids=org.json.JSONArray(bank.questions.take(5).map {it.id}).toString()
        val answers=org.json.JSONArray(bank.questions.take(5).map {it.answerIndex}).toString()
        old.writableDatabase.apply {
            execSQL("INSERT INTO settings VALUES (1,'DEMO',1,1)")
            execSQL("INSERT INTO budgets VALUES ('DEMO','2026-11-03','generation',60000,45000,45000,1,'[\"test.social\"]',1)")
            execSQL("INSERT INTO focus_windows VALUES ('DEMO',1,1380,420)")
            execSQL("INSERT INTO question_progress VALUES ('DEMO',?,8,6,2,2,'2026-11-06',1000)",arrayOf(bank.questions.first().id))
            execSQL("INSERT INTO attempts (id,profile,generation,questionIds,answers,rewardEligible,createdAt,completedAt,correct,grantedMs,originPackage,returnHandled) VALUES ('old','DEMO','generation',?,?,1,1000,2000,5,30000,'test.social',1)",arrayOf(ids,answers))
        }
        old.close()
        val db=Room.databaseBuilder(context,PausaDatabase::class.java,name).addMigrations(MIGRATION_1_2,MIGRATION_2_3,MIGRATION_3_4,MIGRATION_4_5,MIGRATION_5_6,MIGRATION_6_7).build()
        try {
            val repo=StudyRepository(db,bank,{"2026-11-03"},{3000},course=CourseBank.load(context,bank));repo.initialize()
            val state=repo.snapshot.value!!
            assertEquals(45000L,state.current.remainingMs);assertEquals(1,state.current.rewardCount)
            assertEquals(listOf("test.social"),state.current.selectedPackages);assertFalse(state.current.active)
            assertTrue(state.focus.enabled);assertEquals(1380,state.focus.startMinute);assertEquals(420,state.focus.endMinute)
            assertEquals(8,state.progress.single().seen);assertEquals(0,state.progress.single().declaredSeen)
            assertEquals("2026-11-06",state.progress.single().due)
            assertTrue(state.completions.isEmpty());assertTrue(state.decks.isEmpty())
            val attempt=state.attempts.single();assertEquals("LEGACY",attempt.source);assertNull(attempt.itemsJson)
            assertEquals("[]",attempt.typedAnswers);assertTrue(attempt.returnHandled);assertEquals("test.social",attempt.originPackage)
            assertNull(repo.claimReturn(attempt.id).packageName)
        } finally {db.close();context.deleteDatabase(name)}
    }

}
