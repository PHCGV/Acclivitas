package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.resources.Res
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.resources.ExperimentalResourceApi

@Serializable
enum class CandidateTaskFormat { CHOICE, SHORT, GAP, COPY }

@Serializable
enum class CandidateModality { READING, WRITING }

@Serializable
enum class CandidateTaskStage { GUIDED, RECOVERY, APPLICATION, REVIEW }

@Serializable
data class CandidateReview(
    val kind: String,
    val observedIntervalRequired: Boolean,
    val intermediateExposureMustBeReported: Boolean,
    val sameSemanticFamilyIsIntentional: Boolean,
    val requestedDelayDays: Int,
    val newResearchForm: Boolean,
    val changesExistingScheduler: Boolean,
)

@Serializable
data class CandidatePrompt(
    val id: String,
    val familyId: String,
    val objectiveIds: List<String>,
    val stage: CandidateTaskStage,
    val format: CandidateTaskFormat,
    val mode: String,
    val evidence: JsonObject,
    val plannedModality: CandidateModality,
    val effectiveModality: CandidateModality,
    val knowledgeUsedIds: List<String>,
    val assessedKnowledgeIds: List<String>,
    val promptPt: String,
    val scenarioPt: String,
    val stimulusText: String,
    val stimulusLanguage: String,
    val responseLanguage: String,
    val options: List<String> = emptyList(),
    val optionIds: List<String> = emptyList(),
    val maxCharacters: Int? = null,
    val inputPolicy: JsonObject? = null,
    val writingReadiness: JsonObject? = null,
    val review: CandidateReview? = null,
)

@Serializable
data class CandidateBlock(val language: String, val text: String)

@Serializable
data class CandidateExposure(
    val contentId: String,
    val familyId: String,
    val intent: String,
    val effect: String,
    val level: Int,
    val scope: String,
)

@Serializable
data class CandidateTeaching(
    val id: String,
    val title: String,
    val objectiveIds: List<String>,
    val blocks: List<CandidateBlock>,
    val introducedKnowledgeIds: List<String>,
    val exposures: List<CandidateExposure>,
    val scriptIntroduction: JsonObject? = null,
)

@Serializable
data class CandidateRouteGroup(val id: String, val taskIds: List<String>, val defaultTaskId: String)

@Serializable
data class CandidateSynthesis(
    val id: String,
    val familyId: String,
    val objectiveIds: List<String>,
    val promptPt: String,
    val scenarioPt: String,
    val criteria: List<String>,
    val model: List<CandidateBlock>,
    val exposures: List<JsonObject>,
)

@Serializable
data class CandidateSynthesisEntry(
    val synthesisId: String,
    val afterTaskId: String,
    val labelPt: String,
    val explicitActionRequired: Boolean,
    val autoSubmit: Boolean,
)

sealed interface CandidateSupportAccess {
    data class RevealRequired(val title: String, val notice: String, val actionLabel: String) : CandidateSupportAccess
    data class Available(
        val title: String,
        val blocks: List<CandidateBlock>,
        val exposures: List<CandidateExposure>,
        val nextLevel: Int?,
    ) : CandidateSupportAccess
}

@Serializable
internal data class CandidateSupport(
    val view: Int,
    val title: String,
    val blocks: List<CandidateBlock>,
    val exposures: List<CandidateExposure>,
    val nextLevel: Int?,
    val explicitSolutionRevealRequired: Boolean = false,
    val preRevealNoticePt: String? = null,
    val actionLabelPt: String? = null,
)

@Serializable
internal data class CandidateTaskResource(val initial: CandidatePrompt, val supports: List<CandidateSupport>)

@Serializable
internal data class CandidateUnitResource(
    val routes: List<JsonObject>,
    val candidateVersion: String,
    val contentHash: String,
    val unitId: String,
    val language: String,
    val humanReviewed: Boolean,
    val navigationContractVersion: Int,
    val sequence: List<String>,
    val reviewIds: List<String>,
    val optionalReviewIds: List<String>,
    val optionalPracticeIds: List<String>,
    val alternativeRouteGroups: List<CandidateRouteGroup>,
    val schedulePt: String,
    val contents: Map<String, CandidateTeaching>,
    val tasks: Map<String, CandidateTaskResource>,
    val synthesisEntry: CandidateSynthesisEntry,
    val synthesis: CandidateSynthesis,
    val writingReadiness: JsonObject? = null,
)

/** Candidate content has its own identity and is never a StudyCatalogEntry. */
class CompetencyCandidateUnit internal constructor(private val data: CandidateUnitResource) {
    val routes get() = data.routes
    val unitId get() = data.unitId
    val language get() = data.language
    val candidateVersion get() = data.candidateVersion
    val contentHash get() = data.contentHash
    val sequence get() = data.sequence
    val reviewIds get() = data.reviewIds
    val optionalReviewIds get() = data.optionalReviewIds
    val optionalPracticeIds get() = data.optionalPracticeIds
    val alternatives get() = data.alternativeRouteGroups
    val schedule get() = data.schedulePt
    val synthesis get() = data.synthesis
    val synthesisEntry get() = data.synthesisEntry
    val writingReadiness get() = data.writingReadiness

    fun prompt(id: String): CandidatePrompt? = data.tasks[id]?.initial

    fun teaching(id: String): CandidateTeaching? = data.contents[id]

    fun support(id: String, level: Int, explicitReveal: Boolean = false): CandidateSupportAccess? {
        val part = data.tasks[id]?.supports?.firstOrNull { it.view == level } ?: return null
        if (part.explicitSolutionRevealRequired && !explicitReveal) {
            return CandidateSupportAccess.RevealRequired(part.title, requireNotNull(part.preRevealNoticePt), requireNotNull(part.actionLabelPt))
        }
        return CandidateSupportAccess.Available(part.title, part.blocks, part.exposures, part.nextLevel)
    }
}

@Serializable
private data class CandidateManifest(val schemaVersion: Int, val units: List<CandidateUnitRef>)

@Serializable
private data class CandidateUnitRef(
    val language: String,
    val resource: String,
    val unitId: String,
    val candidateVersion: String,
    val contentHash: String,
    val sha256: String,
)

/** The manifest is loaded on first use. Hold only the last requested candidate. */
class PackagedCompetencyCandidateCatalog(
    private val readResource: suspend (String) -> String = ::readCompetencyCandidateResource,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var manifest: CandidateManifest? = null
    private var cached: CompetencyCandidateUnit? = null

    suspend fun unit(language: String): CompetencyCandidateUnit? = mutex.withLock {
        cached?.takeIf { it.language == language }?.let { return@withLock it }
        val current = manifest ?: loadManifest().also { manifest = it }
        val ref = current.units.firstOrNull { it.language == language } ?: return@withLock null
        val raw = readPackaged(ref.resource)
        require(curriculumSha256(raw) == ref.sha256) { "Conteúdo candidato corrompido." }
        val data = json.decodeFromString<CandidateUnitResource>(raw)
        require(data.language == language && data.unitId == ref.unitId && data.candidateVersion == ref.candidateVersion &&
            data.contentHash == ref.contentHash) { "Identidade do pacote candidato incompatível." }
        data.validate()
        CompetencyCandidateUnit(data).also { cached = it }
    }

    private suspend fun loadManifest(): CandidateManifest {
        val decoded = json.decodeFromString<CandidateManifest>(readPackaged("manifest.json"))
        val language = Regex("[a-z]{2}")
        val digest = Regex("[0-9a-f]{64}")
        require(decoded.schemaVersion == 1 && decoded.units.isNotEmpty()) { "Versão de catálogo candidato incompatível." }
        require(decoded.units.map { it.language }.distinct().size == decoded.units.size)
        require(decoded.units.all { language.matches(it.language) && it.resource == "${it.language}.json" &&
            digest.matches(it.sha256) && digest.matches(it.contentHash) })
        return decoded
    }

    private suspend fun readPackaged(path: String): String = try {
        readResource(path)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        throw IllegalArgumentException("Conteúdo candidato indisponível. Tente abrir novamente.", failure)
    }
}

private fun CandidateUnitResource.validate() {
    require(navigationContractVersion == 1 && !humanReviewed)
    require(contents.all { (id, content) -> id == content.id && id !in tasks })
    require(tasks.all { (id, task) ->
        val prompt = task.initial
        id == prompt.id && task.supports.map { it.view } == listOf(1, 2, 3, 4) &&
            task.supports.all { part ->
                val revealsSolution = part.exposures.any { it.scope == "OPPORTUNITY" && it.effect == "SOLUTION" }
                revealsSolution == part.explicitSolutionRevealRequired && (!revealsSolution ||
                    !part.preRevealNoticePt.isNullOrBlank() && !part.actionLabelPt.isNullOrBlank())
            } &&
            (prompt.format != CandidateTaskFormat.CHOICE || prompt.options.size >= 2 &&
                prompt.options.size == prompt.optionIds.size && prompt.optionIds.distinct().size == prompt.optionIds.size)
    })
    val mainIds = sequence.toSet()
    require(sequence.isNotEmpty() && sequence.size == mainIds.size && mainIds.all { it in contents || it in tasks })
    val reviews = reviewIds + optionalReviewIds
    require(reviews.distinct().size == reviews.size && reviews.none { it in mainIds || it in optionalPracticeIds })
    require(reviews.toSet() == tasks.values.filter { it.initial.review != null }.map { it.initial.id }.toSet())
    require(reviews.all { id ->
        val prompt = tasks.getValue(id).initial
        val review = requireNotNull(prompt.review)
        prompt.stage == CandidateTaskStage.REVIEW && prompt.format != CandidateTaskFormat.COPY &&
            review.requestedDelayDays > 0 && !review.newResearchForm && !review.changesExistingScheduler
    })
    require(optionalPracticeIds.distinct().size == optionalPracticeIds.size &&
        optionalPracticeIds.all { it in tasks && it !in mainIds })
    require(alternativeRouteGroups.map { it.id }.distinct().size == alternativeRouteGroups.size)
    val alternatives = alternativeRouteGroups.flatMap { it.taskIds }
    require(alternatives.distinct().size == alternatives.size && alternatives.all { it in tasks })
    require(alternativeRouteGroups.all { group ->
        group.taskIds.size >= 2 && group.defaultTaskId in group.taskIds && group.defaultTaskId in mainIds &&
            group.taskIds.count { it in mainIds } == 1 &&
            group.taskIds.map { tasks.getValue(it).initial.familyId }.distinct().size == 1 &&
            group.taskIds.all { it !in optionalPracticeIds && tasks.getValue(it).initial.stage == CandidateTaskStage.APPLICATION }
    })
    require(synthesisEntry.explicitActionRequired && !synthesisEntry.autoSubmit &&
        synthesisEntry.synthesisId == synthesis.id && synthesisEntry.afterTaskId == sequence.last())
}

@OptIn(ExperimentalResourceApi::class)
private suspend fun readCompetencyCandidateResource(path: String): String =
    Res.readBytes("files/competency-candidates/$path").decodeToString()
