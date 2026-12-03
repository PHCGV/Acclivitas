package br.com.pausa.core

import kotlin.random.Random

data class Question(
    val id: String,
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
) {
    init {
        require(id.isNotBlank() && topic.isNotBlank() && prompt.isNotBlank() && explanation.isNotBlank())
        require(options.size == 4 && options.distinct().size == 4 && options.none { it.isBlank() })
        require(answerIndex in options.indices)
    }
}

object QuizRules {
    fun select(bank: List<Question>, previousIds: Set<String>, random: Random = Random.Default): List<Question> {
        require(bank.map { it.id }.distinct().size == bank.size && bank.size >= 5)
        val unseen = bank.filter { it.id !in previousIds }.shuffled(random)
        return (unseen + bank.filter { it.id in previousIds }.shuffled(random)).take(5)
    }

    fun score(questions: List<Question>, answers: List<Int>): Int {
        require(questions.size == 5 && questions.map { it.id }.distinct().size == 5)
        require(answers.size == 5)
        require(answers.indices.all { answers[it] in questions[it].options.indices })
        return questions.indices.count { answers[it] == questions[it].answerIndex }
    }
}
