package br.com.acclivitas.prototype.shared.data

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.GuidedProgressEntity
import br.com.acclivitas.prototype.shared.data.db.GuidedReflectionEntity
import br.com.pausa.core.Profile

sealed interface GuidedTarget {
    data class Foundation(val language: String) : GuidedTarget
    data class Lesson(val lessonId: String) : GuidedTarget
}

data class GuidedState(
    val profile: Profile, val target: GuidedTarget, val progressKey: String,
    val plan: GuidedPlan, val nextIndex: Int,
    val language: String? = null, val locale: String? = null,
) {
    val complete: Boolean get() = nextIndex >= plan.entries.size
}

data class GuidedAdvanceResult(val state: GuidedState, val correct: Boolean?, val feedback: String?)

data class CurriculumLessonContext(
    val course: CurriculumCourse, val unit: CurriculumUnit, val lesson: CurriculumLesson,
    val prerequisiteLessonId: String?,
)

suspend fun CurriculumCatalog.lessonContext(lessonId: String): CurriculumLessonContext {
    initialize()
    val course = courses.firstOrNull { c -> c.units.any { ref -> ref.lessons.any { it.id == lessonId } } }
        ?: throw IllegalArgumentException("Lição indisponível.")
    val reference = course.units.first { ref -> ref.lessons.any { it.id == lessonId } }
    val unit = unit(reference.id)
    val index = unit.lessons.indexOfFirst { it.id == lessonId }
    val previousUnit = course.units.filter { it.level == reference.level }.let { list ->
        list.getOrNull(list.indexOfFirst { it.id == reference.id } - 1)
    }
    return CurriculumLessonContext(course, unit, unit.lessons[index],
        unit.lessons.getOrNull(index - 1)?.id ?: previousUnit?.lessons?.lastOrNull()?.id)
}

/** Guided practice never creates a graded session, completion, progress score or bonus grant. */
class GuidedLearningRepository(
    private val database: AcclivitasDatabase,
    private val catalog: CurriculumCatalog,
    private val clock: StudyClock = defaultStudyClock(),
) {
    private val dao = database.dao()
    val applications = UnitApplicationRepository(database, catalog, clock)

    suspend fun load(profile: Profile, target: GuidedTarget): GuidedState {
        catalog.initialize()
        val course: CurriculumCourse
        val level: String
        val plan: GuidedPlan
        val locale: String
        when (target) {
            is GuidedTarget.Foundation -> {
                course = catalog.courses.firstOrNull { it.language == target.language }
                    ?: throw IllegalArgumentException("Idioma indisponível.")
                level = "A1"
                plan = catalog.foundations(target.language)
                locale = br.com.pausa.core.StudyLanguage.from(course.language).locale
            }
            is GuidedTarget.Lesson -> {
                val context = catalog.lessonContext(target.lessonId)
                course = context.course
                level = context.unit.level
                plan = context.lesson.guided
                locale = context.lesson.items.firstOrNull()?.locale ?: br.com.pausa.core.StudyLanguage.from(course.language).locale
            }
        }
        val key = listOf(course.id, course.version, course.language, level, plan.id, plan.version).joinToString("|")
        val index = dao.guidedProgress(profile.name, key)?.nextIndex ?: 0
        check(index in 0..plan.entries.size) { "Progresso guiado incompatível com esta versão." }
        return GuidedState(profile, target, key, plan, index, course.language, locale)
    }

    suspend fun pendingForLesson(profile: Profile, lessonId: String): GuidedState? {
        val context = catalog.lessonContext(lessonId)
        val targets = buildList {
            if (context.unit.level == "A1") add(GuidedTarget.Foundation(context.course.language))
            add(GuidedTarget.Lesson(lessonId))
        }
        for (target in targets) load(profile, target).takeIf { !it.complete }?.let { return it }
        return null
    }

    suspend fun advance(
        profile: Profile, target: GuidedTarget, entryId: String,
        choiceIndex: Int? = null, reflection: String? = null, expectedPlanVersion: String? = null,
    ): GuidedAdvanceResult {
        val loaded = load(profile, target)
        check(expectedPlanVersion == null || expectedPlanVersion == loaded.plan.version) { "A preparação mudou. Abra-a novamente." }
        return database.useWriterConnection { connection ->
            connection.immediateTransaction {
                check(dao.settings()?.activeProfile == profile.name) { "O modo de estudo mudou. Abra a preparação novamente." }
                val index = dao.guidedProgress(profile.name, loaded.progressKey)?.nextIndex ?: 0
                val state = loaded.copy(nextIndex = index)
                val entry = state.plan.entries.getOrNull(index)
                    ?: return@immediateTransaction GuidedAdvanceResult(state, null, null)
                // A repeated command for an already completed entry has no effect.
                if (entry.id != entryId) return@immediateTransaction GuidedAdvanceResult(state, null, null)
                val question = entry.question
                val correct = if (question != null) {
                    require(choiceIndex != null && choiceIndex in question.options.indices) { "Escolha uma resposta." }
                    question.options[choiceIndex] == question.answer
                } else null
                if (correct == false) return@immediateTransaction GuidedAdvanceResult(state, false, question?.feedback)
                if (entry.productionPrompt != null) {
                    require(!reflection.isNullOrBlank() && reflection.length <= 10_000) { "Escreva sua prática antes de continuar." }
                    dao.saveGuidedReflection(GuidedReflectionEntity(profile.name, state.progressKey, entry.id, reflection, clock.nowMillis()))
                }
                dao.saveGuidedProgress(GuidedProgressEntity(profile.name, state.progressKey, index + 1, clock.nowMillis()))
                GuidedAdvanceResult(state.copy(nextIndex = index + 1), correct, question?.feedback)
            }
        }
    }

    /** Called inside the study repository's write transaction after loading the immutable plans. */
    internal suspend fun requireReadyLocked(profile: Profile, requirements: List<GuidedState>, context: CurriculumLessonContext) {
        requirements.forEach { state ->
            val index = dao.guidedProgress(profile.name, state.progressKey)?.nextIndex ?: 0
            check(index >= state.plan.entries.size) { "Conclua a preparação antes de iniciar a avaliação." }
        }
        val prerequisite = context.prerequisiteLessonId ?: return
        check(dao.curriculumCompletions(profile.name).any {
            it.courseId == context.course.id && it.courseVersion == context.course.version && it.lessonId == prerequisite
        }) { "Conclua a lição anterior antes de avançar." }
    }
}
