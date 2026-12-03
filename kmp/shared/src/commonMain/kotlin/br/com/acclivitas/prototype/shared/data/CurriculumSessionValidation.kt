package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.AnswerEntity
import br.com.acclivitas.prototype.shared.data.db.SessionEntity
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem

/** Facts come from the owned database rows, never from a UI cursor. */
internal fun curriculumSessionFacts(session: SessionEntity, preparation: StudyPreparation,
    items: List<StudyItem>, answers: List<AnswerEntity>): MobileCurriculumFacts {
    val presentation = checkNotNull(preparation.mobilePresentation) { "Apresentação da lição indisponível." }
    check(session.sourceKind == "LESSON") { "Esta apresentação pertence a uma lição." }
    return MobileCurriculumFacts(MobileCurriculumScope(session.id, session.profile, session.generation,
        checkNotNull(session.courseId), checkNotNull(session.courseVersion), checkNotNull(session.language),
        checkNotNull(session.sourceId), presentation.contentHash), items.map { it.id }, answers.map { it.itemId },
        answers.filter { !it.correct }.map { it.itemId }, session.completedAtMs != null,
        session.feedbackAcknowledgedCount, items.filter { it.kind in listOf(ExerciseKind.SPEAK, ExerciseKind.LISTEN) && br.com.pausa.core.StudyRules.forWrittenStudy(it) != null }.map { it.id }.toSet())
}

/** Nullable fields are a pair. Historical preparations with neither field retain their own reader. */
internal fun validateCurriculumSession(session: SessionEntity, preparation: StudyPreparation?,
    items: List<StudyItem>, answers: List<AnswerEntity>): MobileCurriculumProgress? {
    if (preparation?.mobilePresentation == null && preparation?.mobileProgress == null) return null
    val presentation = checkNotNull(preparation?.mobilePresentation) { "Apresentação incompleta. Seu histórico foi preservado." }
    val progress = checkNotNull(preparation.mobileProgress) { "Etapa incompleta. Seu histórico foi preservado." }
    check(preparation.mobileLesson == null) { "Formato de apresentação incompatível." }
    MobileCurriculum.validate(presentation, progress, curriculumSessionFacts(session, preparation, items, answers), ::curriculumSha256)
    check(progress.phase != MobileCurriculumPhase.QUESTION || answers.size == session.feedbackAcknowledgedCount) {
        "Confirme a correção antes de continuar."
    }
    return progress
}

internal fun requireCurriculumQuestion(session: SessionEntity, preparation: StudyPreparation?,
    items: List<StudyItem>, answers: List<AnswerEntity>) {
    validateCurriculumSession(session, preparation, items, answers)?.let {
        check(it.phase == MobileCurriculumPhase.QUESTION && answers.size == it.acknowledgedCount) {
            "Confirme a correção antes de abrir a próxima questão."
        }
    }
}
