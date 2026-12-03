package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.resources.Res
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.jetbrains.compose.resources.ExperimentalResourceApi

@Serializable
data class CurriculumManifest(val schemaVersion: Int, val catalogVersion: String, val courses: List<CurriculumCourse>)

@Serializable
data class CurriculumCourse(
    val id: String, val version: String, val language: String, val label: String,
    val foundationResource: String, val sourcePath: String, val sourceSha256: String,
    val units: List<CurriculumUnitReference>, val foundationSha256: String? = null,
)

@Serializable
data class CurriculumUnitReference(
    val id: String, val level: String, val title: String, val resource: String, val sha256: String,
    val lessons: List<CurriculumLessonReference>,
)

@Serializable
data class CurriculumLessonReference(val id: String, val title: String, val checkpoint: Boolean)

@Serializable
data class GuidedQuestion(val prompt: String, val options: List<String>, val answer: String, val feedback: String)

@Serializable
data class GuidedEntry(
    val id: String, val phase: String, val title: String, val note: String,
    val examples: List<List<String>> = emptyList(), val vocabulary: List<List<String>> = emptyList(), val question: GuidedQuestion? = null,
    val productionPrompt: String? = null, val composition: List<String> = emptyList(),
    val exploration: JsonElement? = null,
    val writingStage: String? = null, val writingAlphabet: Boolean = false,
    val readingAid: String? = null, val readingAidCollapsed: Boolean = false,
)

@Serializable
data class GuidedPlan(val id: String, val version: String, val checkpoint: Boolean = false, val entries: List<GuidedEntry>, val practice: List<SkillPracticePlan> = emptyList())

@Serializable
data class CurriculumLesson(
    val id: String, val title: String, val checkpoint: Boolean, val items: List<StudyItem>,
    val preparation: StudyPreparation? = null, val guided: GuidedPlan,
)

@Serializable
data class CurriculumApplication(val prompt: String, val example: String, val rubric: List<String>)

@Serializable
data class CurriculumUnit(
    val id: String, val courseId: String, val version: String, val language: String, val level: String,
    val title: String, val objective: String, val description: String, val editorialStatus: String,
    val sources: List<JsonElement>, val lessons: List<CurriculumLesson>,
    val references: List<JsonElement> = emptyList(), val application: CurriculumApplication? = null,
    val practice: List<SkillPracticePlan> = emptyList(),
)

interface CurriculumCatalog : StudyCatalog {
    val courses: List<CurriculumCourse>
    suspend fun unit(id: String): CurriculumUnit
    suspend fun foundations(language: String): GuidedPlan
    suspend fun competencyCandidate(language: String): CompetencyCandidateUnit? = null
}

/** Immutable metadata and a bounded two-unit cache. Reads happen outside database transactions. */
class PackagedCurriculumCatalog(
    private val readResource: suspend (String) -> String = ::readCurriculumResource,
) : CurriculumCatalog {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val manifest = MutableStateFlow<CurriculumManifest?>(null)
    private val cached = MutableStateFlow<Map<String, CurriculumUnit>>(emptyMap())
    private val candidates = PackagedCompetencyCandidateCatalog()
    override val courses: List<CurriculumCourse> get() = manifest.value?.courses.orEmpty()
    override suspend fun competencyCandidate(language: String): CompetencyCandidateUnit? = candidates.unit(language)

    private suspend fun readPackaged(path: String): String = try {
        readResource(path)
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (failure: Exception) { throw IllegalArgumentException("Conteúdo indisponível. Tente abrir novamente.", failure) }

    override suspend fun initialize() {
        if (manifest.value != null) return
        mutex.withLock {
            if (manifest.value != null) return@withLock
            val decoded = json.decodeFromString<CurriculumManifest>(readPackaged("manifest.json"))
            require(decoded.schemaVersion == 1) { "Versão de catálogo incompatível." }
            require(decoded.courses.map { it.id }.distinct().size == decoded.courses.size)
            require(decoded.courses.flatMap { it.units }.map { it.id }.let { it.distinct().size == it.size })
            manifest.value = decoded
        }
    }

    override suspend fun unit(id: String): CurriculumUnit {
        initialize()
        cached.value[id]?.let { return it }
        return mutex.withLock {
            cached.value[id]?.let { return@withLock it }
            val course = courses.firstOrNull { course -> course.units.any { it.id == id } }
                ?: throw IllegalArgumentException("Unidade indisponível: $id")
            val ref = course.units.first { it.id == id }
            require(ref.resource == "units/$id.json" && id.matches(Regex("[a-zA-Z0-9_-]+")))
            val raw = readPackaged(ref.resource)
            require(curriculumSha256(raw) == ref.sha256) { "Conteúdo da unidade corrompido. Tente abrir novamente." }
            val unit = json.decodeFromString<CurriculumUnit>(raw)
            require(unit.id == id && unit.courseId == course.id && unit.version == course.version && unit.language == course.language) {
                "Identidade do pacote de conteúdo incompatível."
            }
            require(unit.level == ref.level && unit.lessons.map { it.id } == ref.lessons.map { it.id })
            require(unit.lessons.zip(ref.lessons).all { (lesson, expected) -> lesson.checkpoint == expected.checkpoint })
            require(unit.lessons.flatMap { it.items }.all { it.language == course.language && it.courseId == course.id })
            require(unit.lessons.all { lesson -> lesson.items.size == 5 && lesson.items.map { it.id }.distinct().size == 5 })
            cached.value = (cached.value.filterKeys { it != id }.toList().takeLast(1) + (id to unit)).toMap()
            unit
        }
    }

    override suspend fun foundations(language: String): GuidedPlan {
        initialize()
        val course = courses.firstOrNull { it.language == language }
            ?: throw IllegalArgumentException("Idioma indisponível.")
        require(course.foundationResource == "foundations/$language.json")
        val raw = readPackaged(course.foundationResource)
        require(course.foundationSha256 != null && curriculumSha256(raw) == course.foundationSha256) {
            "Conteúdo dos fundamentos corrompido. Tente abrir novamente."
        }
        return json.decodeFromString(raw)
    }

    override suspend fun loadEntry(source: StudySource): StudyCatalogEntry? {
        PrototypeSampleCatalog.findEntry(source)?.takeIf { source != StudySource.Review }?.let { return it }
        if (source !is StudySource.Lesson) return null
        initialize()
        val unitId = source.id.substringBeforeLast(':', "")
        if (courses.none { c -> c.units.any { it.id == unitId } }) return null
        return unit(unitId).entry(source)
    }

    override fun findEntry(source: StudySource): StudyCatalogEntry? {
        PrototypeSampleCatalog.findEntry(source)?.takeIf { source != StudySource.Review }?.let { return it }
        if (source !is StudySource.Lesson) return null
        return cached.value[source.id.substringBeforeLast(':', "")]?.entry(source)
    }

    private fun CurriculumUnit.entry(source: StudySource.Lesson): StudyCatalogEntry? {
        val lesson = lessons.firstOrNull { it.id == source.id } ?: return null
        return StudyCatalogEntry(source, courseId, version, language, "$title · ${lesson.title}",
            EvaluationMode.VERIFIED, lesson.items, lesson.preparation)
    }
}

@OptIn(ExperimentalResourceApi::class)
private suspend fun readCurriculumResource(path: String): String =
    Res.readBytes("files/curriculum/$path").decodeToString()

/** Integrity check of bundled UTF-8 content, not an authenticity signature. */
internal expect fun curriculumSha256(value: String): String
