package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.StudySource
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CompetencyCandidateCatalogTest {
    private val root = Path.of("src/commonMain/composeResources/files/competency-candidates")
    private val languages = listOf("en", "es", "fr", "it", "de", "ja", "ko")
    private fun read(path: String): String = Files.readString(root.resolve(path))

    @Test
    fun everyProjectedUnitLoadsWithAuthoredReviewAndAlternativeCounts() = runTest {
        val catalog = PackagedCompetencyCandidateCatalog(::read)
        val units = languages.map { assertNotNull(catalog.unit(it)) }
        assertEquals(languages, units.map { it.language })
        assertEquals(91, units.sumOf { it.reviewIds.size })
        assertEquals(3, units.sumOf { it.optionalReviewIds.size })
        assertEquals(6, units.sumOf { it.alternatives.size })
        assertEquals(5, units.sumOf { it.optionalPracticeIds.size })
        for (unit in units) {
            val data = Json.parseToJsonElement(read("${unit.language}.json")).jsonObject
            val tasks = data.getValue("tasks").jsonObject
            for (id in unit.sequence) assertTrue(unit.prompt(id) != null || unit.teaching(id) != null, id)
            for (id in unit.reviewIds + unit.optionalReviewIds) {
                val prompt = assertNotNull(unit.prompt(id))
                assertEquals(CandidateTaskStage.REVIEW, prompt.stage)
                assertEquals(7, prompt.review?.requestedDelayDays)
                assertTrue(id !in unit.sequence)
            }
            for (group in unit.alternatives) {
                assertEquals(1, group.taskIds.count { it in unit.sequence })
                assertTrue(group.taskIds.all { unit.prompt(it)?.stage == CandidateTaskStage.APPLICATION })
            }
            assertEquals(tasks.size, tasks.keys.count { unit.prompt(it) != null })
            assertTrue(data.getValue("reviewIds").jsonArray.size == unit.reviewIds.size)
            assertTrue(!unit.synthesisEntry.autoSubmit)
        }
        assertEquals(403, units.sumOf { Json.parseToJsonElement(read("${it.language}.json")).jsonObject.getValue("tasks").jsonObject.size })
    }

    @Test
    fun realComposeResourceReadIsSeparateFromAssessedLessonsAndPreservesUnicode() = runTest {
        val catalog: CurriculumCatalog = PackagedCurriculumCatalog()
        val japanese = assertNotNull(catalog.competencyCandidate("ja"))
        val prompt = assertNotNull(japanese.prompt("JA00-G-script"))
        assertEquals("マリア／わたし", prompt.stimulusText)
        assertEquals("ja", prompt.stimulusLanguage)
        assertTrue("JA00-G-copy" in japanese.optionalPracticeIds)
        assertNull(catalog.loadEntry(StudySource.Lesson("${japanese.unitId}:JA00-G-script")))
        assertNull(catalog.loadEntry(StudySource.Review))
    }

    @Test
    fun solutionBlocksAndExposureRequireAnExplicitActionForItalianExample() = runTest {
        val unit = assertNotNull(PackagedCompetencyCandidateCatalog(::read).unit("it"))
        val notice = assertIs<CandidateSupportAccess.RevealRequired>(unit.support("IT01-G-domani", 3))
        assertTrue(notice.actionLabel.isNotBlank() && notice.notice.isNotBlank())
        val reveal = assertIs<CandidateSupportAccess.Available>(unit.support("IT01-G-domani", 3, explicitReveal = true))
        assertTrue(reveal.blocks.any { it.language == "it" })
        assertTrue(reveal.exposures.any { it.scope == "OPPORTUNITY" && it.effect == "SOLUTION" })
        assertIs<CandidateSupportAccess.RevealRequired>(unit.support("IT01-G-domani", 3))
    }

    @Test
    fun loadingIsLazyAndUnsupportedLanguageNeverOpensAnEnglishUnit() = runTest {
        val reads = mutableListOf<String>()
        val catalog = PackagedCompetencyCandidateCatalog { path -> reads.add(path); read(path) }
        assertNull(catalog.unit("xx"))
        assertEquals(listOf("manifest.json"), reads)
        val ko = assertNotNull(catalog.unit("ko"))
        assertSame(ko, catalog.unit("ko"))
        assertEquals(listOf("manifest.json", "ko.json"), reads)
        assertNotNull(ko.writingReadiness)
        assertTrue("KO00-G-copy" in ko.optionalPracticeIds)
    }

    @Test
    fun failedIntegrityCheckDoesNotCacheTheUnitAndUnsafePathIsNeverRead() = runTest {
        var damaged = true
        val catalog = PackagedCompetencyCandidateCatalog { path ->
            read(path) + if (path == "en.json" && damaged) " " else ""
        }
        assertFailsWith<IllegalArgumentException> { catalog.unit("en") }
        damaged = false
        assertNotNull(catalog.unit("en"))
        val reads = mutableListOf<String>()
        val badCatalog = PackagedCompetencyCandidateCatalog { path ->
            reads.add(path)
            read(path).replace("\"resource\":\"en.json\"", "\"resource\":\"../en.json\"")
        }
        assertFailsWith<IllegalArgumentException> { badCatalog.unit("en") }
        assertEquals(listOf("manifest.json"), reads)
    }
}
