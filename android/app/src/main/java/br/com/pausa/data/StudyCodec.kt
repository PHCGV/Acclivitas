package br.com.pausa.data

import br.com.pausa.core.*
import org.json.JSONArray
import org.json.JSONObject

object StudyCodec {
    fun items(values: List<StudyItem>): String = JSONArray(values.map { item -> JSONObject().apply {
        put("id", item.id); put("kind", item.kind.name); put("prompt", item.prompt); put("reference", item.reference)
        put("accepted", JSONArray(item.accepted)); put("options", JSONArray(item.options)); put("correctIndex", item.correctIndex)
        put("explanation", item.explanation); put("topic", item.topic); put("speakText", item.speakText)
        put("semanticCorrection",item.semanticCorrection);put("courseId",item.courseId);put("helpPt",item.helpPt);put("comprehension",item.comprehension)
        put("instructionLanguage",item.instructionLanguage);put("language",item.language);put("locale",item.locale);put("context",item.context)
        put("objective",item.objective);put("curriculumVersion",item.curriculumVersion);put("sourceRefs",JSONArray(item.sourceRefs))
        put("media", JSONArray(item.media.map { JSONObject().put("path", it.path).put("kind", it.kind).put("side", it.side) }))
    } }).toString()
    fun readItems(value: String): List<StudyItem> = JSONArray(value).let { a -> List(a.length()) { i ->
        val j = a.getJSONObject(i)
        StudyItem(j.getString("id"), ExerciseKind.valueOf(j.getString("kind")), j.getString("prompt"), j.getString("reference"),
            strings(j.getJSONArray("accepted")), strings(j.getJSONArray("options")), j.getInt("correctIndex"),
            j.getString("explanation"), j.getString("topic"), j.getJSONArray("media").let { media -> List(media.length()) { k ->
                media.getJSONObject(k).let { StudyMedia(it.getString("path"), it.getString("kind"), it.getString("side")) }
            } }, j.optional("speakText"),j.optional("language") ?: "en".takeIf { j.getString("id").startsWith("course:") },
            j.optional("locale"),j.optional("context"),j.optional("objective"),j.optional("curriculumVersion"),
            j.optJSONArray("sourceRefs")?.let(::strings).orEmpty(),j.optional("courseId"),j.optional("helpPt"),j.optBoolean("comprehension",false), j.optBoolean("semanticCorrection",false), j.optString("instructionLanguage", "pt-BR"))
    } }
    private fun JSONObject.optional(name: String) = optString(name).takeIf { it.isNotBlank() && it!="null" }
    fun strings(a: JSONArray): List<String> = List(a.length()) { a.getString(it) }
    fun answer(value: StudyAnswer) = JSONObject().apply {
        when (value) {
            is StudyAnswer.Choice -> { put("type", "choice"); put("value", value.index) }
            is StudyAnswer.Text -> { put("type", "text"); put("value", value.value.take(10_000)) }
            is StudyAnswer.Spoken -> { put("type", "speech"); put("value", value.transcript.take(10_000)) }
            is StudyAnswer.SelfRating -> { put("type", "self"); put("value", value.remembered) }
        }
    }
}
