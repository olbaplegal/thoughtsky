package dev.thouthsky.app.data

import dev.thouthsky.app.domain.NoteMeta
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MetaStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var store: MetaStore

    private val file get() = File(root, ".thouthsky.json")

    @Before
    fun setUp() {
        root = tmp.newFolder("Thouthsky")
        store = MetaStore(root)
    }

    // META-01 / Fixar AC 2 + Bloquear AC 2: ida e volta preserva os conjuntos
    @Test
    fun writeThenReadPreservesSets() {
        val meta = NoteMeta(pinned = setOf("Nota.md", "Outra.md"), locked = setOf(".lixeira/Velha.md", "Nota.md"))
        store.write(meta)
        assertEquals(meta, store.read())
    }

    // Design: formato {"version":1,"pinned":[…],"locked":[…]}
    @Test
    fun writeUsesDocumentedFormat() {
        store.write(NoteMeta(pinned = setOf("Nota.md"), locked = setOf(".lixeira/Velha.md")))
        assertEquals("""{"version":1,"pinned":["Nota.md"],"locked":[".lixeira/Velha.md"]}""", file.readText())
    }

    @Test
    fun readsFileInDocumentedFormat() {
        file.writeText("""{"version":1,"pinned":["A.md","B.md"],"locked":["C.md"]}""")
        assertEquals(NoteMeta(pinned = setOf("A.md", "B.md"), locked = setOf("C.md")), store.read())
    }

    // Fixar AC 6: arquivo ausente → nada fixado
    @Test
    fun missingFileReadsAsEmpty() {
        assertEquals(NoteMeta(), store.read())
    }

    // Fixar AC 6: JSON inválido → nada fixado, sem exceção
    @Test
    fun invalidJsonReadsAsEmptyWithoutThrowing() {
        for (content in listOf("{não é json", "", "[1,2]", """{"version":1,"pinned":"Nota.md"}""")) {
            file.writeText(content)
            assertEquals("content: $content", NoteMeta(), store.read())
        }
    }

    // Assumption: corrompido é reescrito na próxima mudança
    @Test
    fun writeReplacesInvalidFile() {
        file.writeText("{lixo")
        store.write(NoteMeta(pinned = setOf("Nota.md")))
        assertEquals("""{"version":1,"pinned":["Nota.md"],"locked":[]}""", file.readText())
    }

    // Gravação atômica: não sobra .tmp
    @Test
    fun writeLeavesNoTmpFile() {
        store.write(NoteMeta(pinned = setOf("Nota.md")))
        store.write(NoteMeta())
        assertEquals(listOf(".thouthsky.json"), root.list()!!.toList())
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", file.readText())
    }

    // Menu-nota ARQ-01 AC 1: arquivar grava "archived" no .thouthsky.json (ida e volta)
    @Test
    fun writesAndReadsArchived() {
        val meta = NoteMeta(pinned = setOf("A.md"), archived = setOf("Velha.md", ".lixeira/X.md"))
        store.write(meta)
        assertEquals("""{"version":1,"pinned":["A.md"],"locked":[],"archived":[".lixeira/X.md","Velha.md"]}""", file.readText())
        assertEquals(meta, store.read())
    }

    // Menu-nota design: arquivo antigo, sem a chave "archived", lê com o conjunto vazio
    @Test
    fun oldFileWithoutArchivedKeyReadsEmptyArchived() {
        file.writeText("""{"version":1,"pinned":["A.md"],"locked":["B.md"]}""")
        assertEquals(NoteMeta(pinned = setOf("A.md"), locked = setOf("B.md")), store.read())
        assertEquals(emptySet<String>(), store.read().archived)
    }
}
