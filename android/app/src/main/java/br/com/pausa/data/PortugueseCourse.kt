package br.com.pausa.data

import android.content.Context
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyCourse
import br.com.pausa.core.StudyItem
import org.json.JSONObject

internal object PortugueseCourse {
    private const val VERSION = "pt-1"
    private const val LOCALE = "pt-BR"
    private val track = StudyCourse.PORTUGUESE
    private val words = Regex("[\\p{L}\\p{M}]+(?:-[\\p{L}\\p{M}]+)*")
    private val references = listOf("Acclivitas · Brazilian Portuguese curriculum · $VERSION")
    private val rubric = listOf(
        "I completed the communicative task in Brazilian Portuguese.",
        "I preserved the details and conditions that mattered.",
        "I organized my answer so the audience can follow it.",
        "I chose language suited to the situation and identified one point to review.",
    )

    private data class Example(val portuguese: String, val english: String)
    private data class UnitSource(
        val level: String, val title: String, val objective: String, val examples: List<Example>,
    )

    fun load(context: Context): CourseBank {
        val sources = beginnerUnits(context) + context.assets.open("course/portuguese_b1_b2.tsv")
            .bufferedReader().useLines { lines ->
                lines.filter { it.isNotBlank() }.map { line ->
                    val columns = line.split('\t')
                    UnitSource(columns[0], columns[1], columns[2], columns.drop(3).map {
                        Example(it.substringBefore('|'), it.substringAfter('|'))
                    })
                }.toList()
            }
        val byLevel = sources.groupBy { it.level }
        require(byLevel.mapValues { it.value.size } == mapOf("A1" to 12, "A2" to 12, "B1" to 24, "B2" to 24))
        val applications = mutableListOf<ApplicationTask>()
        val units = byLevel.flatMap { (level, levelSources) ->
            levelSources.mapIndexed { index, source ->
                val unitId = "pt-${level.lowercase()}-${index + 1}"
                val alternatives = levelSources[(index + 1) % levelSources.size].examples
                val practice = source.examples.dropLast(1)
                val items = (0..4).flatMap { lesson ->
                    ExerciseKind.entries.take(5).mapIndexed { position, kind ->
                        val example = if (lesson == 4) source.examples.last()
                            else practice[(lesson * 3 + position) % practice.size]
                        val distractors = (source.examples + alternatives).filter { it != example }
                        exercise(unitId, source, lesson, position, kind, example, distractors)
                    }
                }
                applications += ApplicationTask(
                    "${unitId}:application", unitId, source.title, track.language, level,
                    "${source.objective} Write your response in Brazilian Portuguese for a real or fictional situation.",
                    source.examples.first().portuguese, rubric, "TEXT", LOCALE, source.objective, VERSION, references, track.id,
                )
                CourseUnit(
                    unitId, level, source.title, source.objective, items, track.language,
                    source.objective, references, track.id, structured = true,
                )
            }
        }
        return CourseBank(units, applications)
    }

    private fun exercise(
        unitId: String, source: UnitSource, lesson: Int, position: Int,
        kind: ExerciseKind, example: Example, distractors: List<Example>,
    ): StudyItem {
        val number = lesson * 5 + position
        val portuguese = example.portuguese
        val english = example.english
        val terms = words.findAll(portuguese).toList()
        val missing = terms[(terms.size / 2 + lesson) % terms.size]
        val prompt = when (kind) {
            ExerciseKind.CHOICE -> "Choose the Brazilian Portuguese sentence for this meaning.\n$english"
            ExerciseKind.TEXT -> "Write this in Brazilian Portuguese.\n$english"
            ExerciseKind.GAP -> "Complete the sentence in Brazilian Portuguese.\n${portuguese.replaceRange(missing.range, "____")}\n$english"
            ExerciseKind.LISTEN -> "Listen and choose the meaning in English."
            ExerciseKind.SPEAK -> "Listen or read, then repeat the sentence in Brazilian Portuguese.\n$portuguese"
            ExerciseKind.FLASHCARD -> error("Flashcards are not part of the Portuguese course")
        }
        val answer = when (kind) {
            ExerciseKind.GAP -> missing.value
            ExerciseKind.LISTEN -> english
            else -> portuguese
        }
        val options = when (kind) {
            ExerciseKind.CHOICE -> distractors.map { it.portuguese }
            ExerciseKind.LISTEN -> distractors.map { it.english }
            else -> emptyList()
        }.filter { it != answer }.distinct().take(3).toMutableList()
        val correct = if (options.isEmpty()) -1 else (number + portuguese.length).mod(4)
        if (correct >= 0) options.add(correct, answer)
        return StudyItem(
            id = "course:$unitId:$number", kind = kind, prompt = prompt, reference = portuguese,
            accepted = listOf(answer), options = options, correctIndex = correct,
            explanation = "$portuguese\n$english", topic = source.title,
            speakText = portuguese.takeIf { kind in setOf(ExerciseKind.LISTEN, ExerciseKind.SPEAK) },
            language = track.language, locale = LOCALE, context = source.title, objective = source.objective,
            curriculumVersion = VERSION, sourceRefs = references, courseId = track.id, comprehension = true,
            instructionLanguage = "en",
        )
    }

    private fun beginnerUnits(context: Context): List<UnitSource> {
        val definitions = listOf(
            "Greetings and introductions" to "Greet someone and introduce yourself.",
            "Numbers, dates and times" to "State a quantity, date, or time in a familiar situation.",
            "People and family" to "Introduce people and describe how they are related.",
            "Objects and descriptions" to "Identify a familiar object and describe it.",
            "Home and neighborhood" to "Describe where things are in your home or neighborhood.",
            "Routines" to "Describe a typical day and say when you do things.",
            "Food and drink" to "Name foods and describe what you like to eat or drink.",
            "Shopping" to "Ask about the price, size, or availability of an item.",
            "Work and school" to "Describe a job or something you study.",
            "Transport and directions" to "Ask where to find transport or how to get somewhere.",
            "Free time" to "Say what you do for fun and when you do it.",
            "Everyday conversation" to "Make a simple request or respond to one.",
            "Past events" to "Describe an event that already happened.",
            "Past narratives" to "Describe what was happening when something else occurred.",
            "Plans" to "Explain a future plan with a time or next step.",
            "Predictions" to "Say what you think will happen and give a detail.",
            "Experiences" to "Describe something you have or have never done.",
            "Comparisons" to "Compare two things using a specific feature.",
            "Health and advice" to "Describe a symptom or give simple advice.",
            "Travel" to "Ask for information or confirm the details of a reservation.",
            "Restaurants and services" to "Make a request while ordering food or getting a service.",
            "Work and messages" to "Write a short message confirming or changing a plan.",
            "Opinions and conditions" to "Express an opinion or describe the condition for a plan.",
            "Connected conversations" to "Ask a follow-up question and share a relevant detail.",
        )
        val units = JSONObject(context.assets.open("course/english_a1_a2.json").bufferedReader().use { it.readText() })
            .getJSONArray("units")
        return definitions.mapIndexed { index, (title, objective) ->
            val unit = units.getJSONObject(index)
            val pairs = unit.getJSONArray("pairs")
            UnitSource(unit.getString("level"), title, objective, List(pairs.length()) {
                pairs.getJSONObject(it).let { pair -> Example(pair.getString("pt"), pair.getString("en")) }
            })
        }
    }
}
