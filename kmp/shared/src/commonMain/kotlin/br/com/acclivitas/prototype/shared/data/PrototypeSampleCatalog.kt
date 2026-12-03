package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource

/**
 * Small synthetic English A1 sample catalog for E2a offline persistence verification.
 * Uses versioned prototype IDs and does not port or claim parity with the full CEFR courses.
 */
object PrototypeSampleCatalog : StudyCatalog {
    const val COURSE_ID = "proto-en-a1-sample"
    const val COURSE_VERSION = "proto-e2a-v1"
    const val DEFAULT_LESSON_ID = "proto-en-a1-01:0"

    val defaultLesson = StudyCatalogEntry(
        source = StudySource.Lesson(DEFAULT_LESSON_ID),
        courseId = COURSE_ID,
        courseVersion = COURSE_VERSION,
        language = "en",
        title = "Cumprimentos iniciais",
        evaluationMode = EvaluationMode.VERIFIED,
        preparation = StudyPreparation(
            title = "Cumprimentos iniciais",
            summary = "Aprenda e pratique cumprimentos básicos em inglês com cinco atividades.",
            notes = listOf(
                "Good morning = Bom dia (uso pela manhã).",
                "Hello / Hi = Olá / Oi (Hi é mais informal).",
                "How are you? = Como vai você? · I am fine, thank you. = Estou bem, obrigado(a).",
                "Nice to meet you. = Prazer em conhecer você.",
            ),
            isSyntheticSample = true,
        ),
        items = listOf(
            StudyItem(
                id = "proto:en:a1:01:v1",
                kind = ExerciseKind.CHOICE,
                prompt = "Qual expressão significa \"Bom dia\" em inglês?",
                reference = "Good morning",
                options = listOf("Good night", "Good morning", "See you later", "Excuse me"),
                correctIndex = 1,
                explanation = "\"Good morning\" deseja bom dia pela manhã; \"Good night\" serve para despedida à noite.",
                topic = "Cumprimentos (amostra)",
                language = "en",
                locale = "en-US",
                curriculumVersion = COURSE_VERSION,
                courseId = COURSE_ID,
                helpPt = "Pense no cumprimento usado logo pela manhã; \"night\" refere-se à noite.",
            ),
            StudyItem(
                id = "proto:en:a1:02:v1",
                kind = ExerciseKind.TEXT,
                prompt = "Traduza para o inglês: \"Estou bem, obrigado.\"",
                reference = "I am fine, thank you.",
                accepted = listOf(
                    "I am fine, thank you.",
                    "I'm fine, thank you.",
                    "I am fine, thanks.",
                    "I'm fine, thanks.",
                ),
                explanation = "\"I am fine, thank you\" (ou na forma contraída \"I'm fine\") responde educadamente a \"How are you?\".",
                topic = "Cumprimentos (amostra)",
                language = "en",
                locale = "en-US",
                curriculumVersion = COURSE_VERSION,
                courseId = COURSE_ID,
                helpPt = "Use \"I am fine\" (ou \"I'm fine\") seguido de \"thank you\" ou \"thanks\".",
            ),
            StudyItem(
                id = "proto:en:a1:03:v1",
                kind = ExerciseKind.GAP,
                prompt = "Complete a lacuna: \"Nice to ____ you.\"\n(Prazer em conhecer você.)",
                reference = "Nice to meet you.",
                accepted = listOf("meet", "Nice to meet you."),
                explanation = "O verbo \"meet\" forma a expressão padrão \"Nice to meet you\" ao conhecer alguém.",
                topic = "Apresentação (amostra)",
                language = "en",
                locale = "en-US",
                curriculumVersion = COURSE_VERSION,
                courseId = COURSE_ID,
                helpPt = "O verbo que significa conhecer ou encontrar alguém é \"meet\".",
            ),
            StudyItem(
                id = "proto:en:a1:04:v1",
                kind = ExerciseKind.CHOICE,
                prompt = "Qual cumprimento é mais informal para dizer \"Oi\"?",
                reference = "Hi",
                options = listOf("Good afternoon", "Hi", "Good evening", "Goodbye"),
                correctIndex = 1,
                explanation = "\"Hi\" é um cumprimento informal equivalente a \"Oi\"; \"Hello\" é neutro.",
                topic = "Cumprimentos (amostra)",
                language = "en",
                locale = "en-US",
                curriculumVersion = COURSE_VERSION,
                courseId = COURSE_ID,
                helpPt = "É a forma mais curta e informal entre as opções.",
            ),
            StudyItem(
                id = "proto:en:a1:05:v1",
                kind = ExerciseKind.TEXT,
                prompt = "Como você pergunta \"Como vai você?\" em inglês?",
                reference = "How are you?",
                accepted = listOf("How are you?", "How are you"),
                explanation = "\"How are you?\" é a pergunta padrão para saber como a outra pessoa está.",
                topic = "Cumprimentos (amostra)",
                language = "en",
                locale = "en-US",
                curriculumVersion = COURSE_VERSION,
                courseId = COURSE_ID,
                helpPt = "Comece com \"How\" + verbo \"are\" + \"you?\".",
            ),
        ),
    )

    val defaultReview = StudyCatalogEntry(
        source = StudySource.Review,
        courseId = COURSE_ID,
        courseVersion = COURSE_VERSION,
        language = "en",
        title = "Revisar · Cumprimentos iniciais",
        evaluationMode = EvaluationMode.VERIFIED,
        preparation = null,
        items = defaultLesson.items.reversed(),
    )

    override fun findEntry(source: StudySource): StudyCatalogEntry? = when (source) {
        is StudySource.Lesson -> if (source.id == DEFAULT_LESSON_ID) defaultLesson else null
        is StudySource.Deck -> null
        StudySource.Review -> defaultReview
    }
}
