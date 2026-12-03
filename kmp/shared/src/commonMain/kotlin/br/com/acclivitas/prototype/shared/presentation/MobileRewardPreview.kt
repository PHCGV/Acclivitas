package br.com.acclivitas.prototype.shared.presentation

import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.data.StudySession

data class MobileRewardPreview(val amountMs: Long, val alreadyGranted: Boolean, val detail: String)

/** The same mobile identity is used by the station CTA and its preview. */
fun mobileResumableSession(snapshot: StudySnapshot, lessonId: String, courseVersion: String? = null): StudySession? =
    snapshot.activeSession?.takeIf {
        it.preparation?.mobileLesson?.version == 1 && it.sourceKind == "LESSON" && it.sourceId == lessonId &&
            !it.isResultReady && it.profile == snapshot.budget.profile && it.generation == snapshot.budget.generation &&
            it.countForBalance && it.originAppId == null && (courseVersion == null || it.courseVersion == courseVersion)
    }

/** Presentation only: opening the lesson never reserves or grants time. */
fun mobileRewardPreview(snapshot: StudySnapshot, lessonId: String, courseVersion: String? = null): MobileRewardPreview {
    return rewardPreview(snapshot, mobileResumableSession(snapshot, lessonId, courseVersion))
}

fun curriculumResumableSession(snapshot: StudySnapshot, lessonId: String, courseId: String,
    courseVersion: String, originAppId: String? = null): StudySession? = snapshot.sessions.firstOrNull {
    it.sourceKind == "LESSON" && it.sourceId == lessonId && it.courseId == courseId && it.courseVersion == courseVersion &&
        !it.isResultReady && it.profile == snapshot.budget.profile && it.generation == snapshot.budget.generation &&
        it.countForBalance && it.originAppId == originAppId
}

fun curriculumRewardPreview(snapshot: StudySnapshot, lessonId: String, courseId: String,
    courseVersion: String, originAppId: String? = null): MobileRewardPreview = rewardPreview(snapshot,
        curriculumResumableSession(snapshot, lessonId, courseId, courseVersion, originAppId))

private fun rewardPreview(snapshot: StudySnapshot, pending: StudySession?): MobileRewardPreview {
    val budget = snapshot.budget
    if (pending != null && pending.grantedMs > 0) return MobileRewardPreview(pending.grantedMs, true,
        "Tempo já conquistado nesta lição. Continue a revisão; ela não concede outro bônus.")
    if (pending?.isCompleted == true) return MobileRewardPreview(0, false,
        pending.bonusIneligibleReason ?: "Esta tentativa não atingiu 4 acertos nas 5 primeiras respostas. Continue a revisão.")
    if (budget.rewardCount >= 6) return MobileRewardPreview(0, false, "O limite de 6 bônus deste período foi atingido. Você pode continuar estudando.")
    if (pending != null && !pending.rewardEligible) return MobileRewardPreview(0, false,
        pending.bonusIneligibleReason ?: "Esta sessão não concede bônus de tempo.")
    return MobileRewardPreview(budget.profile.bonusMs, false,
        "Conquiste este tempo com 4 acertos nas 5 primeiras respostas. Os limites são conferidos novamente ao concluir.")
}
