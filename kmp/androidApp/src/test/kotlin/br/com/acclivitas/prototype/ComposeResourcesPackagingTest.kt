package br.com.acclivitas.prototype

import androidx.test.core.app.ApplicationProvider
import br.com.acclivitas.prototype.shared.data.PackagedCurriculumCatalog
import br.com.pausa.core.StudySource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import org.json.JSONObject

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    qualifiers = "pt-rBR-w360dp-h800dp",
    application = TestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class ComposeResourcesPackagingTest {

    private val app: TestApplication
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun closeApplicationResources() {
        app.graph.close()
        app.testDbFile.delete()
    }

    @Test
    fun `packaged compose resources assets are readable with non empty bytes`() {
        val basePath = "composeResources/br.com.acclivitas.prototype.shared.resources"
        val requiredAssets = listOf(
            "$basePath/drawable/liva_3d_wave.webp",
            "$basePath/drawable/liva_2d_wave.webp",
            "$basePath/drawable/liva_3d_guide.webp",
            "$basePath/drawable/liva_2d_guide.webp",
            "$basePath/drawable/liva_3d_think.webp",
            "$basePath/drawable/liva_2d_think.webp",
            "$basePath/drawable/liva_3d_correct.webp",
            "$basePath/drawable/liva_2d_correct.webp",
            "$basePath/drawable/liva_3d_error.webp",
            "$basePath/drawable/liva_2d_error.webp",
            "$basePath/drawable/liva_3d_celebrate.webp",
            "$basePath/drawable/liva_2d_celebrate.webp",
            "$basePath/drawable/liva_3d_focus.webp",
            "$basePath/drawable/liva_2d_focus.webp",
            "$basePath/font/bricolage.ttf",
            "$basePath/font/source_sans.ttf",
            "$basePath/font/bricolage_display.ttf",
            "$basePath/font/bricolage_medium.ttf",
            "$basePath/font/source_regular.ttf",
            "$basePath/font/source_semibold.ttf",
            "$basePath/font/source_bold.ttf",
        )

        requiredAssets.forEach { assetPath ->
            val bytes = app.assets.open(assetPath).use { it.readBytes() }
            assertTrue("Expected non-empty packaged asset at $assetPath", bytes.isNotEmpty())
        }
    }

    @Test
    fun `Android loads the candidate catalog offline through Compose resources`() {
        val resourcePath = "composeResources/br.com.acclivitas.prototype.shared.resources/files/competency-candidates"
        assertTrue(app.assets.open("$resourcePath/manifest.json").use { it.read() >= 0 })
        runBlocking {
            val catalog = PackagedCurriculumCatalog()
            val candidate = requireNotNull(catalog.competencyCandidate("ko"))
            assertEquals("ko", candidate.language)
            assertEquals(17, candidate.reviewIds.size)
            assertTrue("KO00-G-copy" in candidate.optionalPracticeIds)
            assertNull(catalog.competencyCandidate("xx"))
            assertNull(catalog.loadEntry(StudySource.Review))
        }
    }

    @Test
    fun `packaged Liva contains every approved fallback and animated frame in both variants`() {
        val basePath = "composeResources/br.com.acclivitas.prototype.shared.resources"
        val manifest = app.assets.open("$basePath/files/liva/manifest.json").bufferedReader().use {
            JSONObject(it.readText())
        }
        assertEquals(20, manifest.getInt("fps"))
        val clips = manifest.getJSONArray("clips")
        assertEquals(34, clips.length())
        val idsByVariant = mutableMapOf("2d" to mutableSetOf<String>(), "3d" to mutableSetOf<String>())
        var frameCount = 0
        for (clipIndex in 0 until clips.length()) {
            val clip = clips.getJSONObject(clipIndex)
            val id = clip.getString("id")
            val variant = clip.getString("variant")
            val frames = clip.getInt("frames")
            assertTrue("Unexpected Liva variant: $variant", idsByVariant.containsKey(variant))
            assertEquals("Only Repouso loops", id == "idle", clip.getBoolean("loop"))
            idsByVariant.getValue(variant).add(id)

            val fallback = "$basePath/drawable/liva_${variant}_${id}.webp"
            assertTrue("Missing Liva fallback $fallback", app.assets.open(fallback).use { it.read() >= 0 })
            for (frameIndex in 0 until frames) {
                val filename = frameIndex.toString().padStart(3, '0') + ".png"
                val path = "$basePath/files/liva/$variant/$id/$filename"
                val bytes = app.assets.open(path).use { it.readBytes() }
                assertEquals("Invalid PNG signature: $path", "PNG", bytes.copyOfRange(1, 4).decodeToString())
                assertEquals("Unexpected frame width: $path", 320, java.nio.ByteBuffer.wrap(bytes, 16, 4).int)
                assertEquals("Unexpected frame height: $path", 320, java.nio.ByteBuffer.wrap(bytes, 20, 4).int)
                frameCount++
            }
        }
        assertEquals(17, idsByVariant.getValue("2d").size)
        assertEquals(idsByVariant.getValue("2d"), idsByVariant.getValue("3d"))
        assertEquals(1_044, frameCount)
    }
}
