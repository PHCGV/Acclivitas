package br.com.pausa.data

import android.content.Context
import br.com.pausa.core.*
import org.json.JSONObject

data class CourseUnit(val id: String, val level: String, val title: String, val description: String, val items: List<StudyItem>, val language: String = "en", val objective: String = description, val references: List<String> = emptyList(), val courseId: String = StudyCourse.ENGLISH_LEGACY.id, val structured: Boolean = false, val editorialStatus: String? = null)
data class CourseLesson(val id: String, val unit: CourseUnit, val position: Int, val items: List<StudyItem>) {
    val checkpoint get() = position == 4
    val title get() = if (checkpoint) "Checkpoint" else "Lição ${position + 1}"
}
class CourseBank(
    val units: List<CourseUnit>,
    val applications: List<ApplicationTask> = emptyList(),
    private val spanishInEnglish: CourseBank? = null,
) {
    private val englishPresentation by lazy {
        spanishInEnglish?.let { localized ->
            CourseBank(
                units.filterNot { it.courseId == StudyCourse.SPANISH.id } + localized.units,
                applications.filterNot { it.courseId == StudyCourse.SPANISH.id } + localized.applications,
            )
        }
    }
    fun localized(language: MainLanguage): CourseBank =
        if (language == MainLanguage.ENGLISH) englishPresentation ?: this else this

    val items = units.flatMap { it.items }
    fun lessons(level: String, language: String = "en", courseId: String = StudyCourse.selected(language, StudyCourse.ENGLISH_LEGACY.id)): List<CourseLesson> = units.filter { it.level == level && it.courseId == courseId }.flatMap { unit ->
        (0..4).map { slot -> CourseLesson("${unit.id}:$slot", unit, slot,
            if (slot == 4) (if(unit.structured) unit.items.drop(20).take(5) else listOf(2, 7, 12, 17, 19).map { unit.items[it] }) else unit.items.drop(slot * 5).take(5)) }
    }
    fun lesson(id: String): CourseLesson? {
        val unit=units.firstOrNull { it.id==id.substringBefore(':') } ?: return null
        return lessons(unit.level,unit.language,unit.courseId).firstOrNull { it.id==id }
    }
    fun unlocked(id: String, completed: Set<String>): Boolean {
        val target = lesson(id) ?: return false
        val ordered = lessons(target.unit.level,target.unit.language,target.unit.courseId)
        val index = ordered.indexOfFirst { it.id == id }
        return ordered.take(index).all { it.id in completed }
    }
    fun next(level: String, completed: Set<String>, language: String = "en", courseId: String = StudyCourse.selected(language, StudyCourse.ENGLISH_LEGACY.id)) = lessons(level,language,courseId).firstOrNull { it.id !in completed }
    companion object {
        fun legacy(q: Question) = StudyItem(q.id, ExerciseKind.CHOICE, q.prompt, q.options[q.answerIndex],
            options = q.options, correctIndex = q.answerIndex, explanation = q.explanation, topic = q.topic,language="en",locale="en-US")
        fun load(context: Context, legacy: QuestionBank): CourseBank {
            val json = JSONObject(context.assets.open("course/english_a1_a2.json").bufferedReader().use { it.readText() }).getJSONArray("units")
            val assigned = mapOf("a1-01" to (legacy.questions.take(5) + legacy.questions.drop(10).take(5)),
                "a1-12" to (legacy.questions.drop(5).take(5) + legacy.questions.drop(15).take(5)),
                "a1-02" to legacy.questions.drop(20).take(10), "a1-04" to legacy.questions.drop(30).take(10),
                "a1-07" to legacy.questions.drop(40).take(10), "a1-06" to legacy.questions.drop(50).take(10))
            val units = List(json.length()) { u ->
                val j = json.getJSONObject(u); val id = j.getString("id"); val title = j.getString("title")
                val description = j.getString("description"); val pairs = j.getJSONArray("pairs")
                val examples = List(pairs.length()) { pairs.getJSONObject(it) }
                val generated = (0..19).map { n ->
                    val pair = examples[n / 2]; val en = pair.getString("en"); val pt = pair.getString("pt")
                    val kind = ExerciseKind.entries[listOf(0, 1, 2, 3, 4)[n % 5]]
                    val reverse = n % 2 == 1 && kind !in setOf(ExerciseKind.SPEAK, ExerciseKind.GAP, ExerciseKind.LISTEN)
                    val answer = if (reverse) pt else en
                    val informal = pair.optJSONArray("informalEn")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
                    val candidates = examples.filter { it != pair }.map { it.getString(if (reverse || kind == ExerciseKind.LISTEN) "pt" else "en") }
                    val correct = n % 4
                    val options = candidates.distinct().take(3).toMutableList().apply { add(correct, if (kind == ExerciseKind.LISTEN) pt else answer) }
                    val word = Regex("[A-Za-z]+(?:'[A-Za-z]+)?").findAll(en).last().value
                    val gap = en.replace(Regex("\\b${Regex.escape(word)}\\b(?=[^A-Za-z]*$)"), "____")
                    val prompt = when (kind) {
                        ExerciseKind.CHOICE, ExerciseKind.TEXT -> "Traduza: ${if (reverse) en else pt}"
                        ExerciseKind.GAP -> "Complete a frase: $gap\n$pt"
                        ExerciseKind.LISTEN -> "Ouça a frase e escolha seu significado."
                        ExerciseKind.SPEAK -> "Repita a frase em inglês."
                        else -> error("Unsupported course exercise")
                    }
                    StudyItem("course:$id:$n", kind, prompt, if (kind == ExerciseKind.GAP || kind == ExerciseKind.SPEAK || kind == ExerciseKind.LISTEN) en else answer,
                        accepted = listOf(if (kind == ExerciseKind.GAP) word else if(kind==ExerciseKind.LISTEN) pt else answer) +
                            informal.takeIf { !reverse && kind in setOf(ExerciseKind.TEXT, ExerciseKind.SPEAK) }.orEmpty(),
                        options = if (kind in setOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) options else emptyList(), correctIndex = correct,
                        explanation = "$en\n$pt\n$description" + pair.optString("informalNote").takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty(), topic = title,
                        speakText = en.takeIf { kind == ExerciseKind.SPEAK || kind == ExerciseKind.LISTEN },language="en",locale="en-US")
                }.toMutableList()
                assigned[id]?.forEachIndexed { i, q -> generated[i] = legacy(q) }
                CourseUnit(id, j.getString("level"), title, description, generated)
            }
            require(units.size == 24 && units.flatMap { it.items }.map { it.id }.distinct().size == 480)
            val spanish=SpanishCourse.load(context.assets.open("course/spanish_a1_b2.json").bufferedReader().use { it.readText() })
            val english=StructuredCourse.load(context.assets.open("course/english_a1_b2.json").bufferedReader().use {it.readText()},StudyCourse.ENGLISH)
            val portuguese = PortugueseCourse.load(context)
            val spanishInEnglish = StructuredCourse.load(
                context.assets.open("course/spanish_a1_b2_en.json").bufferedReader().use { it.readText() },
                StudyCourse.SPANISH, instructionLanguage = "en",
            )
            return CourseBank(
                units+spanish.units+english.units+portuguese.units,
                spanish.applications+english.applications+portuguese.applications, spanishInEnglish,
            )
        }
    }
}
