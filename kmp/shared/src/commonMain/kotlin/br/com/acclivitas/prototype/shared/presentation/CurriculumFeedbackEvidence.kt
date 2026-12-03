package br.com.acclivitas.prototype.shared.presentation

import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem

/** Authored excerpts shown after grading. Glosses/readings come from packaged vocabulary;
 * these are neither dictionary hints nor a translation of the complete dialogue. */
internal data class FeedbackEvidence(val term: String, val gloss: String, val reading: String, val reason: String)

internal object CurriculumFeedbackEvidence {
    private data class Case(val expected: StudyItem, val evidence: FeedbackEvidence)
    private val cases = listOf(
        Case(StudyItem(
            id = "ja-a1-u01-l1-01",
            language = "ja",
            locale = "ja-JP",
            courseId = "japanese-cefr-1",
            curriculumVersion = "japanese-cefr-1:v1:6b065fb5a6aea45c",
            prompt = "Leia a situação e escolha a resposta.\nマリア：おはようございます。はじめまして、マリア・ソウザです。よろしくおねがいします。たなか：はじめまして。うけつけのたなかです。どうぞよろしく。\nEm que momento do dia acontece a conversa?",
            reference = "De manhã",
            explanation = "Maria abre a conversa com おはようございます, o cumprimento da manhã. うけつけのたなか significa Tanaka da recepção: の liga a função ao nome. Quando o contexto já mostra quem fala, わたしは costuma ser omitido e basta nome + です.",
            kind = ExerciseKind.CHOICE,
            options = listOf("Na despedida, ao sair", "De manhã", "À tarde", "À noite"),
            accepted = listOf("De manhã"),
            correctIndex = 1
        ), FeedbackEvidence("おはようございます", "bom dia, dito de manhã", "ohayō gozaimasu", "Maria abre a conversa com esse cumprimento, usado de manhã.")),
        Case(StudyItem(
            id = "ko-a1-u01-l1-01",
            language = "ko",
            locale = "ko-KR",
            courseId = "korean-cefr-1",
            curriculumVersion = "korean-cefr-1:v1:bd4dd567e00dd126",
            prompt = "Leia a situação e escolha a resposta.\n직원: 안녕하세요? 이름이 뭐예요? 마르코스: 안녕하세요. 저는 마르코스예요. 직원: 반가워요, 마르코스 씨.\nO que o funcionário diz depois de ouvir o nome?",
            reference = "Que está contente em conhecer Marcos",
            explanation = "Ele responde 반가워요, a expressão de prazer em conhecer, e chama Marcos de 마르코스 씨. 이름이 뭐예요? (i-reu-mi mwo-ye-yo) pergunta o nome. 마르코스 termina em vogal (스 = ㅅ + ㅡ), por isso 마르코스예요. Nesta apresentação, o funcionário usa 씨 com o nome de Marcos, e Marcos diz o próprio nome sem 씨.",
            kind = ExerciseKind.CHOICE,
            options = listOf("Que está contente em conhecer Marcos", "Que precisa do sobrenome de Marcos", "Que a aula é amanhã", "Que Marcos chegou atrasado"),
            accepted = listOf("Que está contente em conhecer Marcos"),
            correctIndex = 0
        ), FeedbackEvidence("반가워요", "prazer em conhecer você", "ban-ga-wo-yo", "Depois de ouvir o nome de Marcos, o funcionário usa essa expressão para dizer que está contente em conhecê-lo."))
    )
    fun forItem(item: StudyItem): FeedbackEvidence? = cases.firstOrNull { (expected, _) ->
        item.id == expected.id && item.language == expected.language && item.locale == expected.locale &&
            item.kind == expected.kind && item.courseId == expected.courseId && item.curriculumVersion == expected.curriculumVersion &&
            item.prompt == expected.prompt && item.options == expected.options && item.correctIndex == expected.correctIndex &&
            item.reference == expected.reference && item.accepted == expected.accepted && item.explanation == expected.explanation
    }?.evidence
}
