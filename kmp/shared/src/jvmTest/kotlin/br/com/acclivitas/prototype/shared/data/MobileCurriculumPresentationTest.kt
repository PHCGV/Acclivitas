package br.com.acclivitas.prototype.shared.data

import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.test.*

class MobileCurriculumPresentationTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val digest: (String) -> String = { text ->
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }
    }
    private val contexts by lazy {
        val root = Path.of(System.getProperty("acclivitas.repo", "../.."))
            .resolve("kmp/shared/src/commonMain/composeResources/files/curriculum")
        val manifest = json.decodeFromString<CurriculumManifest>(Files.readString(root.resolve("manifest.json")))
        manifest.courses.flatMap { course -> course.units.flatMap { ref ->
            val unit = json.decodeFromString<CurriculumUnit>(Files.readString(root.resolve(ref.resource)))
            unit.lessons.map { lesson -> CurriculumLessonContext(course, unit, lesson, null) }
        } }
    }
    private fun presentation() = MobileCurriculum.fromContext(contexts.first(), digest)
    private fun fresh(p: MobileCurriculumPresentation = presentation()): MobileCurriculumFacts = MobileCurriculumFacts(
        MobileCurriculumScope("synthetic-session", "DEMO", "synthetic-generation", p.courseId, p.courseVersion,
            p.language, p.lessonId, p.contentHash), p.orderedItemIds, emptyList(), emptyList(), false, 0,
        setOf(p.orderedItemIds.last()),
    )
    private fun done(p: MobileCurriculumPresentation, wrong: Set<Int>): Pair<MobileCurriculumProgress, MobileCurriculumFacts> {
        var f = fresh(p)
        var s = MobileCurriculum.start(p, f, digest)
        repeat(5) { i ->
            f = f.copy(answeredItemIds = p.orderedItemIds.take(i + 1),
                incorrectItemIds = p.orderedItemIds.filterIndexed { index, _ -> index <= i && index in wrong }, completed = i == 4)
            s = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.AnswerRecorded, digest).progress
            assertEquals(MobileCurriculumPhase.FEEDBACK, s.phase)
            val next = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.Next, digest)
            assertEquals(p.orderedItemIds[i], next.acknowledgeItemId)
            f = f.copy(acknowledgedCount = i + 1)
            s = next.progress
            MobileCurriculum.validate(p, s, f, digest)
        }
        return s to f
    }

    @Test fun everyOneOf2520RealLessonsHasStableIdentityAndMetadataOnlySnapshot() {
        assertEquals(2520, contexts.size)
        assertEquals(504, contexts.count { it.lesson.checkpoint })
        val languages = mutableSetOf<String>()
        contexts.forEach { context ->
            val original = json.encodeToString(context.unit)
            val p = MobileCurriculum.fromContext(context, digest)
            languages += p.language
            assertEquals(2, p.schemaVersion)
            assertEquals(context.lesson.id, p.lessonId)
            assertEquals(context.lesson.title, p.title)
            assertEquals(context.unit.objective, p.objective)
            assertEquals(context.lesson.items.map { it.id }, p.orderedItemIds)
            assertEquals(context.lesson.guided.entries.size, p.coverage.guidedEntries)
            assertEquals(p, MobileCurriculum.fromContext(context, digest))
            assertEquals(p, json.decodeFromString<MobileCurriculumPresentation>(json.encodeToString(p)))
            assertEquals(original, json.encodeToString(context.unit))
            val encoded = json.encodeToString(p)
            listOf("prompt", "reference", "accepted", "equivalents", "correctIndex", "examples", "translation", "lexicalHints", "question")
                .forEach { key -> assertFalse(encoded.contains("\"$key\":"), key) }
            val f = fresh(p)
            MobileCurriculum.validate(p, MobileCurriculum.start(p, f, digest), f, digest)
        }
        assertEquals(setOf("en", "es", "fr", "it", "de", "ja", "ko"), languages)
    }

    @Test fun all2520LessonsCompleteFromActualAnswerIdsAndAcknowledgements() {
        contexts.forEach { context ->
            val p = MobileCurriculum.fromContext(context, digest)
            val (s, f) = done(p, emptySet())
            assertEquals(MobileCurriculumPhase.RESULT, s.phase, p.lessonId)
            assertEquals(s, MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.Next, digest).progress)
        }
    }

    @Test fun all2520LessonsReviewExactlyTheirTwoIncorrectInitials() {
        contexts.forEach { context ->
            val p = MobileCurriculum.fromContext(context, digest)
            val (initial, f) = done(p, setOf(0, 4))
            var s = initial
            for (id in f.incorrectItemIds) {
                s = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.ReviewRecorded(id, true), digest).progress
                s = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.Next, digest).progress
            }
            assertEquals(MobileCurriculumPhase.RESULT, s.phase, p.lessonId)
            assertEquals(f.incorrectItemIds, s.reviewItemIds)
            MobileCurriculum.validate(p, s, f, digest)
        }
    }

    @Test fun absentVocabularyAndCheckpointNeverCreateEnglishScenesOrExtraTeaching() {
        val ps = contexts.map { MobileCurriculum.fromContext(it, digest) }
        assertEquals(7, ps.count { it.coverage.vocabularyEntries > 0 })
        assertEquals(52, ps.sumOf { it.coverage.lexicalItems })
        assertEquals(160, ps.count { it.checkpoint && it.coverage.guidedEntries == 0 })
        ps.filter { it.checkpoint }.forEach { p ->
            assertEquals(MobileCurriculumPhase.QUESTION, MobileCurriculum.start(p, fresh(p), digest).phase)
        }
    }

    @Test fun noHiddenSourcePayloadCanLeakThroughTheAdapter() {
        val c = contexts.first()
        val marker = "SYNTHETIC_HIDDEN_PAYLOAD_DO_NOT_PUBLISH"
        val l = c.lesson.copy(items = c.lesson.items.map { it.copy(prompt = marker, reference = marker,
            explanation = marker, accepted = listOf(marker), context = marker, helpPt = marker) },
            guided = c.lesson.guided.copy(entries = c.lesson.guided.entries.map { it.copy(note = marker,
                examples = listOf(listOf(marker, marker)), vocabulary = listOf(listOf(marker, marker))) }))
        val p = MobileCurriculum.fromContext(c.copy(lesson = l, unit = c.unit.copy(lessons = c.unit.lessons.map { if (it.id == l.id) l else it })), digest)
        assertFalse(json.encodeToString(p).contains(marker))
    }

    @Test fun corruptCardinalityAndCoverageCannotBeHiddenByARecomputedHash() {
        val p = presentation()
        listOf(p.copy(orderedItemIds = p.orderedItemIds.take(4)),
            p.copy(orderedItemIds = List(5) { p.orderedItemIds[0] }),
            p.copy(coverage = p.coverage.copy(lexicalItems = 6)),
            p.copy(coverage = p.coverage.copy(vocabularyEntries = -1)), p.copy(level = "B9"), p.copy(language = "xx"))
            .forEach { invalid ->
                val resigned = invalid.copy(contentHash = digest(json.encodeToString(invalid.copy(contentHash = ""))))
                assertFails { MobileCurriculum.start(resigned, fresh(resigned), digest) }
            }
    }

    @Test fun sourceAndFactListsCannotAliasTheOwnedPresentationAndReviewQueue() {
        val c = contexts.first(); val mutableItems = c.lesson.items.toMutableList()
        val l = c.lesson.copy(items = mutableItems)
        val updated = c.copy(lesson = l, unit = c.unit.copy(lessons = c.unit.lessons.map { if (it.id == l.id) l else it }))
        val p = MobileCurriculum.fromContext(updated, digest)
        val ids = p.orderedItemIds.toList()
        mutableItems.clear()
        assertEquals(ids, p.orderedItemIds)
        var f = fresh(p); var s = MobileCurriculum.start(p, f, digest)
        val wrong = mutableListOf(p.orderedItemIds[0])
        repeat(5) { i ->
            f = f.copy(answeredItemIds = p.orderedItemIds.take(i + 1), incorrectItemIds = wrong, completed = i == 4)
            s = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.AnswerRecorded, digest).progress
            s = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.Next, digest).progress
            f = f.copy(acknowledgedCount = i + 1)
        }
        wrong.clear()
        assertEquals(listOf(p.orderedItemIds[0]), s.reviewItemIds)
    }

    @Test fun mismatchedContextMembershipAndIdentityAreRejected() {
        val c = contexts.first()
        listOf(c.copy(unit = c.unit.copy(courseId = "unknown")),
            c.copy(unit = c.unit.copy(version = "changed")), c.copy(unit = c.unit.copy(language = "ja")),
            c.copy(lesson = c.lesson.copy(id = "unknown")), c.copy(lesson = c.lesson.copy(checkpoint = !c.lesson.checkpoint)),
            c.copy(course = c.course.copy(units = emptyList())), c.copy(unit = c.unit.copy(level = "B9")))
            .forEach { bad -> assertFails { MobileCurriculum.fromContext(bad, digest) } }
    }

    @Test fun alteredHashSchemaAndSessionScopeCannotSelectAnotherLesson() {
        val p = presentation(); val f = fresh(p); val s = MobileCurriculum.start(p, f, digest)
        listOf(p.copy(contentHash = "0".repeat(64)), p.copy(title = "changed"), p.copy(schemaVersion = 1),
            p.copy(orderedItemIds = p.orderedItemIds.reversed())).forEach { bad ->
            assertFails { MobileCurriculum.validate(bad, s, f, digest) }
        }
        listOf(f.copy(scope = f.scope.copy(sessionId = "other")), f.copy(scope = f.scope.copy(profile = "NORMAL")),
            f.copy(scope = f.scope.copy(generation = "other")), f.copy(scope = f.scope.copy(lessonId = "other")),
            f.copy(scope = f.scope.copy(presentationHash = "0".repeat(64))), f.copy(orderedItemIds = f.orderedItemIds.reversed()))
            .forEach { bad -> assertFails { MobileCurriculum.validate(p, s, bad, digest) } }
        assertFails { MobileCurriculum.fromContext(contexts.first()) { "not-a-digest" } }
    }

    @Test fun duplicateAndForgedAnswerFactsAreRejected() {
        val p = presentation(); val f = fresh(p); val s = MobileCurriculum.start(p, f, digest)
        listOf(f.copy(answeredItemIds = listOf(p.orderedItemIds[1])),
            f.copy(answeredItemIds = listOf(p.orderedItemIds[0], p.orderedItemIds[0])),
            f.copy(incorrectItemIds = listOf(p.orderedItemIds[0])), f.copy(completed = true),
            f.copy(acknowledgedCount = 1), f.copy(acknowledgedCount = -1),
            f.copy(writtenAlternativeItemIds = setOf("unknown"))).forEach { bad -> assertFails { MobileCurriculum.validate(p, s, bad, digest) } }
        assertFails { MobileCurriculum.start(p, f.copy(answeredItemIds = listOf(p.orderedItemIds[0])), digest) }
    }

    @Test fun nextDoesNotInventAnAnswerOrFeedbackAcknowledgement() {
        val p = presentation(); val f = fresh(p); val s = MobileCurriculum.start(p, f, digest)
        assertFails { MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.Next, digest) }
        assertFails { MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.AnswerRecorded, digest) }
        val answered = f.copy(answeredItemIds = p.orderedItemIds.take(1))
        assertFails { MobileCurriculum.reduce(p, s, answered, s.revision, MobileCurriculumCommand.Next, digest) }
        val feedback = MobileCurriculum.reduce(p, s, answered, s.revision, MobileCurriculumCommand.AnswerRecorded, digest).progress
        assertFails { MobileCurriculum.validate(p, feedback, f, digest) }
        val next = MobileCurriculum.reduce(p, feedback, answered, feedback.revision, MobileCurriculumCommand.Next, digest)
        assertFails { MobileCurriculum.validate(p, next.progress, answered, digest) }
        MobileCurriculum.validate(p, next.progress, answered.copy(acknowledgedCount = 1), digest)
    }

    @Test fun reviewUsesExactlyIncorrectInitialIdsAndNeverChangesThoseFacts() {
        val p = presentation(); val (initial, f) = done(p, setOf(0, 4)); var s = initial
        val before = f.copy()
        assertEquals(listOf(p.orderedItemIds[0], p.orderedItemIds[4]), s.reviewItemIds)
        for (id in s.reviewItemIds) {
            s = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.ReviewRecorded(id, false), digest).progress
            assertEquals(MobileCurriculumPhase.REVIEW_FEEDBACK, s.phase)
            assertEquals(false, s.reviewCorrect)
            s = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.Next, digest).progress
        }
        assertEquals(MobileCurriculumPhase.RESULT, s.phase)
        assertEquals(before, f)
        MobileCurriculum.validate(p, s, f, digest)
    }

    @Test fun missingDuplicateReorderedAndUnknownReviewQueuesAreRejected() {
        val p = presentation(); val (s, f) = done(p, setOf(0, 4))
        listOf(s.copy(reviewItemIds = emptyList()), s.copy(reviewItemIds = s.reviewItemIds.reversed()),
            s.copy(reviewItemIds = listOf(s.reviewItemIds[0], s.reviewItemIds[0])),
            s.copy(reviewItemIds = listOf("unknown")), s.copy(reviewIndex = -1), s.copy(reviewIndex = 2),
            s.copy(phase = MobileCurriculumPhase.RESULT), s.copy(reviewCorrect = true),
            s.copy(phase = MobileCurriculumPhase.REVIEW_FEEDBACK)).forEach { bad ->
            assertFails { MobileCurriculum.validate(p, bad, f, digest) }
        }
        assertFails { MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.Next, digest) }
        assertFails { MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.ReviewRecorded(p.orderedItemIds[4], true), digest) }
    }

    @Test fun writtenReviewIsLocalAndResetsForTheNextItemWithoutChangingInitialModality() {
        val p = presentation(); val (s, original) = done(p, setOf(0, 4))
        val f = original.copy(writtenAlternativeItemIds = setOf(p.orderedItemIds[0]))
        val written = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.UseWrittenReview(s.reviewItemIds[0]), digest).progress
        assertTrue(written.reviewWrittenAlternative)
        val feedback = MobileCurriculum.reduce(p, written, f, written.revision,
            MobileCurriculumCommand.ReviewRecorded(s.reviewItemIds[0], true), digest).progress
        val next = MobileCurriculum.reduce(p, feedback, f, feedback.revision, MobileCurriculumCommand.Next, digest).progress
        assertFalse(next.reviewWrittenAlternative)
        assertNull(next.reviewCorrect)
        assertFails { MobileCurriculum.reduce(p, next, f, next.revision, MobileCurriculumCommand.UseWrittenReview(next.reviewItemIds[1]), digest) }
        assertEquals(original.answeredItemIds, f.answeredItemIds)
    }

    @Test fun staleReplayAndOverflowDoNotAdvanceOrMutateState() {
        val p = presentation(); val (s, f) = done(p, setOf(0))
        val command = MobileCurriculumCommand.ReviewRecorded(s.reviewItemIds.first(), true)
        val next = MobileCurriculum.reduce(p, s, f, s.revision, command, digest).progress
        assertFailsWith<IllegalStateException> { MobileCurriculum.reduce(p, next, f, s.revision, command, digest) }
        assertFails { MobileCurriculum.reduce(p, s.copy(revision = Int.MAX_VALUE), f, Int.MAX_VALUE, command, digest) }
        assertEquals(MobileCurriculumPhase.REVIEW, s.phase)
    }

    @Test fun progressRoundTripPreservesPendingReviewAndWrittenMode() {
        val p = presentation(); val (s, original) = done(p, setOf(4)); val f = original.copy(writtenAlternativeItemIds = setOf(p.orderedItemIds.last()))
        val written = MobileCurriculum.reduce(p, s, f, s.revision, MobileCurriculumCommand.UseWrittenReview(s.reviewItemIds.first()), digest).progress
        val restored = json.decodeFromString<MobileCurriculumProgress>(json.encodeToString(written))
        assertEquals(written, restored)
        MobileCurriculum.validate(p, restored, f, digest)
        assertFails { MobileCurriculum.validate(p, restored.copy(schemaVersion = 1), f, digest) }
        assertFails { json.decodeFromString<MobileCurriculumProgress>("""{"version":1,"phase":"CARDS"}""") }
    }
}
