package dev.thoughtsky.app.data

import android.Manifest
import android.content.pm.ProviderInfo
import android.provider.DocumentsContract
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.Robolectric
import java.io.File

/**
 * AD-011: what the app needs from its notes folder, checked on both storages: [FileStorage] (the tests) and
 * [SafStorage] (the app) over [FakeDocumentsProvider], which behaves like Android's storage provider (no replace,
 * unique names on create and rename, no move onto a taken name).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
class StorageContractTest(private val kind: String) {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var storage: Storage

    @Before
    fun setUp() {
        root = tmp.newFolder("Thoughtsky")
        storage = when (kind) {
            "file" -> FileStorage(root)
            else -> {
                FakeDocumentsProvider.root = root
                val info = ProviderInfo().apply {
                    authority = FakeDocumentsProvider.AUTHORITY
                    exported = true
                    grantUriPermissions = true
                    readPermission = Manifest.permission.MANAGE_DOCUMENTS
                    writePermission = Manifest.permission.MANAGE_DOCUMENTS
                }
                Robolectric.buildContentProvider(FakeDocumentsProvider::class.java).create(info)
                val tree = DocumentsContract.buildTreeDocumentUri(FakeDocumentsProvider.AUTHORITY, FakeDocumentsProvider.ROOT_ID)
                SafStorage(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver) { tree }
            }
        }
    }

    private fun bytes(text: String) = text.toByteArray(Charsets.UTF_8)

    private fun names(dir: File = root) = dir.list()!!.sorted()

    @Test
    fun writeCreatesTheFileAndItsFolderAndReadsItBack() {
        storage.write("x.md", bytes("um"))
        storage.write("anexos/a.png", bytes("img"))
        assertArrayEquals(bytes("um"), storage.read("x.md"))
        assertEquals("img", File(root, "anexos/a.png").readText())
        assertTrue(storage.isFile("x.md"))
        assertFalse(storage.isFile("anexos"))
        assertEquals(listOf("anexos", "x.md"), names())
    }

    @Test
    fun writeReplacesWithoutLeavingCopiesOrTmp() {
        storage.write("x.md", bytes("um"))
        storage.write("x.md", bytes("dois"))
        assertArrayEquals(bytes("dois"), storage.read("x.md"))
        assertEquals(listOf("x.md"), names())
    }

    @Test
    fun filesListsOnlyTheFilesOfAFolder() {
        storage.write("a.md", bytes("a"))
        storage.write(".lixeira/b.md", bytes("b"))
        assertEquals(listOf("a.md"), storage.files().map { it.name })
        assertEquals(listOf("b.md"), storage.files(".lixeira").map { it.name })
        assertEquals(emptyList<StorageEntry>(), storage.files("Modelos"))
    }

    @Test
    fun missingFilesReadAsNothing() {
        assertNull(storage.read("nada.md"))
        assertNull(storage.open("nada.md"))
        assertNull(storage.modifiedAt("nada.md"))
        assertFalse(storage.isFile("nada.md"))
        assertTrue(storage.delete("nada.md"))
    }

    @Test
    fun moveRenamesInTheSameFolder() {
        storage.write("Velho.md", bytes("v"))
        storage.move("Velho.md", "Novo.md")
        assertEquals(listOf("Novo.md"), names())
        assertArrayEquals(bytes("v"), storage.read("Novo.md"))
    }

    @Test
    fun moveToAnotherFolderUnderTheSameOrAnotherName() {
        storage.makeDir(".lixeira")
        storage.write("a.md", bytes("a"))
        storage.write("b.md", bytes("b"))
        storage.write(".lixeira/b.md", bytes("velha"))
        storage.move("a.md", ".lixeira/a.md")
        storage.move("b.md", ".lixeira/b 2.md")
        assertEquals(listOf(".lixeira"), names())
        assertEquals(listOf("a.md", "b 2.md", "b.md"), names(File(root, ".lixeira")))
        assertArrayEquals(bytes("b"), storage.read(".lixeira/b 2.md"))
        storage.move(".lixeira/b 2.md", "b.md")
        assertArrayEquals(bytes("b"), storage.read("b.md"))
    }

    @Test
    fun deleteRemovesTheFile() {
        storage.write("x.md", bytes("x"))
        assertTrue(storage.delete("x.md"))
        assertEquals(emptyList<String>(), names())
    }

    @Test
    fun makeDirIsIdempotent() {
        storage.makeDir(".lixeira")
        storage.makeDir(".lixeira")
        assertEquals(listOf(".lixeira"), names())
    }

    @Test
    fun aChangeMadeOutsideShowsUpInTheNextListing() {
        storage.write("a.md", bytes("a"))
        assertEquals(listOf("a.md"), storage.files().map { it.name })
        File(root, "Syncthing.md").writeText("s")
        assertEquals(listOf("Syncthing.md", "a.md"), storage.files().map { it.name }.sorted())
        assertArrayEquals(bytes("s"), storage.read("Syncthing.md"))
    }

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun kinds() = listOf(arrayOf("file"), arrayOf("saf"))
    }
}
