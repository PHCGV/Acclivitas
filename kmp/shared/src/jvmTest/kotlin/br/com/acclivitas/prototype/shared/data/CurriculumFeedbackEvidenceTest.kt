package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.presentation.CurriculumFeedbackEvidence
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class CurriculumFeedbackEvidenceTest {
    private val catalog = PackagedCurriculumCatalog {
        Files.readString(Path.of("src/commonMain/composeResources/files/curriculum").resolve(it))
    }
    @Test fun excerptsAndGlossesAreAuthoredAndActuallySupportTheQuestion() = runTest {
        for (language in listOf("ja", "ko")) {
            val unit = catalog.unit("$language-a1-u01")
            val lesson = unit.lessons.first()
            val item = lesson.items.first()
            val evidence = assertNotNull(CurriculumFeedbackEvidence.forItem(item))
            assertTrue(item.prompt.contains(evidence.term))
            assertTrue(item.explanation.contains(evidence.term))
            val pairs = lesson.guided.entries.flatMap { it.vocabulary }
            assertTrue(pairs.any { it[0] == evidence.term && it[1] == evidence.gloss })
            assertTrue(pairs.any { it[0] == evidence.term && it.getOrNull(2) == evidence.reading })
        }
    }
    @Test fun modifiedSnapshotsFallBackRatherThanDisplayingAnOutdatedClaim() = runTest {
        for (language in listOf("ja", "ko")) {
            val original = catalog.unit("$language-a1-u01").lessons.first().items.first()
            val mutations: List<(StudyItem) -> StudyItem> = listOf(
                { it.copy(id = "different") }, { it.copy(language = "en") }, { it.copy(locale = "en-US") },
                { it.copy(kind = ExerciseKind.TEXT) }, { it.copy(courseId = "different") },
                { it.copy(curriculumVersion = "different") }, { it.copy(prompt = it.prompt + " ") },
                { it.copy(options = it.options.reversed()) }, { it.copy(correctIndex = (it.correctIndex + 1) % it.options.size) },
                { it.copy(reference = "different") }, { it.copy(accepted = listOf("different")) },
                { it.copy(explanation = "different") },
            )
            mutations.forEach { assertNull(CurriculumFeedbackEvidence.forItem(it(original))) }
        }
    }
}
