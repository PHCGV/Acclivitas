package br.com.pausa.data

import br.com.pausa.core.*
import org.json.JSONArray
import org.json.JSONObject

data class ApplicationTask(val id: String, val unitId: String, val title: String, val language: String,
    val level: String, val prompt: String, val example: String, val rubric: List<String>,
    val modality: String, val locale: String, val objective: String, val version: String, val references: List<String>, val courseId: String = StudyCourse.selected(language)) {
    fun json(): String = JSONObject().apply {
        put("id",id);put("unitId",unitId);put("title",title);put("language",language);put("level",level)
        put("prompt",prompt);put("example",example);put("rubric",JSONArray(rubric))
        put("modality",modality);put("locale",locale);put("objective",objective);put("version",version)
        put("references",JSONArray(references));put("courseId",courseId)
    }.toString()
    companion object {
        fun read(value: String): ApplicationTask = JSONObject(value).let { j ->
            ApplicationTask(j.getString("id"),j.getString("unitId"),j.getString("title"),j.getString("language"),
                j.getString("level"),j.getString("prompt"),j.getString("example"),StudyCodec.strings(j.getJSONArray("rubric")),
                j.getString("modality"),j.getString("locale"),j.getString("objective"),j.getString("version"),StudyCodec.strings(j.getJSONArray("references")),j.optString("courseId").takeIf {it.isNotBlank()} ?: StudyCourse.selected(j.getString("language")))
        }
    }
}

object SpanishCourse {
    fun load(value: String) = StructuredCourse.load(value,StudyCourse.SPANISH)
}

object StructuredCourse {
    fun load(value: String, course: StudyCourse): CourseBank {
        val root=JSONObject(value)
        require(root.getString("language")==course.language && root.getInt("version")==1)
        val version="${course.language}-${root.getInt("version")}"
        val sources=root.getJSONArray("sources")
        val knownSources=(0 until sources.length()).associate { i -> sources.getJSONObject(i).let { source ->
            val location = if (course.fromPreview) source.getString("license") else source.getString("url")
            source.getString("id") to "${source.getString("title")} · ${source.getString("version")} · $location"
        } }
        val tasks=mutableListOf<ApplicationTask>()
        val json=root.getJSONArray("units")
        val units=List(json.length()) { index ->
            val j=json.getJSONObject(index);val id=j.getString("id");val level=j.getString("level")
            require(j.getString("language")==course.language && id.startsWith("${course.language}-") && level in course.levels)
            val title=j.getString("title");val objective=j.getString("objective")
            val refs=j.getJSONArray("references").let { a -> List(a.length()) { i -> a.getJSONObject(i).let { r ->
                "${knownSources.getValue(r.getString("sourceId"))} · ${r.getString("locator")}" } } }
            require(refs.isNotEmpty() && j.getJSONArray("contexts").length()>=3)
            val lessons=j.getJSONArray("lessons");require(lessons.length()==4)
            val raw=(0..3).flatMap { n -> lessons.getJSONObject(n).getJSONArray("items").let { a ->
                require(a.length()==5);List(a.length()) { a.getJSONObject(it) } } } +
                j.getJSONArray("checkpoint").let { a -> require(a.length()==5);List(a.length()) { a.getJSONObject(it) } }
            val items=raw.mapIndexed { n,q ->
                val kind=ExerciseKind.valueOf(q.getString("kind"))
                val options=q.optJSONArray("options")?.let(StudyCodec::strings).orEmpty()
                val accepted=StudyCodec.strings(q.getJSONArray("accepted"))
                val correct=q.optInt("correctIndex",-1)
                require(accepted.isNotEmpty() && accepted.all { it.isNotBlank() })
                require(kind!=ExerciseKind.FLASHCARD)
                if(kind in setOf(ExerciseKind.CHOICE,ExerciseKind.LISTEN)) require(options.distinct().size==4 && correct in options.indices && options[correct] in accepted)
                require(q.getString("locale").startsWith("${course.language}-"))
                if(course==StudyCourse.ENGLISH && level.startsWith("B")) require(!q.optString("helpPt").isBlank())
                val itemId = if (course.fromPreview) q.getString("id").also { require(it.startsWith("$id-")) } else "course:$id:$n"
                StudyItem(itemId,kind,q.getString("prompt"),q.getString("reference"),accepted,options,correct,
                    q.getString("explanation"),title,speakText=q.optString("speakText").takeIf { it.isNotBlank() && it!="null" },
                    language=course.language,locale=q.getString("locale"),context=q.getString("context"),objective=q.optString("answerObjective").ifBlank { objective },curriculumVersion=version,sourceRefs=refs,courseId=course.id,helpPt=q.optString("helpPt").takeIf {it.isNotBlank()},comprehension=true,
                    semanticCorrection=level in listOf("A1","A2") && kind==ExerciseKind.TEXT && q.optBoolean("semanticCorrection"))
            }
            if (!course.fromPreview) {
                val a=j.getJSONObject("application")
                val rubric=StudyCodec.strings(a.getJSONArray("rubric"));require(rubric.size==4)
                val modality=a.getString("modality");require(modality in setOf("TEXT","SPEECH"))
                tasks+=ApplicationTask("$id:application",id,title,course.language,level,a.getString("prompt"),a.getString("example"),
                    rubric,modality,a.getString("locale"),objective,version,refs,course.id)
            }
            CourseUnit(id,level,title,j.getString("description"),items,course.language,objective,refs,course.id,structured=true,editorialStatus=j.optString("editorialStatus").takeIf {it.isNotBlank()})
        }
        require(units.map { it.id }.distinct().size==units.size)
        if (course.fromPreview) require(units.flatMap { it.items }.map { it.id }.toSet().size == units.sumOf { it.items.size })
        return CourseBank(units,tasks)
    }
}
