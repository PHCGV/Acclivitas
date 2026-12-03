package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.io.File
import org.json.JSONObject
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34], application=android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasMigrationTest {
    @Test fun `v4 preferences and frozen session conditions survive upgrade to v8`()=runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val name="acclivitas-upgrade-v4.db"
        context.deleteDatabase(name)
        val schema=JSONObject(File("schemas/br.com.pausa.data.PausaDatabase/4.json").readText()).getJSONObject("database")
        val old=FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object:SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db:SupportSQLiteDatabase) {
                    val entities=schema.getJSONArray("entities")
                    for(i in 0 until entities.length()) {
                        val entity=entities.getJSONObject(i);val table=entity.getString("tableName")
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}",table))
                        val indices=entity.optJSONArray("indices") ?: org.json.JSONArray()
                        for(j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
                    }
                }
                override fun onUpgrade(db:SupportSQLiteDatabase,oldVersion:Int,newVersion:Int)=error("Unexpected upgrade")
            }).build())
        old.writableDatabase.apply {
            execSQL("INSERT INTO settings (id,profile,disclosureAccepted,displayName,avatar,goal,reduceMotion,offerListening,offerSpeaking,onboardingCompleted) VALUES (1,'NORMAL',1,'Ana','think','UNIT_WEEK',1,0,1,1)")
            execSQL("INSERT INTO attempts (id,profile,generation,questionIds,answers,rewardEligible,createdAt,grantedMs,source,itemsJson,typedAnswers) VALUES ('practice','NORMAL','generation','[\"course:old\"]','[]',0,1000,0,'LESSON','[]','[]')")
        }
        old.close()
        val db=Room.databaseBuilder(context,PausaDatabase::class.java,name).addMigrations(MIGRATION_4_5,MIGRATION_5_6,MIGRATION_6_7).build()
        try {
            val settings=db.dao().settings()!!
            assertEquals("Ana",settings.displayName);assertEquals("think",settings.avatar)
            assertTrue(settings.reduceMotion);assertFalse(settings.offerListening)
            assertEquals("SYSTEM",settings.themeMode);assertTrue(settings.soundEffects)
            val attempt=db.dao().attempt("practice")!!
            assertFalse(attempt.rewardEligible);assertEquals("[]",attempt.itemsJson)
            assertEquals(8,db.openHelper.writableDatabase.version)
        } finally {db.close();context.deleteDatabase(name)}
    }
    @Test fun `database includes persistent local identity and presentation preferences`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PausaDatabase::class.java).build()
        try {
            val sql=db.openHelper.writableDatabase
            assertEquals(8,sql.version)
            val columns=sql.query("PRAGMA table_info(settings)").use { cursor ->
                buildSet { while(cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name"))) }
            }
            assertTrue(columns.containsAll(listOf("displayName","avatar","goal","reduceMotion","offerListening","offerSpeaking","onboardingCompleted")))
        } finally {db.close()}
    }
    @Test fun `v3 upgrade preserves balances focus decks snapshots accepted variants and return handling`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val name="acclivitas-upgrade-v3.db"
        context.deleteDatabase(name)
        val schema=JSONObject(File("schemas/br.com.pausa.data.PausaDatabase/3.json").readText()).getJSONObject("database")
        val old=FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object: SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db:SupportSQLiteDatabase) {
                    val entities=schema.getJSONArray("entities")
                    for(i in 0 until entities.length()) {
                        val entity=entities.getJSONObject(i);val table=entity.getString("tableName")
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}",table))
                        val indices=entity.optJSONArray("indices") ?: org.json.JSONArray()
                        for(j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
                    }
                }
                override fun onUpgrade(db:SupportSQLiteDatabase,oldVersion:Int,newVersion:Int)=error("Unexpected upgrade")
            }).build())
        old.writableDatabase.apply {
            execSQL("INSERT INTO settings VALUES (1,'DEMO',1,1)")
            execSQL("INSERT INTO budgets VALUES ('DEMO','2026-11-03','generation',60000,27000,33000,2,'[\"test.social\"]',1)")
            execSQL("INSERT INTO focus_windows VALUES ('DEMO',1,1380,420)")
            execSQL("INSERT INTO course_state VALUES ('DEMO','A2')")
            execSQL("INSERT INTO lesson_completions VALUES ('DEMO','a2-01:0',1000)")
            execSQL("INSERT INTO decks VALUES ('deck','DEMO','Meus cards','SELF',1000,'source',1,1)")
            execSQL("INSERT INTO imported_cards VALUES ('deck','card','[]',1,'[\"água\",\"a água\"]')")
            execSQL("INSERT INTO question_progress VALUES ('DEMO','word',8,6,2,2,'2026-11-06',1000,3,2)")
            execSQL("INSERT INTO attempts (id,profile,generation,questionIds,answers,rewardEligible,createdAt,completedAt,correct,grantedMs,originPackage,returnHandled,source,evaluation,itemsJson,typedAnswers) VALUES ('done','DEMO','generation','[\"word\"]','[1]',0,1000,2000,1,0,'test.social',1,'DECK','SELF','[]','[]')")
        }
        old.close()
        val db=Room.databaseBuilder(context,PausaDatabase::class.java,name).addMigrations(MIGRATION_1_2,MIGRATION_2_3,MIGRATION_3_4,MIGRATION_4_5,MIGRATION_5_6,MIGRATION_6_7).build()
        try {
            val bank=QuestionBank.load(context)
            val repo=StudyRepository(db,bank,course=CourseBank.load(context,bank));repo.initialize()
            val state=repo.snapshot.value!!
            assertEquals(27000L,state.current.remainingMs);assertEquals(2,state.current.rewardCount)
            assertEquals(listOf("test.social"),state.current.selectedPackages);assertFalse(state.current.active)
            assertEquals(1380,state.focus.startMinute);assertTrue(state.focus.enabled)
            assertEquals("A2",state.courseState.level);assertEquals("a2-01:0",state.completions.single().lessonId)
            assertEquals("Meus cards",state.decks.single().name)
            assertEquals("[\"água\",\"a água\"]",db.dao().cards("deck").single().customAnswers)
            assertEquals(3,state.progress.single().declaredSeen)
            assertEquals("[]",state.attempts.single().itemsJson);assertTrue(state.attempts.single().returnHandled)
            assertNull(repo.claimReturn("done").packageName)
            assertTrue(state.settings.onboardingCompleted);assertEquals("",state.settings.displayName)
            assertTrue(state.settings.offerListening);assertFalse(state.settings.reduceMotion)
        } finally {db.close();context.deleteDatabase(name)}
    }

}
