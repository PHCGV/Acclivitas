package br.com.acclivitas.prototype.decks

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import br.com.acclivitas.prototype.TestApplication
import br.com.acclivitas.prototype.media.AndroidLocalMediaGateway
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocalMediaSafetyTest {
    @Test fun ownedImagesAreBoundedAndRemoteTraversalAndEscapingLinksAreRejected() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<TestApplication>()
        try {
            val gateway = AndroidLocalMediaGateway(app)
            val relative = "anki-media/${"a".repeat(64)}/sample.png"
            val image = File(app.filesDir, relative).apply { parentFile.mkdirs() }
            val original = Bitmap.createBitmap(2048, 512, Bitmap.Config.ARGB_8888)
            image.outputStream().use { original.compress(Bitmap.CompressFormat.PNG, 100, it) }
            original.recycle()
            val decoded = gateway.image(relative)!!
            assertTrue(decoded.width <= 1024 && decoded.height <= 1024)
            assertNull(gateway.localFile("https://example.org/image.png"))
            assertNull(gateway.localFile("anki-media/${"a".repeat(64)}/../../secret"))
            assertNull(gateway.localFile(image.absolutePath))
            val private = File(app.filesDir, "private.png").apply { writeBytes(image.readBytes()) }
            val link = File(image.parentFile, "link.png")
            java.nio.file.Files.createSymbolicLink(link.toPath(), private.toPath())
            assertNull(gateway.localFile("anki-media/${"a".repeat(64)}/link.png"))
            File(image.parentFile, "broken.png").writeText("not an image")
            assertNull(gateway.image("anki-media/${"a".repeat(64)}/broken.png"))
        } finally { app.graph.close(); app.testDbFile.delete() }
    }
}
