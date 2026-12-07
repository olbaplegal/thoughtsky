package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.NoteTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** MOD-01: os modelos são os .md da pasta Modelos. */
class TemplateStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val dir get() = File(tmp.root, "Modelos")
    private val store by lazy { TemplateStore(FileStorage(tmp.root)) }

    @Test
    fun noFolderMeansNoTemplates() = assertEquals(emptyList<NoteTemplate>(), store.list())

    // Salvar usa a primeira linha como nome ("Reunião 2" se já existe); a lista vem por nome, só os .md
    @Test
    fun savesByTitleListsByNameAndDeletes() {
        assertEquals("Reunião", store.save("Reunião\n## Pauta"))
        assertEquals("Reunião 2", store.save("Reunião\noutra"))
        assertEquals("Compras", store.save("Compras\n- "))
        File(dir, "nota.txt").writeText("x")
        assertEquals(listOf("Compras", "Reunião", "Reunião 2"), store.list().map { it.name })
        assertEquals("Reunião\n## Pauta", store.list()[1].text)
        assertTrue(store.delete("Reunião 2"))
        assertEquals(listOf("Compras", "Reunião"), store.list().map { it.name })
    }
}
