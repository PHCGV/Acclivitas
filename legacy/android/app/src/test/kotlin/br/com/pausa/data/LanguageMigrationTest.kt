package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.StudySource
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],application=android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class LanguageMigrationTest {
    @Test fun `real v5 data upgrades and resumes an English snapshot while Spanish starts independently`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val name="languages-v5-v6.db";context.deleteDatabase(name)
        val schema=JSONObject(File("schemas/br.com.pausa.data.PausaDatabase/5.json").readText()).getJSONObject("database")
        val bank=QuestionBank.load(context);val course=CourseBank.load(context,bank)
        val lesson=course.lessons("A2").first()
        val frozen=JSONArray(StudyCodec.items(lesson.items)).apply {
            for(i in 0 until length()) listOf("language","locale","context","objective","curriculumVersion","sourceRefs","courseId","helpPt","comprehension").forEach {getJSONObject(i).remove(it)}
        }.toString()
        val old=FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object:SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db:SupportSQLiteDatabase) {
                    val entities=schema.getJSONArray("entities")
                    for(i in 0 until entities.length()) {
                        val entity=entities.getJSONObject(i);val table=entity.getString("tableName")
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}",table))
                        val indices=entity.optJSONArray("indices") ?: JSONArray()
                        for(j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
                    }
                }
                override fun onUpgrade(db:SupportSQLiteDatabase,oldVersion:Int,newVersion:Int)=error("Unexpected upgrade")
            }).build())
        old.writableDatabase.apply {
            execSQL("INSERT INTO settings (id,profile,disclosureAccepted,progressBackfilled,displayName) VALUES (1,'DEMO',0,1,'Ana')")
            execSQL("INSERT INTO budgets VALUES ('DEMO','2026-11-05','old-generation',60000,27000,33000,2,'[\"test.social\"]',1)")
            execSQL("INSERT INTO course_state VALUES ('DEMO','A2')")
            execSQL("INSERT INTO lesson_completions VALUES ('DEMO','a1-01:0',1000)")
            execSQL("INSERT INTO attempts (id,profile,generation,questionIds,answers,rewardEligible,createdAt,grantedMs,source,sourceId,itemsJson,countForBalance) VALUES ('pending','DEMO','old-generation',?,'[]',0,1000,0,'LESSON',?,?,0)",
                arrayOf(JSONArray(lesson.items.map {it.id}).toString(),lesson.id,frozen))
            execSQL("INSERT INTO attempts (id,profile,generation,questionIds,answers,rewardEligible,createdAt,grantedMs,source,sourceId,itemsJson) VALUES ('deck','DEMO','old-generation','[]','[]',0,1000,0,'DECK','my-deck','[]')")
        }
        old.close()
        val db=Room.databaseBuilder(context,PausaDatabase::class.java,name).addMigrations(MIGRATION_5_6,MIGRATION_6_7).build()
        try {
            val repo=StudyRepository(db,bank,{"2026-11-05"},course=course);repo.initialize()
            val state=repo.snapshot.value!!
            assertEquals("Ana",state.settings.displayName)
            assertEquals("en",state.language);assertEquals("A2",state.courseState.level)
            assertEquals(27000L,state.current.remainingMs);assertEquals(2,state.current.rewardCount)
            assertEquals(frozen,db.dao().attempt("pending")!!.itemsJson)
            assertNull(db.dao().attempt("deck")!!.language)
            assertEquals("pending",repo.startStudy(StudySource.Lesson(lesson.id),countForBalance=false).id)
            repo.setCourseLanguage("es")
            assertEquals("A1",repo.snapshot.value!!.courseState.level)
            assertEquals(1,repo.snapshot.value!!.completions.size)
            repo.setCourseLevel("B2");repo.setCourseLanguage("en")
            assertEquals("A2",repo.snapshot.value!!.courseState.level)
        } finally {db.close();context.deleteDatabase(name)}
    }
}
