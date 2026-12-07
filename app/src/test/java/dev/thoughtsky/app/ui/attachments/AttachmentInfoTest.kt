package dev.thoughtsky.app.ui.attachments

import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.data.StoredFile
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** ANX-01, ANX-02, ANX-03: the kind and size of an attachment (the real decoder, over native graphics) and the fake. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AttachmentInfoTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val real = BitmapAttachmentImages(Dispatchers.Unconfined)

    private fun png(name: String, width: Int, height: Int): File = File(tmp.root, name).also { file ->
        file.outputStream().use { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val storage by lazy { FileStorage(tmp.root) }

    /** [file] of the temporary folder as the screens see it. */
    private fun stored(file: File) = StoredFile(storage, file.name)

    private fun kind(file: File, image: Boolean) = runBlocking { real.kind(stored(file), image) }

    @Test
    fun missingFileIsMissing() {
        assertEquals(AttachmentKind.Missing, kind(File(tmp.root, "nao-existe.png"), image = true))
        assertEquals(AttachmentKind.Missing, kind(File(tmp.root, "nao-existe.pdf"), image = false))
    }

    @Test
    fun nonImageExtensionIsFile() {
        val pdf = File(tmp.root, "a.pdf").apply { writeText("%PDF-1.4") }
        assertEquals(AttachmentKind.File, kind(pdf, image = false))
    }

    @Test
    fun bytesThatAreNotAnImageWithAnImageExtensionAreFile() {
        val fake = File(tmp.root, "falsa.jpg").apply { writeText("isto nao e uma imagem") }
        assertEquals(AttachmentKind.File, kind(fake, image = true))
    }

    @Test
    fun validPngIsAnImageWithItsSize() {
        assertEquals(AttachmentKind.Image(30, 20), kind(png("a.png", 30, 20), image = true))
    }

    @Test
    fun bitmapIsDecodedToTheTargetWidthAndCached() {
        val file = png("grande.png", 400, 200)
        val first = runBlocking { real.bitmap(stored(file), 100) }
        assertNotNull(first)
        assertEquals(100, first!!.width)
        assertEquals(50, first.height)
        assertTrue(first === runBlocking { real.bitmap(stored(file), 100) })
    }

    @Test
    fun bitmapOfASmallerImageKeepsItsSizeAndOfNonImageIsNull() {
        assertEquals(30, runBlocking { real.bitmap(stored(png("p.png", 30, 20)), 500) }!!.width)
        val fake = File(tmp.root, "falsa.jpg").apply { writeText("nada") }
        assertNull(runBlocking { real.bitmap(stored(fake), 100) })
    }

    // the fake the UI tests use
    @Test
    fun fakeFollowsTheSameKindRules() {
        val fake = FakeAttachmentImages(sizes = mapOf("a.png" to (300 to 200)), undecodable = setOf("x.jpg"))
        val a = File(tmp.root, "a.png").apply { writeText("x") }
        val b = File(tmp.root, "b.png").apply { writeText("x") }
        val x = File(tmp.root, "x.jpg").apply { writeText("x") }
        val pdf = File(tmp.root, "c.pdf").apply { writeText("x") }
        runBlocking {
            assertEquals(AttachmentKind.Image(300, 200), fake.kind(stored(a), true))
            assertEquals(AttachmentKind.Image(1000, 500), fake.kind(stored(b), true))
            assertEquals(AttachmentKind.File, fake.kind(stored(x), true))
            assertEquals(AttachmentKind.File, fake.kind(stored(pdf), false))
            assertEquals(AttachmentKind.Missing, fake.kind(stored(File(tmp.root, "z.png")), true))
            assertNotNull(fake.bitmap(stored(a), 100))
            assertNull(fake.bitmap(stored(x), 100))
        }
    }
}
