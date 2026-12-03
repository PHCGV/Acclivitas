package br.com.acclivitas.prototype.shared.presentation

import br.com.acclivitas.prototype.shared.data.CurriculumCourse
import br.com.acclivitas.prototype.shared.data.CurriculumLessonReference
import br.com.acclivitas.prototype.shared.data.StudySnapshot

fun nextCurriculumLesson(course: CurriculumCourse, level: String, snapshot: StudySnapshot): CurriculumLessonReference? {
    val completed = snapshot.completions.filter { it.courseVersion == course.version }.map { it.lessonId }.toSet()
    return course.units.filter { it.level == level }.flatMap { it.lessons }.firstOrNull { it.id !in completed }
}

fun isCurriculumLessonUnlocked(course: CurriculumCourse, lessonId: String, snapshot: StudySnapshot): Boolean {
    val unit = course.units.firstOrNull { ref -> ref.lessons.any { it.id == lessonId } } ?: return false
    val sequence = course.units.filter { it.level == unit.level }.flatMap { it.lessons }
    val index = sequence.indexOfFirst { it.id == lessonId }
    return index == 0 || snapshot.completions.any {
        it.courseVersion == course.version && it.lessonId == sequence[index - 1].id
    }
}
