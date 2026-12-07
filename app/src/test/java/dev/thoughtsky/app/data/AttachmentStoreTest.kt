package dev.thoughtsky.app.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/** ANX-01 AC 3, 4 and 9, ANX-02, ANX-06: the `anexos/` folder. */
class AttachmentStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var store: AttachmentStore

    @Before
    fun setUp() {
        root = File(tmp.root, "Thoughtsky")
        store = AttachmentStore(FileStorage(root))
    }

    private val bytes = byteArrayOf(1, 2, 3, 0, -1, 127)

    private fun copy(name: String, content: ByteArray = bytes) = store.copyIn(name) { ByteArrayInputStream(content) }

    private fun namesOnDisk() = File(root, "anexos").list()!!.sorted()

    @Test
    fun firstCopyCreatesTheFolderAndKeepsTheBytes() {
        assertFalse(File(root, "anexos").exists())
        assertEquals("anexos/praia.jpg", copy("praia.jpg"))
        assertTrue(File(root, "anexos").isDirectory)
        assertArrayEquals(bytes, File(root, "anexos/praia.jpg").readBytes())
        assertArrayEquals(bytes, store.file("anexos/praia.jpg").open()!!.use { it.readBytes() })
    }

    @Test
    fun repeatedNameGetsTheNextNumber() {
        copy("praia.jpg", byteArrayOf(1))
        assertEquals("anexos/praia 2.jpg", copy("praia.jpg", byteArrayOf(2)))
        assertEquals("anexos/PRAIA 3.JPG", copy("PRAIA.JPG", byteArrayOf(3)))
        assertArrayEquals(byteArrayOf(1), File(root, "anexos/praia.jpg").readBytes())
        assertArrayEquals(byteArrayOf(2), File(root, "anexos/praia 2.jpg").readBytes())
        assertEquals(setOf("praia.jpg", "praia 2.jpg", "PRAIA 3.JPG"), store.names())
    }

    @Test
    fun streamFailureThrowsAndLeavesNothing() {
        copy("a.png")
        val failing = object : InputStream() {
            var sent = false
            override fun read(): Int = if (!sent) { sent = true; 7 } else throw IOException("disco cheio")
        }
        try {
            store.copyIn("b.png") { failing }
            fail("expected IOException")
        } catch (expected: IOException) {
            // ok
        }
        assertEquals(listOf("a.png"), namesOnDisk())
    }

    @Test
    fun failureOpeningTheStreamLeavesNoTmp() {
        try {
            store.copyIn("b.png") { throw IOException("sem acesso") }
            fail("expected IOException")
        } catch (expected: IOException) {
            // ok
        }
        assertEquals(emptyList<String>(), namesOnDisk())
    }

    @Test
    fun namesIsEmptyWithoutTheFolder() {
        assertEquals(emptySet<String>(), store.names())
    }

    @Test
    fun aDisplayNameWithAPathKeepsOnlyTheName() {
        assertEquals("anexos/x.pdf", copy("../outra/x.pdf"))
        assertEquals(listOf("x.pdf"), namesOnDisk())
    }

    @Test
    fun deleteUnreferencedDeletesOnlyCandidatesNotCited() {
        listOf("a.png", "b.png", "c.png", "feito-a-mao.pdf").forEach { copy(it) }
        store.deleteUnreferenced(setOf("a.png", "b.png", "inexistente.png"), setOf("b.png"))
        assertEquals(listOf("b.png", "c.png", "feito-a-mao.pdf"), namesOnDisk())
    }
}
