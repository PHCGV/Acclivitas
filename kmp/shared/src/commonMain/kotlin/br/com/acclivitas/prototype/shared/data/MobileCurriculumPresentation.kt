package br.com.acclivitas.prototype.shared.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class MobileCurriculumCoverage(
    val guidedEntries: Int, val vocabularyEntries: Int, val lexicalItems: Int, val curatedReadingEntries: Int,
)

/** Metadata only. Guided/foundations remain outside the graded session. */
@Serializable
data class MobileCurriculumPresentation(
    val schemaVersion: Int,
    val courseId: String, val courseVersion: String, val language: String, val level: String,
    val unitId: String, val lessonId: String, val checkpoint: Boolean, val title: String, val objective: String,
    val orderedItemIds: List<String>, val coverage: MobileCurriculumCoverage, val contentHash: String,
)

@Serializable
data class MobileCurriculumScope(
    val sessionId: String, val profile: String, val generation: String,
    val courseId: String, val courseVersion: String, val language: String, val lessonId: String,
    val presentationHash: String,
)

@Serializable
enum class MobileCurriculumPhase { QUESTION, FEEDBACK, REVIEW, REVIEW_FEEDBACK, RESULT }

@Serializable
data class MobileCurriculumProgress(
    val schemaVersion: Int, val scope: MobileCurriculumScope, val revision: Int = 0,
    val phase: MobileCurriculumPhase = MobileCurriculumPhase.QUESTION,
    val acknowledgedCount: Int = 0,
    val reviewItemIds: List<String> = emptyList(), val reviewIndex: Int = 0,
    val reviewWrittenAlternative: Boolean = false, val reviewCorrect: Boolean? = null,
)

/** Build from the real session/answers on every call; never accept these facts from UI/storage cursor. */
data class MobileCurriculumFacts(
    val scope: MobileCurriculumScope, val orderedItemIds: List<String>,
    val answeredItemIds: List<String>, val incorrectItemIds: List<String>,
    val completed: Boolean, val acknowledgedCount: Int, val writtenAlternativeItemIds: Set<String> = emptySet(),
)

sealed interface MobileCurriculumCommand {
    data object AnswerRecorded : MobileCurriculumCommand
    /** Only the repository may send this, after evaluating a real review response. */
    data class ReviewRecorded(val itemId: String, val correct: Boolean) : MobileCurriculumCommand
    data class UseWrittenReview(val itemId: String) : MobileCurriculumCommand
    data object Next : MobileCurriculumCommand
}

/** Apply acknowledgeItemId and progress in the SAME transaction, or persist neither. */
data class MobileCurriculumTransition(val progress: MobileCurriculumProgress, val acknowledgeItemId: String? = null)

object MobileCurriculum {
    private val encoding = Json { encodeDefaults = true }
    private val digestPattern = Regex("[0-9a-f]{64}")

    /** sha256 is a deterministic pure UTF-8 digest port; use ::curriculumSha256 in the integrator. */
    fun fromContext(context: CurriculumLessonContext, sha256: (String) -> String): MobileCurriculumPresentation {
        val (course, unit, lesson) = context
        require(course.id == unit.courseId && course.version == unit.version && course.language == unit.language) { "CONTEXT_IDENTITY" }
        val unitRef = requireNotNull(course.units.singleOrNull { it.id == unit.id }) { "UNIT_MEMBERSHIP" }
        require(unitRef.level == unit.level && unitRef.title == unit.title) { "UNIT_REFERENCE" }
        val lessonRef = requireNotNull(unitRef.lessons.singleOrNull { it.id == lesson.id }) { "LESSON_MEMBERSHIP" }
        require(unit.lessons.singleOrNull { it.id == lesson.id } == lesson && lessonRef.title == lesson.title &&
            lessonRef.checkpoint == lesson.checkpoint && lesson.guided.checkpoint == lesson.checkpoint) { "LESSON_REFERENCE" }
        require(lesson.items.all { it.language == course.language && it.courseId == course.id }) { "ITEM_IDENTITY" }
        val entries = lesson.guided.entries
        val p = MobileCurriculumPresentation(2, course.id, course.version, course.language, unit.level,
            unit.id, lesson.id, lesson.checkpoint, lesson.title, unit.objective, lesson.items.map { it.id },
            MobileCurriculumCoverage(entries.size, entries.count { it.vocabulary.isNotEmpty() },
                lesson.items.count { it.lexicalHints.isNotEmpty() }, entries.count { !it.readingAid.isNullOrBlank() }), "")
        validateMetadata(p)
        val hash = fingerprint(p, sha256)
        require(digestPattern.matches(hash)) { "DIGEST_FORMAT" }
        return p.copy(contentHash = hash)
    }

    private fun validateMetadata(p: MobileCurriculumPresentation) {
        require(p.schemaVersion == 2) { "PRESENTATION_SCHEMA" }
        require(listOf(p.courseId, p.courseVersion, p.unitId, p.lessonId, p.title, p.objective).all { it.isNotBlank() }) { "PRESENTATION_IDENTITY" }
        require(p.language in listOf("en", "es", "fr", "it", "de", "ja", "ko") && p.level in listOf("A1", "A2", "B1", "B2")) { "LANGUAGE_LEVEL" }
        require(p.orderedItemIds.size == 5 && p.orderedItemIds.all { it.isNotBlank() } && p.orderedItemIds.distinct().size == 5) { "FIVE_UNIQUE_ITEMS" }
        val c = p.coverage
        require(c.guidedEntries >= 0 && c.vocabularyEntries in 0..c.guidedEntries &&
            c.curatedReadingEntries in 0..c.guidedEntries && c.lexicalItems in 0..5) { "COVERAGE" }
    }

    private fun fingerprint(p: MobileCurriculumPresentation, sha256: (String) -> String): String =
        sha256(encoding.encodeToString(p.copy(contentHash = "")))

    fun start(presentation: MobileCurriculumPresentation, facts: MobileCurriculumFacts, sha256: (String) -> String): MobileCurriculumProgress {
        require(facts.answeredItemIds.isEmpty() && !facts.completed && facts.acknowledgedCount == 0) { "NEW_SESSION_REQUIRED" }
        return MobileCurriculumProgress(2, facts.scope).also { validate(presentation, it, facts, sha256) }
    }

    fun validate(presentation: MobileCurriculumPresentation, progress: MobileCurriculumProgress, facts: MobileCurriculumFacts, sha256: (String) -> String) {
        val p = presentation; val s = progress; val f = facts
        validateMetadata(p)
        require(digestPattern.matches(p.contentHash) && fingerprint(p, sha256) == p.contentHash) { "PRESENTATION_HASH" }
        require(s.schemaVersion == 2 && s.revision >= 0) { "PROGRESS_SCHEMA_REVISION" }
        require(s.scope == f.scope && f.scope.presentationHash == p.contentHash) { "SCOPE_HASH" }
        val scope = f.scope
        require(listOf(scope.sessionId, scope.profile, scope.generation).all { it.isNotBlank() } &&
            scope.courseId == p.courseId && scope.courseVersion == p.courseVersion && scope.language == p.language && scope.lessonId == p.lessonId) { "SESSION_IDENTITY" }
        require(f.orderedItemIds == p.orderedItemIds && f.writtenAlternativeItemIds.all { it in p.orderedItemIds }) { "SESSION_ITEMS" }
        val answered = f.answeredItemIds.size
        require(answered in 0..5 && f.answeredItemIds == p.orderedItemIds.take(answered)) { "ANSWER_PREFIX" }
        require(f.incorrectItemIds.distinct() == f.incorrectItemIds &&
            f.incorrectItemIds == f.answeredItemIds.filter { it in f.incorrectItemIds }) { "INCORRECT_IDS" }
        require(f.completed == (answered == 5) && f.acknowledgedCount in 0..answered && answered - f.acknowledgedCount in 0..1) { "COMPLETION_ACK" }
        require(s.acknowledgedCount == f.acknowledgedCount) { "ACK_NOT_COMMITTED" }
        when (s.phase) {
            MobileCurriculumPhase.QUESTION, MobileCurriculumPhase.FEEDBACK -> {
                require(s.reviewItemIds.isEmpty() && s.reviewIndex == 0 && !s.reviewWrittenAlternative && s.reviewCorrect == null) { "EARLY_REVIEW_STATE" }
                if (s.phase == MobileCurriculumPhase.FEEDBACK) require(answered > 0 && answered == f.acknowledgedCount + 1) { "FEEDBACK_REQUIRES_ANSWER" }
                else require(answered < 5 || answered == f.acknowledgedCount + 1) { "QUESTION_AFTER_COMPLETION" }
            }
            MobileCurriculumPhase.REVIEW, MobileCurriculumPhase.REVIEW_FEEDBACK, MobileCurriculumPhase.RESULT -> {
                require(f.completed && f.acknowledgedCount == 5 && s.reviewItemIds == f.incorrectItemIds) { "REVIEW_QUEUE" }
                if (s.phase == MobileCurriculumPhase.RESULT) {
                    require(s.reviewIndex == s.reviewItemIds.size && s.reviewCorrect == null && !s.reviewWrittenAlternative) { "RESULT_STATE" }
                } else {
                    require(s.reviewIndex in s.reviewItemIds.indices) { "REVIEW_INDEX" }
                    require((s.phase == MobileCurriculumPhase.REVIEW_FEEDBACK) == (s.reviewCorrect != null)) { "REVIEW_FEEDBACK_REQUIRED" }
                    require(!s.reviewWrittenAlternative || s.reviewItemIds[s.reviewIndex] in f.writtenAlternativeItemIds) { "WRITTEN_REVIEW_MODALITY" }
                }
            }
        }
    }

    fun reduce(presentation: MobileCurriculumPresentation, progress: MobileCurriculumProgress, facts: MobileCurriculumFacts,
        expectedRevision: Int, command: MobileCurriculumCommand, sha256: (String) -> String): MobileCurriculumTransition {
        val p = presentation; val s = progress; val f = facts
        validate(p, s, f, sha256)
        check(s.revision == expectedRevision) { "STALE_REVISION" }
        if (s.phase == MobileCurriculumPhase.RESULT && command == MobileCurriculumCommand.Next) return MobileCurriculumTransition(s)
        check(s.revision < Int.MAX_VALUE) { "REVISION_OVERFLOW" }
        var acknowledge: String? = null
        var resultingFacts = f
        val next = when (command) {
            MobileCurriculumCommand.AnswerRecorded -> {
                require(s.phase == MobileCurriculumPhase.QUESTION && f.answeredItemIds.size == f.acknowledgedCount + 1) { "ANSWER_REQUIRED" }
                s.copy(phase = MobileCurriculumPhase.FEEDBACK)
            }
            is MobileCurriculumCommand.ReviewRecorded -> {
                require(s.phase == MobileCurriculumPhase.REVIEW && s.reviewItemIds[s.reviewIndex] == command.itemId) { "REVIEW_ITEM" }
                s.copy(phase = MobileCurriculumPhase.REVIEW_FEEDBACK, reviewCorrect = command.correct)
            }
            is MobileCurriculumCommand.UseWrittenReview -> {
                require(s.phase == MobileCurriculumPhase.REVIEW && s.reviewItemIds[s.reviewIndex] == command.itemId && command.itemId in f.writtenAlternativeItemIds) { "WRITTEN_REVIEW_ITEM" }
                if (s.reviewWrittenAlternative) return MobileCurriculumTransition(s)
                s.copy(reviewWrittenAlternative = true)
            }
            MobileCurriculumCommand.Next -> when (s.phase) {
                MobileCurriculumPhase.FEEDBACK -> {
                    acknowledge = f.answeredItemIds.last()
                    resultingFacts = f.copy(acknowledgedCount = f.answeredItemIds.size)
                    if (!f.completed) s.copy(phase = MobileCurriculumPhase.QUESTION, acknowledgedCount = f.answeredItemIds.size)
                    else s.copy(phase = if (f.incorrectItemIds.isEmpty()) MobileCurriculumPhase.RESULT else MobileCurriculumPhase.REVIEW,
                        acknowledgedCount = f.answeredItemIds.size, reviewItemIds = f.incorrectItemIds.toList())
                }
                MobileCurriculumPhase.REVIEW_FEEDBACK -> {
                    val index = s.reviewIndex + 1
                    s.copy(phase = if (index == s.reviewItemIds.size) MobileCurriculumPhase.RESULT else MobileCurriculumPhase.REVIEW,
                        reviewIndex = index, reviewCorrect = null, reviewWrittenAlternative = false)
                }
                else -> throw IllegalStateException("FEEDBACK_REQUIRED")
            }
        }.copy(revision = s.revision + 1)
        validate(p, next, resultingFacts, sha256)
        return MobileCurriculumTransition(next, acknowledge)
    }
}
