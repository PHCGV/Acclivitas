package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import kotlinx.serialization.Serializable

@Serializable
enum class MobileLessonPhase { CARDS, EXAMPLE, QUESTION, FEEDBACK, SKIPPED, REVIEW, REVIEW_FEEDBACK, RESULT }

@Serializable
data class MobileLessonProgress(
    val version: Int = 1,
    val revision: Int = 0,
    val phase: MobileLessonPhase = MobileLessonPhase.CARDS,
    val cardQueue: List<Int> = listOf(0, 1),
    val revealed: Boolean = false,
    val skippedItemIds: List<String> = emptyList(),
    val reviewQueue: List<String> = emptyList(),
    val reviewCorrect: Boolean? = null,
    val reviewWrittenAlternative: Boolean = false,
)

data class MobileWord(val text: String, val translation: String)
data class MobileLessonScene(val words: List<MobileWord>, val situation: String, val phrase: String, val translation: String)
enum class MobileLessonCommand { REVEAL, REVISIT, NEXT }

/** First mobile lesson, with learning steps persisted inside the session's preparation. */
object MobileFirstLesson {
    const val LESSON_ID = "en-a1-01:0"
    const val TITLE = "Seu primeiro contato"
    private val scenes = listOf(
        MobileLessonScene(listOf(MobileWord("Hello", "Olá"), MobileWord("My name is", "Meu nome é")),
            "Maya se apresenta a você.", "Hello. My name is Maya.", "Olá. Meu nome é Maya."),
        MobileLessonScene(listOf(MobileWord("I am", "Eu sou"), MobileWord("your classmate", "seu colega de turma")),
            "Você conhece um colega de turma.", "Hi, I am Leo, your classmate.", "Oi, eu sou Leo, seu colega de turma."),
        MobileLessonScene(listOf(MobileWord("Good morning", "Bom dia"), MobileWord("I'm", "Eu sou · forma curta de I am")),
            "Priya chega ao novo trabalho pela manhã.", "Good morning. I'm Priya, the new assistant.", "Bom dia. Eu sou Priya, a nova assistente."),
        MobileLessonScene(listOf(MobileWord("My name is Sam.", "Meu nome é Sam.")),
            "Sam diz seu nome a alguém.", "Hello. My name is Sam.", "Olá. Meu nome é Sam."),
        MobileLessonScene(listOf(MobileWord("Nice to meet you", "Prazer em conhecer você")),
            "Maya termina sua apresentação.", "Hello. My name is Maya. Nice to meet you.", "Olá. Meu nome é Maya. Prazer em conhecer você."),
    )

    fun scene(position: Int): MobileLessonScene = scenes[position.coerceIn(scenes.indices)]

    fun items(original: List<StudyItem>): List<StudyItem> {
        require(original.size == 5)
        return original.mapIndexed { index, item ->
            val id = "mobile-first-v1:${item.id}"
            val base = item.copy(id = id, lexicalHints = emptyList())
            when (index) {
                0 -> base.copy(prompt = "Como se chama quem está falando?", explanation = "My name is Maya significa Meu nome é Maya.")
                1 -> base.copy(kind = ExerciseKind.CHOICE, originalKind = ExerciseKind.LISTEN,
                    prompt = "Quem é seu colega de turma?", speakText = null,
                    explanation = "Leo se apresenta com I am Leo e diz que é seu colega de turma.")
                2 -> base.copy(prompt = "Complete a apresentação de Priya.", explanation = "I'm é a forma curta de I am. Use I'm antes de Priya.")
                3 -> base.copy(prompt = "Apresente-se em inglês usando o nome Sam.", explanation = "My name is Sam e I'm Sam são duas formas de apresentar esse nome.")
                else -> base.copy(prompt = "Diga a apresentação de Maya em inglês.", explanation = "Nice to meet you demonstra prazer em conhecer a outra pessoa.")
            }
        }
    }

    fun replacement(speech: StudyItem): StudyItem = speech.copy(
        id = "${speech.id}:reading", kind = ExerciseKind.CHOICE, originalKind = null, speakText = null,
        prompt = "O que Maya diz ao terminar a apresentação?",
        reference = "Prazer em conhecer você.", options = listOf("Até amanhã.", "Prazer em conhecer você.", "Bom dia."),
        correctIndex = 1, accepted = emptyList(), equivalents = emptyList(),
        explanation = "Nice to meet you significa Prazer em conhecer você.",
    )

    fun advance(progress: MobileLessonProgress, command: MobileLessonCommand, answers: List<RecordedAnswer>, items: List<StudyItem>): MobileLessonProgress {
        val next = when (progress.phase) {
            MobileLessonPhase.CARDS -> when (command) {
                MobileLessonCommand.REVEAL -> progress.copy(revealed = true)
                MobileLessonCommand.REVISIT -> {
                    check(progress.revealed)
                    progress.copy(cardQueue = progress.cardQueue.drop(1) + progress.cardQueue.first(), revealed = false)
                }
                MobileLessonCommand.NEXT -> {
                    check(progress.revealed)
                    val queue = progress.cardQueue.drop(1)
                    progress.copy(cardQueue = queue, revealed = false,
                        phase = if (queue.isEmpty()) MobileLessonPhase.EXAMPLE else MobileLessonPhase.CARDS)
                }
            }
            MobileLessonPhase.EXAMPLE, MobileLessonPhase.SKIPPED -> {
                check(command == MobileLessonCommand.NEXT)
                progress.copy(phase = MobileLessonPhase.QUESTION)
            }
            MobileLessonPhase.FEEDBACK -> {
                check(command == MobileLessonCommand.NEXT && answers.isNotEmpty())
                if (answers.size < items.size) progress.copy(phase = MobileLessonPhase.CARDS,
                    cardQueue = scene(answers.size).words.indices.toList(), revealed = false)
                else {
                    val missed = answers.filter { !it.correct }.map { it.itemId }
                    progress.copy(phase = if (missed.isEmpty()) MobileLessonPhase.RESULT else MobileLessonPhase.REVIEW, reviewQueue = missed)
                }
            }
            MobileLessonPhase.REVIEW_FEEDBACK -> {
                check(command == MobileLessonCommand.NEXT)
                val remaining = progress.reviewQueue.drop(1)
                progress.copy(phase = if (remaining.isEmpty()) MobileLessonPhase.RESULT else MobileLessonPhase.REVIEW,
                    reviewQueue = remaining, reviewCorrect = null, reviewWrittenAlternative = false)
            }
            else -> error("A etapa mudou. Abra a atividade novamente.")
        }
        return next.copy(revision = progress.revision + 1)
    }
}
