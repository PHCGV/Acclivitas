package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.*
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
class EnglishMigrationTest {
    @Test fun `v6 migration preserves snapshots both modes and Spanish selection while seeding an empty new English track`() = runBlocking {
        for(selected in listOf("en","es")) {
            val context=ApplicationProvider.getApplicationContext<Context>()
            val name="english-v6-$selected.db";context.deleteDatabase(name)
            val schema=JSONObject(File("schemas/br.com.pausa.data.PausaDatabase/6.json").readText()).getJSONObject("database")
            val old=FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
                .callback(object:SupportSQLiteOpenHelper.Callback(6) {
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
            val frozen="[ { \"old snapshot\" : true } ]"
            old.writableDatabase.apply {
                execSQL("INSERT INTO settings (id,profile,disclosureAccepted,progressBackfilled,studyLanguage) VALUES (1,'DEMO',0,1,?)",arrayOf(selected))
                execSQL("INSERT INTO budgets VALUES ('DEMO','2026-11-05','generation',60000,27000,33000,2,'[]',0)")
                execSQL("INSERT INTO course_state VALUES ('DEMO','A2','en'),('NORMAL','A1','en'),('DEMO','B2','es')")
                execSQL("INSERT INTO lesson_completions VALUES ('DEMO','a1-01:0',1000),('DEMO','es-a1-01:0',1001)")
                for((id,lang,source) in listOf(Triple("old","en","LESSON"),Triple("spanish","es","REVIEW"),Triple("deck",null,"DECK"))) {
                    execSQL("INSERT INTO attempts (id,profile,generation,questionIds,answers,rewardEligible,createdAt,grantedMs,source,itemsJson,language) VALUES (?,'DEMO','generation','[]','[]',0,1000,0,?,?,?)",arrayOf(id,source,frozen,lang))
                }
                execSQL("INSERT INTO application_records VALUES ('production','DEMO','es-a1-01:application','es',?,'respuesta','TEXT','[2,1,2,1]',1000,1001,NULL)",arrayOf(frozen))
            }
            old.close()
            val db=Room.databaseBuilder(context,PausaDatabase::class.java,name).addMigrations(MIGRATION_6_7).build()
            try {
                val repo=StudyRepository(db,QuestionBank.load(context),{"2026-11-05"});repo.initialize()
                assertEquals(selected,repo.snapshot.value!!.language)
                assertEquals(StudyCourse.ENGLISH.id,repo.snapshot.value!!.settings.englishCourse)
                assertEquals("A2",db.dao().courseState("DEMO",StudyCourse.ENGLISH.id)!!.level)
                assertEquals("A2",db.dao().courseState("DEMO",StudyCourse.ENGLISH_LEGACY.id)!!.level)
                assertEquals("A1",db.dao().courseState("NORMAL",StudyCourse.ENGLISH.id)!!.level)
                assertEquals("B2",db.dao().courseState("DEMO",StudyCourse.SPANISH.id)!!.level)
                assertEquals(27000L,repo.snapshot.value!!.current.remainingMs)
                assertEquals(2,repo.snapshot.value!!.current.rewardCount)
                assertEquals(2,repo.snapshot.value!!.completions.size)
                assertTrue(repo.snapshot.value!!.completions.none {it.lessonId.startsWith("en-")})
                assertEquals(StudyCourse.ENGLISH_LEGACY.id,db.dao().attempt("old")!!.courseId)
                assertEquals(StudyCourse.SPANISH.id,db.dao().attempt("spanish")!!.courseId)
                assertNull(db.dao().attempt("deck")!!.courseId)
                for(id in listOf("old","spanish","deck")) assertEquals(frozen,db.dao().attempt(id)!!.itemsJson)
                assertEquals(frozen,db.dao().application("production")!!.taskJson)
                assertEquals(StudyCourse.SPANISH.id,db.dao().application("production")!!.courseId)
            } finally {db.close();context.deleteDatabase(name)}
        }
    }
}
