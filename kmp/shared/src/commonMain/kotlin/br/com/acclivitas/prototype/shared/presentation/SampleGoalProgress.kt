package br.com.acclivitas.prototype.shared.presentation

import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.StudySnapshot

/**
 * Authoritative fixed/cumulative progress (0 or 1) for the sample A1 lesson in the active profile.
 * Persisted completions survive cycle/day resets and stay isolated per profile.
 */
internal fun countSampleLessonGoalProgress(snapshot: StudySnapshot): Int {
    val activeProfile = snapshot.budget.profile
    val hasCompletion = snapshot.completions.any { completion ->
        completion.profile == activeProfile &&
            completion.lessonId == PrototypeSampleCatalog.DEFAULT_LESSON_ID
    }
    return if (hasCompletion) 1 else 0
}
