package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.*
import br.com.pausa.core.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.*
import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*

class LearningEvidenceRepositoryTest {
    private class Clock : StudyClock {
        var day = LocalDate(2026,12,1)
        var tick = 10_000L
        override fun today() = day
        override fun nowMillis() = ++tick
        override fun localNow() = LocalDateTime(day,LocalTime(12,0))
    }
    private fun catalog() = PackagedCurriculumCatalog { Files.readString(Path.of("src/commonMain/composeResources/files/curriculum").resolve(it)) }
    private suspend fun <T> withRepo(block: suspend (RoomStudyRepository,AcclivitasDatabase,Clock,String) -> T): T {
        val folder = Files.createTempDirectory("learning-evidence-")
        val path = folder.resolve("test.db").toString()
        val db = createAcclivitasDatabaseBuilder(path).build()
        val clock = Clock()
        try { val repo=RoomStudyRepository(db,catalog(),clock);repo.initialize();return block(repo,db,clock,path) }
        finally { db.close();folder.toFile().deleteRecursively() }
    }
    private suspend fun prepare(repo: RoomStudyRepository) {
        for(target in listOf(GuidedTarget.Foundation("en"),GuidedTarget.Lesson("en-a1-01:0"))) {
            var state=repo.guidedLearning!!.load(Profile.DEMO,target)
            while(!state.complete) {
                val e=state.plan.entries[state.nextIndex]
                state=repo.guidedLearning!!.advance(Profile.DEMO,target,e.id,e.question?.let{it.options.indexOf(it.answer)},"Prática").state
            }
        }
    }
    @Test fun sessionConsultationIsFrozenIdempotentAndDoesNotChangeDraftScoreOrBalance() = runTest {
        withRepo { repo,db,_,_ ->
            prepare(repo)
            val session=repo.startStudy(StartStudy(StudySource.Lesson("en-a1-01:0")))
            val item=session.currentItem!!
            val hint=item.lexicalHints.first { it.surface=="Hello" }
            repo.saveDraft(session.id,item.id,StudyAnswer.Choice(1))
            val before=repo.refresh()
            repeat(2) { assertEquals("Olá",repo.learningEvidence.sessionHelp(session.id,item.id,LearningHelp.WORD,hint.id)) }
            assertEquals(1,db.dao().learningHelp(session.id,item.id).size)
            assertEquals("2026-12-02",repo.learningEvidence.summaries().first {it.skillId=="en-greeting"}.due)
            assertEquals("ASSISTED",repo.learningEvidence.sessionAssistance(session.id,item.id))
            val after=repo.refresh()
            assertEquals(before.budget,after.budget)
            assertEquals(before.activeSession!!.currentDraft,after.activeSession!!.currentDraft)
            assertEquals(0,after.activeSession!!.answers.size)
            repo.submitAnswer(session.id,item.id,StudyAnswer.Choice(item.correctIndex))
            val next=repo.state.value!!.activeSession!!.currentItem!!
            repo.submitAnswer(session.id,next.id,StudyAnswer.Choice(next.correctIndex))
            assertEquals("INDEPENDENT",repo.learningEvidence.sessionAssistance(session.id,next.id))
            repo.learningEvidence.sessionHelp(session.id,next.id,LearningHelp.EXPLANATION)
            assertEquals("INDEPENDENT",repo.learningEvidence.sessionAssistance(session.id,next.id))
            assertEquals("AFTER",db.dao().learningHelp(session.id,next.id).single().timing)
            repo.changeProfile(Profile.NORMAL)
            assertFailsWith<IllegalStateException>{repo.learningEvidence.sessionHelp(session.id,item.id,LearningHelp.WORD,hint.id)}
        }
    }
    @Test fun newVariantAfterHelpHasItsOwnEvidenceAndReviewDatesWithoutAnyReward() = runTest {
        withRepo { repo,_,clock,_ ->
            val before=repo.refresh()
            val learning=repo.learningEvidence
            val first=learning.begin("en-meeting")
            learning.practiceHelp(first.id,LearningHelp.EXPLANATION)
            val assisted=learning.answer(first.id,first.item.correctIndex)
            assertTrue(assisted.assisted);assertEquals("2026-12-02",assisted.due)
            assertEquals(assisted,learning.answer(first.id,0))
            val next=learning.begin("en-meeting")
            assertNotEquals(first.item.id,next.item.id)
            val independent=learning.answer(next.id,next.item.correctIndex)
            assertFalse(independent.assisted)
            val third=learning.begin("en-meeting")
            val secondIndependent=learning.answer(third.id,third.item.correctIndex)
            assertEquals("2026-12-04",secondIndependent.due)
            learning.practiceHelp(third.id,LearningHelp.EXPLANATION)
            assertFalse(learning.answer(third.id,third.item.correctIndex).assisted)
            clock.day=LocalDate(2026,12,4)
            val fourth=learning.begin("en-meeting",PracticeMode.REVIEW)
            val fourthResult=learning.answer(fourth.id,fourth.item.correctIndex)
            assertEquals("2026-12-11",fourthResult.due)
            val summary=learning.summaries().first {it.skillId=="en-meeting"}
            assertEquals(4,summary.offered);assertEquals(2,summary.independentCorrect);assertEquals(1,summary.reviewCorrect);assertEquals(1,summary.assisted)
            val after=repo.refresh()
            assertEquals(before.budget,after.budget);assertTrue(after.bonusGrants.isEmpty());assertTrue(after.sessions.isEmpty())
        }
    }
    @Test fun pendingPracticeSurvivesReopenAndReservedAttemptRejectsHelp() = runTest {
        withRepo { repo,db,clock,path ->
            val attempt=repo.learningEvidence.begin("en-greeting")
            val reopened=RoomStudyRepository(db,catalog(),clock)
            reopened.initialize()
            assertEquals(attempt,reopened.learningEvidence.begin("en-greeting"))
            val reserved=repo.learningEvidence.begin("en-greeting",PracticeMode.RESERVED)
            assertFailsWith<IllegalStateException>{repo.learningEvidence.practiceHelp(reserved.id,LearningHelp.EXPLANATION)}
            assertFalse(repo.learningEvidence.answer(reserved.id,reserved.item.correctIndex).assisted)
            repo.selectLearning("it","A1")
            assertFailsWith<IllegalStateException>{repo.learningEvidence.answer(attempt.id,0)}
            assertEquals(listOf("it-farewell"),repo.learningEvidence.available().map{it.plan.id})
        }
    }
    @Test fun assistanceAndSelectedChoiceSurviveClosingAndOpeningTheDatabase() = runTest {
        val folder=Files.createTempDirectory("learning-reopen-");val path=folder.resolve("test.db").toString()
        var db=createAcclivitasDatabaseBuilder(path).build()
        val clock=Clock()
        try {
            val repo=RoomStudyRepository(db,catalog(),clock);repo.initialize()
            val a=repo.learningEvidence.begin("en-greeting")
            repo.learningEvidence.saveChoice(a.id,1)
            repo.learningEvidence.practiceHelp(a.id,LearningHelp.EXPLANATION)
            db.close()
            db=createAcclivitasDatabaseBuilder(path).build()
            val reopened=RoomStudyRepository(db,catalog(),clock);reopened.initialize()
            val restored=reopened.learningEvidence.resume(a.id)
            assertEquals(1,restored.choice);assertTrue(restored.assisted)
            assertEquals(a.item,restored.item)
            assertTrue(reopened.learningEvidence.answer(a.id,a.item.correctIndex).assisted)
            assertTrue(reopened.refresh().bonusGrants.isEmpty())
        } finally {db.close();folder.toFile().deleteRecursively()}
    }

    @Test fun concurrentConsultAndAnswerAlwaysLeaveAConsistentBeforeOrAfterRecord() = runTest {
        withRepo { repo,db,_,_ ->
            val a=repo.learningEvidence.begin("en-meeting")
            coroutineScope {
                val help=async {repo.learningEvidence.practiceHelp(a.id,LearningHelp.EXPLANATION)}
                val answer=async {repo.learningEvidence.answer(a.id,a.item.correctIndex)}
                help.await();answer.await()
            }
            val event=db.dao().learningHelp(a.id,a.item.id).single()
            val saved=db.dao().skillAttempt(a.id)!!
            assertEquals(event.timing=="BEFORE",saved.assisted)
        }
    }
    @Test fun migrationFromV5PreservesHistoricalSessionsAsUnknown() = runTest {
        val folder=Files.createTempDirectory("learning-v5-");val path=folder.resolve("v5.db").toString()
        val schema=Json.parseToJsonElement(Files.readString(Path.of("schemas/br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase/5.json"))).jsonObject["database"]!!.jsonObject
        val conn=androidx.sqlite.driver.bundled.BundledSQLiteDriver().open(path)
        fun sql(text:String){conn.prepare(text).use {it.step()}}
        try {
            for(e in schema["entities"]!!.jsonArray){val entity=e.jsonObject;val table=entity["tableName"]!!.jsonPrimitive.content
                sql(entity["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}",table))
                for(index in (entity["indices"]?.jsonArray ?: JsonArray(emptyList()))) sql(index.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}",table))}
            schema["setupQueries"]!!.jsonArray.forEach {sql(it.jsonPrimitive.content)}
            sql("INSERT INTO study_sessions (id,profile,generation,sourceKind,itemsSnapshotJson,itemCount,evaluationMode,countForBalance,rewardEligible,createdAtMs,grantedMs,feedbackAcknowledgedCount,returnHandled,returnAuthorized) VALUES ('old','DEMO','old','LESSON','[]',0,'VERIFIED',0,0,1,0,0,0,0)")
            sql("PRAGMA user_version = 5")
        } finally {conn.close()}
        val db=createAcclivitasDatabaseBuilder(path).build()
        try {val repo=RoomStudyRepository(db,catalog(),Clock());val snapshot=repo.initialize()
            assertFalse(snapshot.sessions.single{it.id=="old"}.assistanceTracked)
            assertEquals("UNKNOWN",repo.learningEvidence.sessionAssistance("old","unused"))
            assertNotNull(repo.learningEvidence.begin("en-greeting"))
        } finally {db.close();folder.toFile().deleteRecursively()}
    }
}
