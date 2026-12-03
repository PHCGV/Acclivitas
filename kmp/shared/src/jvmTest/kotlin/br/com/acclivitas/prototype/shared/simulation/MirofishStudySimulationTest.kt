package br.com.acclivitas.prototype.shared.simulation

import br.com.acclivitas.prototype.shared.data.*
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.acclivitas.prototype.shared.presentation.presentStudyQuestion
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*
import kotlin.time.Duration.Companion.minutes

/** Optional experiment. Replays production repositories, not a claim that every event was rendered by Compose. */
class MirofishStudySimulationTest {
    private val json = Json { encodeDefaults = true }
    private val root = Path.of("../..").toAbsolutePath().normalize()
    private val packageRoot = Path.of("src/commonMain/composeResources/files/curriculum")
    private val output = root.resolve("output/kmp-mirofish-a1-2026-12-01")
    private fun catalog(source: Path) = PackagedCurriculumCatalog { Files.readString(source.resolve(it)) }

    private fun simulate(language: String) = runTest(timeout = 5.minutes) {
        // Keep the potentially expensive experiment opt-in; normal suites still run the memory regression tests.
        if (System.getenv("ACCLIVITAS_RUN_MIROFISH") != "1") return@runTest
        val rounds = if (System.getenv("ACCLIVITAS_COMPARE_MIROFISH") == "1") listOf("paired-before", "paired-after")
            else listOf(System.getenv("ACCLIVITAS_SIMULATION_ROUND") ?: "baseline")
        for (round in rounds) {
        val source = if (round == "paired-before") output.resolve("catalog-before") else packageRoot
        val prompts = json.decodeFromString<List<FinalPrompt>>(Files.readString(output.resolve("exam/questions.json")))
            .filter { it.language == language }
        assertEquals(30, prompts.size)
        for (persona in listOf("sequential", "explorer", "interrupted")) {
            val learnerId = "$language-$persona"
            val folder = output.resolve("$round/$learnerId"); Files.createDirectories(folder)
            val temp = Files.createTempDirectory("mirofish-$learnerId-")
            val dbFile = temp.resolve("study.db").toString()
            var db = createAcclivitasDatabaseBuilder(dbFile).build()
            var memory = ClosedLessonMemory(language, learnerId)
            val events = Files.newBufferedWriter(folder.resolve("events.jsonl"))
            var sequence = 0
            fun event(kind: String, target: String, details: JsonElement = JsonNull): String {
                val id = "$learnerId:${++sequence}"
                events.write(buildJsonObject {
                    put("id", id); put("learner", learnerId); put("language", language); put("round", round)
                    put("type", kind); put("target", target); put("evidenceSurface", "production_repository_with_visible_content_projection")
                    put("details", details)
                }.toString()); events.newLine(); events.flush()
                return id
            }
            fun expose(unitId: String, surface: String, text: List<String>, examples: List<String> = emptyList()) {
                val id = event("exposure", unitId, buildJsonObject {
                    put("surface", surface); put("text", json.encodeToJsonElement(text)); put("examples", json.encodeToJsonElement(examples))
                })
                memory.observe(Exposure(id, language, unitId, surface, text, examples))
            }
            fun model(entry: GuidedEntry, unitId: String, surface: String = "model") {
                if (unitId.startsWith("foundation:") && language == "ko" && entry.writingStage in listOf("systems", "letters", "blocks")) {
                    expose(unitId, "writing_explorer_default", listOf("ㅎ + ㅏ → " + HangulSyllableComposer.compose("ㅎ", "ㅏ"), "A vogal fica à direita."))
                }
                expose(unitId, surface, listOf(entry.title, entry.note) + entry.vocabulary.map { it.joinToString(" · ") } + entry.examples.map { it.joinToString(" · ") } +
                    listOfNotNull(entry.readingAid.takeIf { !entry.readingAidCollapsed || persona == "explorer" }),
                    entry.examples.mapNotNull { it.firstOrNull() })
            }
            var completedLessons = 0
            var completedUnits = 0
            var assessmentAnswers = 0
            var assessmentCorrect = 0
            var abstentions = 0
            var blocked: String? = null
            var reopens = 0
            try {
                var repo = RoomStudyRepository(db, catalog(source)); repo.initialize(); repo.selectLearning(language, "A1")
                val initialBudget = repo.refresh().budget
                // A final exam before learning must not manufacture a known language from model pretraining.
                assertTrue(prompts.all { memory.finalAnswer(it).text == null })
                event("pre_learning_exam_control", language, JsonPrimitive("30 abstentions; no exposure"))
                suspend fun reopen(target: String) {
                    val before = repo.refresh()
                    val snapshot = memory.snapshot(); Files.writeString(folder.resolve("memory-checkpoint.json"), snapshot)
                    db.close(); db = createAcclivitasDatabaseBuilder(dbFile).build()
                    memory = ClosedLessonMemory.restore(Files.readString(folder.resolve("memory-checkpoint.json")))
                    assertEquals(snapshot, memory.snapshot())
                    repo = RoomStudyRepository(db, catalog(source)); repo.initialize()
                    val afterReopen = repo.refresh()
                    assertEquals(before.settings.learningLanguage, afterReopen.settings.learningLanguage)
                    assertEquals(before.activeSession, afterReopen.activeSession)
                    assertEquals(before.completions, afterReopen.completions)
                    assertEquals(before.budget, afterReopen.budget)
                    reopens++
                    event("reopen", target, JsonPrimitive("database and closed memory restored without changing progress"))
                }
                suspend fun guide(target: GuidedTarget, unitId: String): Boolean {
                    var state = repo.guidedLearning!!.load(Profile.DEMO, target)
                    while (!state.complete) {
                        val entry = state.plan.entries[state.nextIndex]
                        if (entry.phase == "guided") model(entry, unitId)
                        if (entry.question == null) {
                            val reflection = if (entry.productionPrompt != null) "Vou revisar as formas que recebi nesta etapa." else null
                            if (reflection != null) event("self_reflection", entry.id, JsonPrimitive(reflection))
                            state = repo.guidedLearning!!.advance(Profile.DEMO, target, entry.id, reflection = reflection).state
                            continue
                        }
                        val visible = VisibleQuestion(entry.id, language, unitId, entry.question.prompt, entry.question.options)
                        event("guided_question", entry.id, json.encodeToJsonElement(visible))
                        val rejected = mutableSetOf<Int>()
                        var advanced = false
                        var consulted = persona == "explorer"
                        if (consulted) model(entry, unitId, "explanation_menu")
                        for (attempt in 0..entry.question.options.size) {
                            var answer = memory.choose(visible, rejected)
                            if (answer.text == null && !consulted) {
                                // Exactly the explanation that the production menu exposes; no question.answer field.
                                model(entry, unitId, "explanation_menu"); consulted = true
                                answer = memory.choose(visible, rejected)
                            }
                            event("guided_answer", entry.id, json.encodeToJsonElement(answer))
                            val choice = answer.choiceIndex
                            if (choice == null) { abstentions++; blocked = "guided:$unitId:${entry.id}:${answer.reason}"; break }
                            val result = repo.guidedLearning!!.advance(Profile.DEMO, target, entry.id, choiceIndex = choice)
                            // The feedback is visible only after this actual repository answer.
                            expose(unitId, "guided_feedback", listOfNotNull(result.feedback))
                            event("guided_feedback", entry.id, buildJsonObject { put("correct", result.correct); put("nextIndex", result.state.nextIndex) })
                            if (result.correct == true) {
                                state = result.state; advanced = true
                                if (persona == "interrupted" && state.nextIndex % 4 == 0) {
                                    reopen(entry.id)
                                    assertEquals(state.nextIndex, repo.guidedLearning!!.load(Profile.DEMO, target).nextIndex)
                                }
                                break
                            }
                            rejected += choice
                        }
                        if (!advanced) return false
                    }
                    return true
                }
                if (guide(GuidedTarget.Foundation(language), "foundation:$language")) {
                    val course = (repo.catalog as CurriculumCatalog).courses.single { it.language == language }
                    unitLoop@ for (ref in course.units.filter { it.level == "A1" }) {
                        val unit = (repo.catalog as CurriculumCatalog).unit(ref.id)
                        for (lesson in unit.lessons) {
                            if (!guide(GuidedTarget.Lesson(lesson.id), unit.id)) break@unitLoop
                            var passed = false
                            for (attempt in 1..2) {
                                var session = repo.startStudy(StartStudy(StudySource.Lesson(lesson.id), false, useWrittenAlternatives = true))
                                for (item in session.items) {
                                    val presentation = presentStudyQuestion(item)
                                    // Hidden item.reference/accepted/correctIndex are not inputs to this boundary.
                                    val options = if (item.kind == ExerciseKind.CHOICE) item.options else presentation.bank
                                    val visible = VisibleQuestion(item.id, language, unit.id, item.prompt, options)
                                    event("assessment_question", item.id, json.encodeToJsonElement(visible))
                                    val answer = memory.choose(visible)
                                    if (answer.text == null && item.kind == ExerciseKind.CHOICE) {
                                        abstentions++; blocked = "assessment:${unit.id}:${item.id}:${answer.reason}"; break@unitLoop
                                    }
                                    if (answer.text == null) abstentions++
                                    event("assessment_answer", item.id, json.encodeToJsonElement(answer))
                                    val response = if (item.kind == ExerciseKind.CHOICE) StudyAnswer.Choice(answer.choiceIndex!!)
                                        else StudyAnswer.Text(answer.text ?: "Não aprendi")
                                    session = repo.submitAnswer(session.id, item.id, response)
                                    assessmentAnswers++; if (session.answers.last().correct) assessmentCorrect++
                                    event("assessment_feedback", item.id, buildJsonObject { put("correct", session.answers.last().correct) })
                                    // This reference really appears in the feedback after submission. Explanation is under demand.
                                    expose(unit.id, "assessment_feedback", listOf(item.reference) +
                                        if (persona == "explorer") listOf(item.explanation) else emptyList())
                                    session = repo.acknowledgeFeedback(session.id, item.id)
                                }
                                event("lesson_result", lesson.id, buildJsonObject {
                                    put("score", session.score); put("grantedMs", session.grantedMs); put("attempt", attempt)
                                })
                                if ((session.score ?: 0) >= 4) { passed = true; completedLessons++; break }
                            }
                            if (!passed) { blocked = "assessment_score_below_four:${lesson.id}"; break@unitLoop }
                        }
                        completedUnits++
                        if (persona == "interrupted") reopen(unit.id)
                    }
                }
                val after = repo.refresh()
                assertEquals(initialBudget, after.budget)
                assertTrue(after.bonusGrants.isEmpty())
                Files.writeString(folder.resolve("memory-final.json"), memory.snapshot())
                val examAnswers = prompts.map { q -> q to memory.finalAnswer(q) }
                // Freeze all responses BEFORE loading any evaluator-only answers/rubrics.
                Files.writeString(folder.resolve("exam-responses.json"), buildJsonArray {
                    examAnswers.forEach { (q,a) -> add(buildJsonObject { put("question", q.id); put("answer", json.encodeToJsonElement(a)) }) }
                }.toString())
                val rubrics = Json.parseToJsonElement(Files.readString(output.resolve("exam/evaluator-only.json"))).jsonArray
                    .associateBy { it.jsonObject.getValue("id").jsonPrimitive.content }
                var examCorrect = 0
                var examAbstentions = 0
                val graded = buildJsonArray {
                    examAnswers.forEach { (q,answer) ->
                        val allowed = rubrics.getValue(q.id).jsonObject.getValue("allowedModels").jsonArray.map { it.jsonPrimitive.content }.toSet()
                        val lines = answer.text?.lines().orEmpty()
                        val correct = lines.distinct().size >= q.requestedModels && lines.all { it in allowed } && answer.evidence.isNotEmpty()
                        if (correct) examCorrect++
                        if (answer.text == null) examAbstentions++
                        add(buildJsonObject {
                            put("id",q.id); put("prompt",q.prompt); put("answer",json.encodeToJsonElement(answer))
                            put("result", if (answer.text == null) "abstention" else if (correct) "supported_recombination" else "incorrect")
                            put("semanticAndCEFRApproval",false)
                        })
                    }
                }
                Files.writeString(folder.resolve("exam-graded.json"), graded.toString())
                val summary = buildJsonObject {
                    put("learner",learnerId); put("language",language); put("persona",persona); put("round",round)
                    put("unitsCompleted",completedUnits); put("unitsPlanned",12); put("lessonsCompleted",completedLessons)
                    put("assessmentAnswers",assessmentAnswers); put("assessmentCorrect",assessmentCorrect); put("trainingAbstentions",abstentions)
                    put("blocked",blocked?.let(::JsonPrimitive) ?: JsonNull); put("examQuestions",30); put("examSupportedRecombinations",examCorrect)
                    put("examAbstentions",examAbstentions); put("events",sequence); put("bonusGrants",after.bonusGrants.size)
                    put("humanApproval",false); put("allInteractionsRendered",false); put("reopens",reopens)
                }
                Files.writeString(folder.resolve("summary.json"), summary.toString())
                println(summary)
            } finally { events.close(); db.close(); temp.toFile().deleteRecursively() }
        }
    }
    }
    @Test fun english() = simulate("en")
    @Test fun italian() = simulate("it")
    @Test fun japanese() = simulate("ja")
    @Test fun korean() = simulate("ko")
}
