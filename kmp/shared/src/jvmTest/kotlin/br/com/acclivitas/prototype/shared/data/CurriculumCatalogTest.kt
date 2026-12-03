package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.StudySource
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyRules
import br.com.pausa.core.ExerciseKind
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CurriculumCatalogTest {
    private val root = Path.of("src/commonMain/composeResources/files/curriculum")

    @Test
    fun packagedTrailIllustrationMatchesTheApprovedHtmlSourceByteForByte() {
        val packaged = Files.readAllBytes(Path.of("src/commonMain/composeResources/drawable/curriculum_path.png"))
        val html = Files.readAllBytes(Path.of("../../design/acclivitas/previews/tres-direcoes/assets/caminho-3d.png"))
        assertContentEquals(html, packaged)
    }

    @Test
    fun metadataLoadsWithoutLoadingUnitsAndLessonsKeepOriginalIdentity() = runTest {
        val reads = mutableListOf<String>()
        val catalog = PackagedCurriculumCatalog { path ->
            reads.add(path)
            Files.readString(root.resolve(path))
        }
        catalog.initialize()
        assertEquals(listOf("manifest.json"), reads)
        assertEquals(7, catalog.courses.size)
        assertEquals(504, catalog.courses.sumOf { it.units.size })
        assertNull(catalog.findEntry(StudySource.Lesson("en-a1-01:0")))
        val lesson = assertNotNull(catalog.loadEntry(StudySource.Lesson("en-a1-01:0")))
        assertEquals("english-cefr-1", lesson.courseId)
        assertEquals("course:en-a1-01:0", lesson.items[0].id)
        assertEquals("Maya", lesson.items[0].reference)
        assertEquals(false, lesson.preparation?.isSyntheticSample)
        assertEquals(listOf("manifest.json", "units/en-a1-01.json"), reads)
        catalog.loadEntry(StudySource.Lesson("en-a1-01:1"))
        assertEquals(2, reads.size)
        assertNull(catalog.loadEntry(StudySource.Lesson("missing:0")))
        assertNull(catalog.loadEntry(StudySource.Review))
        assertNotNull(catalog.loadEntry(StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID)))
    }

    @Test
    fun allUnitsDecodeAndGuidedPlansStaySeparateFromAssessment() = runTest {
        val catalog = PackagedCurriculumCatalog { Files.readString(root.resolve(it)) }
        catalog.initialize()
        var count = 0
        for (course in catalog.courses) {
            val foundation = catalog.foundations(course.language)
            assertTrue(foundation.entries.isNotEmpty())
            for (ref in course.units) {
                val unit = catalog.unit(ref.id)
                assertEquals(course.language, unit.language)
                for (lesson in unit.lessons) {
                    count += lesson.items.size
                    assertTrue(lesson.items.all { it.language == course.language })
                    if (lesson.checkpoint) assertNull(lesson.preparation)
                    lesson.items.forEach { item ->
                        val answer = if (item.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) {
                            StudyAnswer.Choice(item.correctIndex)
                        } else StudyAnswer.Text(item.accepted.first())
                        assertTrue(StudyRules.correct(item, answer), item.id)
                        assertTrue(!StudyRules.correct(item, StudyAnswer.Text("Resposta sem relação com a atividade 𐀀")), item.id)
                        if (item.kind !in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) {
                            (item.accepted + item.equivalents).forEach { text ->
                                assertTrue(StudyRules.correct(item, StudyAnswer.Text(text)), "${item.id}: $text")
                            }
                        }
                        val written = assertNotNull(StudyRules.forWrittenStudy(item), item.id)
                        assertTrue(written.kind !in listOf(ExerciseKind.LISTEN, ExerciseKind.SPEAK))
                    }
                }
            }
        }
        assertEquals(12600, count)
    }

    @Test
    fun everyB1AndB2LessonHasExactlyOneAuthoredProductionExceptCheckpoints() = runTest {
        val catalog = PackagedCurriculumCatalog { Files.readString(root.resolve(it)) }
        catalog.initialize()
        var productions = 0
        for (course in catalog.courses) {
            for (ref in course.units) {
                val unit = catalog.unit(ref.id)
                for (lesson in unit.lessons) {
                    val authored = lesson.guided.entries.filter { it.productionPrompt != null }
                    if (unit.level in setOf("B1", "B2") && !lesson.checkpoint) {
                        assertEquals(1, authored.size, "${course.language}/${unit.id}/${lesson.id}")
                        val production = authored.single()
                        assertEquals("production", production.phase, "${course.language}/${lesson.id}")
                        val prompt = assertNotNull(production.productionPrompt, "${course.language}/${lesson.id}")
                        assertNull(production.question, "Production is not an assessment question: ${course.language}/${lesson.id}")
                        assertTrue("escreva" in prompt.lowercase(), "Production asks for learner-authored writing: ${course.language}/${lesson.id}")
                        assertTrue(
                            listOf("releia", "revise", "confira").any { it in prompt.lowercase() },
                            "Production asks for reflection/revision: ${course.language}/${lesson.id}",
                        )
                        productions++
                    } else {
                        assertTrue(authored.isEmpty(), "Unexpected production in ${course.language}/${unit.id}/${lesson.id}")
                    }
                }
            }
        }
        assertEquals(1_344, productions)
    }

    @Test
    fun approvedHtmlEquivalenceFixturesMatchPackagedLessonsAndScoringRules() = runTest {
        val catalog = PackagedCurriculumCatalog { Files.readString(root.resolve(it)) }
        catalog.initialize()
        val items = catalog.courses.flatMap { course ->
            course.units.flatMap { ref -> catalog.unit(ref.id).lessons.flatMap { it.items } }
        }.associateBy { it.id }
        val fixtures = Files.readAllLines(Path.of("src/jvmTest/resources/curriculum-parity/approved-html-fixtures.tsv"))
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line -> line.split('\t').also { assertEquals(5, it.size) } }
        assertEquals(2, fixtures.size)
        fixtures.forEach { (id, locale, reference, acceptedValues, equivalentValues) ->
            val item = assertNotNull(items[id], id)
            assertEquals(locale, item.locale)
            assertEquals(reference, item.reference)
            assertEquals(acceptedValues.split('|'), item.accepted)
            assertEquals(equivalentValues.split('|'), item.equivalents)
            (item.accepted + item.equivalents).forEach { value ->
                assertTrue(StudyRules.correct(item, StudyAnswer.Text(value)), "$id accepts $value")
            }
            assertTrue(!StudyRules.correct(item, StudyAnswer.Text("Maya")), "$id rejects an unrelated answer")
        }
    }

    @Test
    fun incompatibleManifestAndUnitIdentityAreRejected() = runTest {
        val incompatible = PackagedCurriculumCatalog { """{"schemaVersion":99,"catalogVersion":"x","courses":[]}""" }
        assertFailsWith<IllegalArgumentException> { incompatible.initialize() }
        val catalog = PackagedCurriculumCatalog { name ->
            Files.readString(root.resolve(name)).let {
                if (name == "units/en-a1-01.json") it.replace("\"id\": \"en-a1-01\"", "\"id\": \"wrong\"") else it
            }
        }
        assertFailsWith<IllegalArgumentException> { catalog.unit("en-a1-01") }
    }
}
