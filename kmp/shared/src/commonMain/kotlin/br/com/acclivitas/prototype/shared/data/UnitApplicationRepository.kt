package br.com.acclivitas.prototype.shared.data

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.GuidedReflectionEntity
import br.com.pausa.core.Profile
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class UnitApplicationResponse(val text: String = "", val checkedCriteria: Set<Int> = emptySet())
data class UnitApplicationState(
    val unit: CurriculumUnit, val application: CurriculumApplication,
    val progressKey: String, val response: UnitApplicationResponse, val saved: Boolean,
)

/** Unit productions reuse isolated reflections, never assessments or time rewards. */
class UnitApplicationRepository(
    private val database: AcclivitasDatabase, private val catalog: CurriculumCatalog,
    private val clock: StudyClock,
) {
    private val dao = database.dao()
    private val json = Json { encodeDefaults = true }
    private val entryId = "unit-application"

    suspend fun load(profile: Profile, unitId: String): UnitApplicationState {
        val unit = catalog.unit(unitId)
        val application = requireNotNull(unit.application) { "Esta unidade não tem produção disponível." }
        requireCompleted(profile, unit)
        val version = curriculumSha256(json.encodeToString(application))
        val key = "${unit.courseId}|${unit.version}|${unit.id}|application|$version"
        val saved = dao.guidedReflection(profile.name, key, entryId)
        return UnitApplicationState(unit, application, key,
            saved?.let { json.decodeFromString<UnitApplicationResponse>(it.text) } ?: UnitApplicationResponse(), saved != null)
    }

    suspend fun save(profile: Profile, unitId: String, response: UnitApplicationResponse, expectedProgressKey: String): UnitApplicationState {
        val state = load(profile, unitId)
        check(state.progressKey == expectedProgressKey) { "A produção mudou. Abra-a novamente." }
        require(response.text.isNotBlank() && response.text.length <= 10_000) { "Escreva sua produção antes de salvar." }
        require(response.checkedCriteria.all { it in state.application.rubric.indices }) { "Critério de autoavaliação inválido." }
        database.useWriterConnection { connection -> connection.immediateTransaction {
            check(dao.settings()?.activeProfile == profile.name) { "O modo de estudo mudou. Abra a produção novamente." }
            requireCompleted(profile, state.unit)
            dao.saveGuidedReflection(GuidedReflectionEntity(profile.name, state.progressKey, entryId,
                json.encodeToString(response), clock.nowMillis()))
        } }
        return state.copy(response = response, saved = true)
    }

    private suspend fun requireCompleted(profile: Profile, unit: CurriculumUnit) {
        val completed = dao.curriculumCompletions(profile.name).filter {
            it.courseId == unit.courseId && it.courseVersion == unit.version
        }.map { it.lessonId }.toSet()
        check(unit.lessons.all { it.id in completed }) { "Conclua as lições e o checkpoint desta unidade antes de aplicar." }
    }
}
