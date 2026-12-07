package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.tagsOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

class ImportServiceTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var store: NoteFileStore

    @Before
    fun setUp() {
        root = File(tmp.root, "Thoughtsky")
        store = NoteFileStore(FileStorage(root))
        store.ensureRoot()
    }

    private fun TestScope.service() = ImportService(NoteRepository(store, StandardTestDispatcher(testScheduler)), store)

    private fun file(name: String, text: String): Pair<String, InputStream> =
        name to ByteArrayInputStream(text.toByteArray(Charsets.UTF_8))

    private fun textOf(name: String) = String(File(root, name).readBytes(), Charsets.UTF_8)

    private fun notes() = root.listFiles()!!.filter { it.isFile && it.name.endsWith(".md") }.map { it.name }.sorted()

    // IMP-01 AC 2: .md e .txt viram uma nota cada, com o texto do arquivo e o nome pela regra do título
    @Test
    fun mdAndTxtBecomeNotesWithTheirText() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val result = ImportService(repo, store).import(
            listOf(file("plano.md", "# Plano da semana\n- [ ] revisar"), file("ideias.txt", "Comprar pão\nleite")),
            ImportOptions(),
        )

        assertEquals(ImportResult(ok = 2, failed = 0), result)
        assertEquals(listOf("Comprar pão.md", "Plano da semana.md"), notes())
        assertEquals("# Plano da semana\n- [ ] revisar", textOf("Plano da semana.md"))
        assertEquals("Comprar pão\nleite", textOf("Comprar pão.md"))
        // IMP-01 AC 6: a lista mostra as novas notas
        assertEquals(listOf("Comprar pão.md", "Plano da semana.md"), repo.notes.value.map { it.fileName }.sorted())
    }

    // IMP-01 AC 2: o nome segue a regra do título (caracteres proibidos viram "-"; sem título → "Sem título")
    @Test
    fun nameFollowsTheTitleRule() = runTest {
        service().import(listOf(file("a.md", "## Ata: 10/11\ntexto"), file("b.txt", "\n\n")), ImportOptions())

        assertEquals(listOf("Ata- 10-11.md", "Sem título.md"), notes())
    }

    // IMP-01 AC 2: colisão com nota existente → " 2"; a existente fica igual
    @Test
    fun collisionEntersWithSuffix() = runTest {
        File(root, "Plano.md").writeText("Plano\nmeu")

        service().import(listOf(file("plano.md", "Plano\nimportado")), ImportOptions())

        assertEquals(listOf("Plano 2.md", "Plano.md"), notes())
        assertEquals("Plano\nmeu", textOf("Plano.md"))
        assertEquals("Plano\nimportado", textOf("Plano 2.md"))
    }

    // IMP-01 edge case: o mesmo arquivo importado duas vezes → a segunda entra com " 2"
    @Test
    fun sameFileTwiceEntersWithSuffix() = runTest {
        val service = service()
        service.import(listOf(file("plano.md", "Plano\nx")), ImportOptions())
        service.import(listOf(file("plano.md", "Plano\nx")), ImportOptions())

        assertEquals(listOf("Plano 2.md", "Plano.md"), notes())
        assertEquals("Plano\nx", textOf("Plano 2.md"))
    }

    // IMP-01 AC 3 + Independent Test: "Usar nome do arquivo como título" põe "# <nome sem extensão>" na primeira linha
    @Test
    fun useFileNameAddsTitleLine() = runTest {
        val result = service().import(
            listOf(file("ideias.txt", "Comprar pão\nleite"), file("plano.semana.md", "")),
            ImportOptions(useFileName = true),
        )

        assertEquals(ImportResult(ok = 2, failed = 0), result)
        assertEquals("# ideias\nComprar pão\nleite", textOf("ideias.md"))
        assertEquals("# plano.semana", textOf("plano.semana.md"))
    }

    // IMP-01 AC 3: a primeira linha já é "# <nome>" → o texto fica como está
    @Test
    fun useFileNameKeepsExistingTitleLine() = runTest {
        service().import(listOf(file("ideias.md", "# ideias\nresto")), ImportOptions(useFileName = true))

        assertEquals(listOf("ideias.md"), notes())
        assertEquals("# ideias\nresto", textOf("ideias.md"))
    }

    // IMP-01 AC 4: "Evitar etiquetas involuntárias" troca por "\#" só os # que formariam tag
    @Test
    fun avoidAccidentalTagsEscapesOnlyTagHashes() = runTest {
        val text = "# Plano\nver #ideias e #casa/compras, C# a#b e `#codigo`\n## Sub\n#fim"

        service().import(listOf(file("plano.md", text)), ImportOptions(avoidAccidentalTags = true))

        val expected = "# Plano\nver \\#ideias e \\#casa/compras, C# a#b e `#codigo`\n## Sub\n\\#fim"
        assertEquals(expected, textOf("Plano.md"))
        // IMP-01 AC 5: o texto importado não tem mais tags
        assertEquals(emptyList<String>(), tagsOf(textOf("Plano.md")))
    }

    // IMP-01 AC 4 desligada (padrão): as tags ficam como estão
    @Test
    fun tagsStayWhenOptionIsOff() = runTest {
        service().import(listOf(file("plano.md", "Plano\n#ideias")), ImportOptions())

        assertEquals("Plano\n#ideias", textOf("Plano.md"))
    }

    // IMP-01 AC 3 + AC 4 juntas: o título do nome do arquivo não é escapado
    @Test
    fun bothOptionsTogether() = runTest {
        service().import(listOf(file("ideias.txt", "#casa leite")), ImportOptions(useFileName = true, avoidAccidentalTags = true))

        assertEquals("# ideias\n\\#casa leite", textOf("ideias.md"))
    }

    // IMP-01 edge case: UTF-8 inválido → os bytes inválidos viram "�"
    @Test
    fun invalidUtf8BecomesReplacementChar() = runTest {
        val bytes = byteArrayOf(0x41, 0xC3.toByte(), 0x28, 0x0A, 0x62)

        service().import(listOf("velho.txt" to ByteArrayInputStream(bytes)), ImportOptions())

        assertEquals(listOf("A\uFFFD(.md"), notes())
        assertArrayEquals("A\uFFFD(\nb".toByteArray(Charsets.UTF_8), File(root, "A\uFFFD(.md").readBytes())
    }

    // IMP-01 AC 6: arquivo que falha (leitura ou gravação) é pulado e conta em "failed"; os outros entram
    @Test
    fun failingFilesCountAsFailed() = runTest {
        val unreadable = object : InputStream() {
            override fun read(): Int = throw IOException("sem permissão")
        }
        // "Travada.md" cannot be written: its temporary file's path is taken by a folder
        File(root, "Travada.md.tmp").mkdirs()

        val result = service().import(
            listOf("ruim.md" to unreadable, file("travada.md", "Travada\nx"), file("boa.md", "Boa\nnota")),
            ImportOptions(),
        )

        assertEquals(ImportResult(ok = 1, failed = 2), result)
        assertEquals(listOf("Boa.md"), notes())
        assertFalse(File(root, "Travada.md").exists())
    }

    // IMP-01 (tipos aceitos): só .md e .txt, sem diferenciar maiúsculas; os outros contam como erro e não viram nota
    @Test
    fun onlyMdAndTxtFilesAreImported() = runTest {
        val result = service().import(
            listOf(file("tabela.csv", "Tabela\na,b"), file("NOTA.MD", "Nota\nmaiúscula"), file("Lista.TXT", "Lista"), file("semextensao", "Sem")),
            ImportOptions(),
        )

        assertEquals(ImportResult(ok = 2, failed = 2), result)
        assertEquals(listOf("Lista.md", "Nota.md"), notes())
        assertEquals("Nota\nmaiúscula", textOf("Nota.md"))
    }
}
