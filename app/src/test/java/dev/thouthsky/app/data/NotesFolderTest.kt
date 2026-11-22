package dev.thouthsky.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Ajuste de uso 2026-11-22: a pasta das notas passa a Documents/Thoughtsky, sem misturar pastas. */
class NotesFolderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val documents by lazy { tmp.root }
    private fun dir(name: String) = File(documents, name)

    @Test
    fun freshInstallUsesThoughtsky() {
        assertEquals(dir("Thoughtsky"), resolveNotesFolder(documents))
    }

    @Test
    fun oldFolderIsMovedWhenTheNewOneIsMissing() {
        dir("Thouthsky").mkdirs()
        File(dir("Thouthsky"), "Ideia.md").writeText("Ideia")
        File(dir("Thouthsky"), ".thouthsky.json").writeText("{}")

        assertEquals(dir("Thoughtsky"), resolveNotesFolder(documents))
        assertFalse(dir("Thouthsky").exists())
        assertEquals("Ideia", File(dir("Thoughtsky"), "Ideia.md").readText())
        assertEquals("{}", File(dir("Thoughtsky"), ".thouthsky.json").readText())
    }

    @Test
    fun oldFolderIsMovedOverAnEmptyNewOne() {
        dir("Thouthsky").mkdirs()
        File(dir("Thouthsky"), "Ideia.md").writeText("Ideia")
        dir("Thoughtsky").mkdirs()

        assertEquals(dir("Thoughtsky"), resolveNotesFolder(documents))
        assertEquals(listOf("Ideia.md"), dir("Thoughtsky").list()!!.toList())
    }

    @Test
    fun bothWithFilesKeepsTheOldOneAndMixesNothing() {
        dir("Thouthsky").mkdirs()
        File(dir("Thouthsky"), "Ideia.md").writeText("Ideia")
        dir("Thoughtsky").mkdirs()
        File(dir("Thoughtsky"), "antigo.txt").writeText("flutter")

        assertEquals(dir("Thouthsky"), resolveNotesFolder(documents))
        assertEquals(listOf("Ideia.md"), dir("Thouthsky").list()!!.toList())
        assertEquals(listOf("antigo.txt"), dir("Thoughtsky").list()!!.toList())
    }

    @Test
    fun alreadyMovedStaysInThoughtsky() {
        dir("Thoughtsky").mkdirs()
        File(dir("Thoughtsky"), "Ideia.md").writeText("Ideia")
        assertEquals(dir("Thoughtsky"), resolveNotesFolder(documents))
    }
}
