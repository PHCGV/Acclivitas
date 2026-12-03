package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyRules
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import kotlin.test.*

class CatalogParityMatrixTest {
    @Test fun frozenSourceFixturesCoverEveryLanguageAndLevelWithoutReplacingTheScoringRule() = runTest {
        val root = Path.of("src/commonMain/composeResources/files/curriculum")
        val catalog = PackagedCurriculumCatalog { Files.readString(root.resolve(it)) }
        catalog.initialize()
        val fixtures = Json.parseToJsonElement(Files.readString(
            Path.of("src/jvmTest/resources/curriculum-parity/catalog-matrix-fixtures.json"))).jsonArray
        assertEquals(28, fixtures.size)
        val covered = mutableSetOf<Pair<String, String>>()
        fixtures.forEach { element ->
            val f = element.jsonObject
            val id = f.getValue("id").jsonPrimitive.content
            val language = f.getValue("language").jsonPrimitive.content
            val level = f.getValue("level").jsonPrimitive.content
            covered += language to level
            val course = catalog.courses.single { it.language == language }
            val items = course.units.filter { it.level == level }.flatMap { catalog.unit(it.id).lessons.flatMap { it.items } }
            val item = items.single { it.id == id }
            assertEquals(f.getValue("reference").jsonPrimitive.content, item.reference, id)
            val accepted = f.getValue("accepted").jsonArray.map { it.jsonPrimitive.content }
            val equivalents = f.getValue("equivalents").jsonArray.map { it.jsonPrimitive.content }
            assertEquals(accepted, item.accepted, id); assertEquals(equivalents, item.equivalents, id)
            (accepted + equivalents).forEach { assertTrue(StudyRules.correct(item, StudyAnswer.Text(it)), id) }
            assertFalse(StudyRules.correct(item, StudyAnswer.Text("Resposta sem relação com esta atividade 𐀀")), id)
        }
        assertEquals(28, covered.size)
    }
}
