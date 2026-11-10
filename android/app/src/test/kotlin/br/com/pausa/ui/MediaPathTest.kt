package br.com.pausa.ui

import java.nio.file.Files
import java.io.File
import org.junit.Test
import org.junit.Assert.*

class MediaPathTest {
    @Test fun `published cards can only read files beneath private Anki storage`() {
        val root=Files.createTempDirectory("media-published").toFile()
        try {
            File(root,"anki/deck").mkdirs();File(root,"anki/deck/image.png").writeBytes(byteArrayOf(1))
            File(root,"private.txt").writeText("private")
            assertNotNull(localAsset(root,"anki/deck/image.png"))
            assertNull(localAsset(root,"private.txt"));assertNull(localAsset(root,"anki/../private.txt"))
        } finally {root.deleteRecursively()}
    }
    @Test fun `preview resolves only files directly inside its own staging folder`() {
        val root=Files.createTempDirectory("media-preview").toFile()
        try {
            val stage=File(root,"stage").apply {mkdirs()}
            File(stage,"asset-0.png").writeBytes(byteArrayOf(1));File(root,"private.txt").writeText("private")
            assertNotNull(localPreviewAsset(stage,"asset-0.png"))
            assertNull(localPreviewAsset(stage,"../private.txt"));assertNull(localPreviewAsset(stage,"missing.png"))
        } finally {root.deleteRecursively()}
    }
}
