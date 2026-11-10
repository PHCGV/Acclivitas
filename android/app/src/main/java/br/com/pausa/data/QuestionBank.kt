package br.com.pausa.data

import android.content.Context
import br.com.pausa.core.Question
import org.json.JSONObject

class QuestionBank(val questions: List<Question>) {
    private val byId = questions.associateBy { it.id }
    init {
        require(questions.size >= 5 && questions.size == byId.size) { "Banco de questões inválido" }
    }
    fun resolve(ids: List<String>): List<Question> = ids.map { requireNotNull(byId[it]) { "Questão não encontrada" } }

    companion object {
        fun load(context: Context): QuestionBank {
            val json = context.assets.open("english.json").bufferedReader().use { JSONObject(it.readText()) }
            require(json.getInt("version") == 1 && json.getString("language") == "en")
            val values = json.getJSONArray("questions")
            return QuestionBank(List(values.length()) { index ->
                val q = values.getJSONObject(index)
                val options = q.getJSONArray("options")
                Question(q.getString("id"), q.getString("topic"), q.getString("prompt"),
                    List(options.length()) { options.getString(it) }, q.getInt("answerIndex"), q.getString("explanation"))
            })
        }
    }
}
