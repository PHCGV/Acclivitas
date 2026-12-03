package br.com.acclivitas.prototype.shared.data

import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CatalogIntegrityTest {
    private val root = Path.of("src/commonMain/composeResources/files/curriculum")

    @Test fun missingResourceHasARecoverableContentError() = runTest {
        val catalog = PackagedCurriculumCatalog { file ->
            if (file.startsWith("units/")) throw java.io.FileNotFoundException(file)
            Files.readString(root.resolve(file))
        }
        assertEquals("Conteúdo indisponível. Tente abrir novamente.",
            assertFailsWith<IllegalArgumentException> { catalog.unit("en-a1-01") }.message)
    }

    @Test fun changedUnitBytesAreRejectedAndRetryCanLoadTheUnmodifiedResource() = runTest {
        var corrupt = true
        val catalog = PackagedCurriculumCatalog { file ->
            Files.readString(root.resolve(file)).let {
                if (file == "units/en-a1-01.json" && corrupt) it.replace("Maya", "Pessoa alterada") else it
            }
        }
        assertFailsWith<IllegalArgumentException> { catalog.unit("en-a1-01") }
        corrupt = false
        assertEquals("en-a1-01", catalog.unit("en-a1-01").id)
    }

    @Test fun changedFoundationIsRejectedBeforeGuidanceCanAdvance() = runTest {
        val catalog = PackagedCurriculumCatalog { file ->
            Files.readString(root.resolve(file)).let { if (file == "foundations/en.json") it + " " else it }
        }
        assertFailsWith<IllegalArgumentException> { catalog.foundations("en") }
    }
}
