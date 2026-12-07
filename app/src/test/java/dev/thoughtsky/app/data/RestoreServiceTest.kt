package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.NoteMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class RestoreServiceTest {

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

    private fun utf8(text: String) = text.toByteArray(Charsets.UTF_8)

    private fun put(path: String, text: String) = File(root, path).also { it.parentFile!!.mkdirs(); it.writeText(text) }

    private fun bytesOf(path: String) = File(root, path).readBytes()

    /** A zip with [entries] (name → bytes), in this order. */
    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out, Charsets.UTF_8).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun metaJson(meta: NoteMeta): ByteArray {
        val dir = tmp.newFolder()
        MetaStore(FileStorage(dir)).write(meta)
        return File(dir, ".thoughtsky.json").readBytes()
    }

    /**
     * Every file under [root] but the marks file: relative path → bytes and modification time, and the marks apart
     * (a reload records the creation times in `.thoughtsky.json`, AD-010).
     */
    private fun snapshot(): Pair<Map<String, Pair<List<Byte>, Long>>, NoteMeta> =
        root.walkTopDown().filter { it.isFile && it.name != META_FILE_NAME }
            .associate { it.relativeTo(root).path to (it.readBytes().toList() to it.lastModified()) } to MetaStore(FileStorage(root)).read().marks()

    private fun files() = root.walkTopDown().filter { it.isFile && it.name != META_FILE_NAME }.map { it.relativeTo(root).path }.sorted().toList()

    // BKP-02 AC 3 + Independent Test: a nota apagada para sempre volta; a igual fica como está (ignorada)
    @Test
    fun restoresDeletedNoteAndIgnoresIdenticalOne() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Igual.md", "Igual\ntexto").setLastModified(1_000_000L)
        val backup = zip("Apagada.md" to utf8("Apagada\nvolta"), "Igual.md" to utf8("Igual\ntexto"))

        val result = RestoreService(repo, store).restore(ByteArrayInputStream(backup))

        assertEquals(RestoreResult.RESTORED, result)
        assertEquals(listOf(".lixeira", "Apagada.md", "Igual.md"), root.list()!!.sorted() - META_FILE_NAME)
        assertArrayEquals(utf8("Apagada\nvolta"), bytesOf("Apagada.md"))
        assertEquals(1_000_000L, File(root, "Igual.md").lastModified())
        // BKP-02 AC 4: a lista é recarregada
        assertEquals(listOf("Apagada.md", "Igual.md"), repo.notes.value.map { it.fileName }.sorted())
    }

    // BKP-02 AC 3 + AC 4: mesmo nome e conteúdo diferente → " 2" (e " 3"); as marcas do backup seguem o nome final
    @Test
    fun differentContentEntersWithSuffixAndMarksFollowFinalName() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Plano.md", "Plano\nmudado")
        put("Ideia.md", "Ideia\natual")
        put("Ideia 2.md", "Ideia\noutra")
        MetaStore(FileStorage(root)).write(NoteMeta(locked = setOf("Plano.md")))
        val backup = zip(
            "Plano.md" to utf8("Plano\noriginal"),
            "Ideia.md" to utf8("Ideia\ndo backup"),
            ".thoughtsky.json" to metaJson(NoteMeta(pinned = setOf("Plano.md"), archived = setOf("Ideia.md"))),
        )

        val result = RestoreService(repo, store).restore(ByteArrayInputStream(backup))

        assertEquals(RestoreResult.RESTORED, result)
        assertArrayEquals(utf8("Plano\nmudado"), bytesOf("Plano.md"))
        assertArrayEquals(utf8("Plano\noriginal"), bytesOf("Plano 2.md"))
        assertArrayEquals(utf8("Ideia\natual"), bytesOf("Ideia.md"))
        assertArrayEquals(utf8("Ideia\noutra"), bytesOf("Ideia 2.md"))
        assertArrayEquals(utf8("Ideia\ndo backup"), bytesOf("Ideia 3.md"))
        assertEquals(
            NoteMeta(pinned = setOf("Plano 2.md"), locked = setOf("Plano.md"), archived = setOf("Ideia 3.md")),
            MetaStore(FileStorage(root)).read().marks(),
        )
        assertEquals(MetaStore(FileStorage(root)).read(), repo.meta.value)
    }

    // BKP-02 edge case (restaurar é idempotente): o mesmo backup restaurado de novo após um conflito não cria " 3"
    @Test
    fun restoringTheSameBackupTwiceAddsNothing() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Plano.md", "Plano\nmudado")
        put(".lixeira/Velha.md", "Velha\nagora")
        val backup = zip(
            "Plano.md" to utf8("Plano\noriginal"),
            ".lixeira/Velha.md" to utf8("Velha\nantes"),
            ".thoughtsky.json" to metaJson(NoteMeta(pinned = setOf("Plano.md"), locked = setOf(".lixeira/Velha.md"))),
        )

        assertEquals(RestoreResult.RESTORED, RestoreService(repo, store).restore(ByteArrayInputStream(backup)))
        val afterFirst = snapshot()
        assertEquals(RestoreResult.RESTORED, RestoreService(repo, store).restore(ByteArrayInputStream(backup)))

        assertEquals(afterFirst, snapshot())
        assertEquals(listOf(".lixeira/Velha 2.md", ".lixeira/Velha.md", "Plano 2.md", "Plano.md"), files())
        assertEquals(NoteMeta(pinned = setOf("Plano 2.md"), locked = setOf(".lixeira/Velha 2.md")), MetaStore(FileStorage(root)).read().marks())
    }

    // BKP-02 edge case: um conteúdo diferente de todas as cópias ainda entra com o próximo sufixo livre
    @Test
    fun differentContentAfterCopiesGetsNextFreeSuffix() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Plano.md", "Plano\nmudado")
        put("Plano 2.md", "Plano\noriginal")
        put("Plano 10.md", "Plano\nnovo")
        put("Planos 3.md", "Plano\noutro")
        put(".lixeira/Velha.md", "Velha\nagora")
        put(".lixeira/Velha 2.md", "Velha\nantes")
        val backup = zip("Plano.md" to utf8("Plano\noutro"), ".lixeira/Velha.md" to utf8("Velha\nterceira"))

        assertEquals(RestoreResult.RESTORED, RestoreService(repo, store).restore(ByteArrayInputStream(backup)))

        assertArrayEquals(utf8("Plano\noutro"), bytesOf("Plano 3.md"))
        assertArrayEquals(utf8("Velha\nterceira"), bytesOf(".lixeira/Velha 3.md"))
        assertEquals(
            listOf(".lixeira/Velha 2.md", ".lixeira/Velha 3.md", ".lixeira/Velha.md", "Plano 10.md", "Plano 2.md", "Plano 3.md", "Plano.md", "Planos 3.md"),
            files(),
        )
    }

    // BKP-02 edge case: uma cópia " 10" com o mesmo conteúdo também conta como já restaurada
    @Test
    fun copyWithTwoDigitSuffixCountsAsAlreadyRestored() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Plano.md", "Plano\nmudado")
        put("Plano 10.md", "Plano\noriginal")
        val before = snapshot()

        assertEquals(RestoreResult.RESTORED, RestoreService(repo, store).restore(ByteArrayInputStream(zip("Plano.md" to utf8("Plano\noriginal")))))

        assertEquals(before, snapshot())
    }

    // BKP-02 AC 3 + AC 4: a lixeira do backup volta para a lixeira, com as marcas `.lixeira/<nome final>`
    @Test
    fun trashIsRestoredWithItsMarks() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put(".lixeira/Velha.md", "Velha\nagora")
        val backup = zip(
            ".lixeira/Velha.md" to utf8("Velha\nantes"),
            ".lixeira/Sumida.md" to utf8("Sumida"),
            ".thoughtsky.json" to metaJson(NoteMeta(locked = setOf(".lixeira/Velha.md", ".lixeira/Sumida.md"))),
        )

        val result = RestoreService(repo, store).restore(ByteArrayInputStream(backup))

        assertEquals(RestoreResult.RESTORED, result)
        assertEquals(listOf(".lixeira/Sumida.md", ".lixeira/Velha 2.md", ".lixeira/Velha.md"), files())
        assertArrayEquals(utf8("Velha\nantes"), bytesOf(".lixeira/Velha 2.md"))
        assertArrayEquals(utf8("Velha\nagora"), bytesOf(".lixeira/Velha.md"))
        assertEquals(NoteMeta(locked = setOf(".lixeira/Velha 2.md", ".lixeira/Sumida.md")), MetaStore(FileStorage(root)).read().marks())
        assertEquals(listOf("Sumida.md", "Velha 2.md", "Velha.md"), repo.trash.value.map { it.fileName }.sorted())
    }

    // BKP-02 AC 5: só o .thoughtsky.json já é um backup válido
    @Test
    fun metaOnlyBackupIsValid() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A")
        val backup = zip(".thoughtsky.json" to metaJson(NoteMeta(pinned = setOf("A.md"))))

        assertEquals(RestoreResult.RESTORED, RestoreService(repo, store).restore(ByteArrayInputStream(backup)))
        assertEquals(listOf("A.md"), files())
    }

    // Renomeação (2026-12-07): um backup de antes traz as marcas em .thouthsky.json e elas valem
    @Test
    fun backupWithTheOldMarksNameRestoresTheMarks() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val backup = zip("A.md" to utf8("A"), OLD_META_FILE_NAME to metaJson(NoteMeta(locked = setOf("A.md"))))

        assertEquals(RestoreResult.RESTORED, RestoreService(repo, store).restore(ByteArrayInputStream(backup)))
        assertEquals(setOf("A.md"), MetaStore(FileStorage(root)).read().locked)
    }

    // BKP-02 AC 5: sem nenhum .md nem .thoughtsky.json, ou zip corrompido → INVALID e nada muda
    @Test
    fun invalidBackupsChangeNothing() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A\natual").setLastModified(1_000_000L)
        put(".thoughtsky.json", "{}").setLastModified(2_000_000L)
        val before = snapshot()
        val real = zip("B.md" to utf8("B\n".repeat(500)))
        val inputs = mapOf(
            "sem notas" to zip("foto.png" to byteArrayOf(1, 2), "nota.txt" to utf8("texto"), "B.md.tmp" to utf8("x")),
            "zip vazio" to zip(),
            "não é zip" to utf8("isto não é um zip"),
            "zip cortado" to real.copyOf(real.size / 2),
            "zip com bytes trocados" to real.copyOf().also { it[36] = (it[36].toInt() xor 0xFF).toByte() },
        )

        for ((case, bytes) in inputs) {
            val result = RestoreService(repo, store).restore(ByteArrayInputStream(bytes))
            assertEquals(case, RestoreResult.INVALID, result)
            assertEquals(case, before, snapshot())
        }
    }

    // BKP-02 edge case (zip slip): cada caminho fora da pasta é ignorado; a nota válida do mesmo zip entra
    @Test
    fun entriesOutsideTheFolderAreIgnored() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val malicious = listOf("../x.md", "/abs.md", ".lixeira/../y.md", "..\\z.md", "sub/w.md", ".lixeira/sub/v.md", "../.thoughtsky.json")

        for (name in malicious) {
            val backup = zip("ok.md" to utf8("ok"), name to utf8("ruim"))
            assertEquals(name, RestoreResult.RESTORED, RestoreService(repo, store).restore(ByteArrayInputStream(backup)))
            assertEquals(name, listOf("ok.md"), files())
            assertEquals(name, listOf("Thoughtsky"), tmp.root.list()!!.toList())
        }
    }

    // BKP-02 edge case: um zip só com caminhos fora da pasta não é um backup
    @Test
    fun zipWithOnlyOutsidePathsIsInvalid() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val backup = zip("../x.md" to utf8("ruim"), "/abs.md" to utf8("ruim"))

        assertEquals(RestoreResult.INVALID, RestoreService(repo, store).restore(ByteArrayInputStream(backup)))
        assertEquals(emptyList<String>(), files())
        assertEquals(listOf("Thoughtsky"), tmp.root.list()!!.toList())
    }

    // BKP-02 AC 6: a cópia falha no meio → FAILED; o que já existia fica intacto e nada é apagado
    @Test
    fun failureMidwayKeepsExistingNotes() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Antiga.md", "Antiga\nfica").setLastModified(1_000_000L)
        put("B.md", "B\natual").setLastModified(2_000_000L)
        // B 2.md cannot be written: its temporary file's path is taken by a folder
        File(root, "B 2.md.tmp").mkdirs()
        val backup = zip("A.md" to utf8("A"), "B.md" to utf8("B\nbackup"), "C.md" to utf8("C"))

        val result = RestoreService(repo, store).restore(ByteArrayInputStream(backup))

        assertEquals(RestoreResult.FAILED, result)
        assertArrayEquals(utf8("Antiga\nfica"), bytesOf("Antiga.md"))
        assertEquals(1_000_000L, File(root, "Antiga.md").lastModified())
        assertArrayEquals(utf8("B\natual"), bytesOf("B.md"))
        assertEquals(2_000_000L, File(root, "B.md").lastModified())
        assertArrayEquals(utf8("A"), bytesOf("A.md"))
        assertFalse(File(root, "B 2.md").exists())
        assertEquals(listOf("A.md", "Antiga.md", "B.md"), repo.notes.value.map { it.fileName }.sorted())
    }

    // BKP-02 edge case: a gravação das marcas falha → nenhuma nota bloqueada no backup aparece desbloqueada
    @Test
    fun failingMarksWriteRestoresNoNote() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Antiga.md", "Antiga\nfica")
        MetaStore(FileStorage(root)).write(NoteMeta(pinned = setOf("Antiga.md")))
        // .thoughtsky.json cannot be written: its temporary file's path is taken by a folder
        File(root, ".thoughtsky.json.tmp").mkdirs()
        val backup = zip(
            "Segredo.md" to utf8("Segredo\nprivado"),
            "Livre.md" to utf8("Livre"),
            ".thoughtsky.json" to metaJson(NoteMeta(locked = setOf("Segredo.md"))),
        )

        val result = RestoreService(repo, store).restore(ByteArrayInputStream(backup))

        assertEquals(RestoreResult.FAILED, result)
        assertFalse(File(root, "Segredo.md").exists())
        assertFalse(File(root, "Livre.md").exists())
        assertEquals(listOf("Antiga.md"), repo.notes.value.map { it.fileName })
        assertEquals(NoteMeta(pinned = setOf("Antiga.md")), MetaStore(FileStorage(root)).read().marks())
    }

    // BKP-02 edge case: a cópia falha no meio → as notas bloqueadas já copiadas ficam bloqueadas, sem marcas soltas
    @Test
    fun failureMidwayKeepsCopiedLockedNotesLocked() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("B.md", "B\natual")
        File(root, "B 2.md.tmp").mkdirs()
        val backup = zip(
            "A.md" to utf8("A"),
            "B.md" to utf8("B\nbackup"),
            ".thoughtsky.json" to metaJson(NoteMeta(locked = setOf("A.md", "B.md"))),
        )

        val result = RestoreService(repo, store).restore(ByteArrayInputStream(backup))

        assertEquals(RestoreResult.FAILED, result)
        assertArrayEquals(utf8("A"), bytesOf("A.md"))
        assertEquals(NoteMeta(locked = setOf("A.md")), MetaStore(FileStorage(root)).read().marks())
        assertEquals(setOf("A.md"), repo.meta.value.locked)
    }

    // BKP-02 edge case: .thoughtsky.json do backup inválido → as notas gravadas entram bloqueadas; as marcas atuais ficam
    @Test
    fun invalidBackupMarksLockEveryWrittenNote() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Plano.md", "Plano\natual")
        put("Igual.md", "Igual")
        MetaStore(FileStorage(root)).write(NoteMeta(pinned = setOf("Plano.md"), archived = setOf("Igual.md")))
        val backup = zip(
            "Segredo.md" to utf8("Segredo\nprivado"),
            "Plano.md" to utf8("Plano\nbackup"),
            "Igual.md" to utf8("Igual"),
            ".lixeira/Velha.md" to utf8("Velha"),
            ".thoughtsky.json" to utf8("{ isto não é json"),
        )

        val result = RestoreService(repo, store).restore(ByteArrayInputStream(backup))

        assertEquals(RestoreResult.RESTORED, result)
        assertArrayEquals(utf8("Segredo\nprivado"), bytesOf("Segredo.md"))
        assertArrayEquals(utf8("Plano\nbackup"), bytesOf("Plano 2.md"))
        assertArrayEquals(utf8("Velha"), bytesOf(".lixeira/Velha.md"))
        val expected = NoteMeta(
            pinned = setOf("Plano.md"),
            locked = setOf("Segredo.md", "Plano 2.md", ".lixeira/Velha.md"),
            archived = setOf("Igual.md"),
        )
        assertEquals(expected, MetaStore(FileStorage(root)).read().marks())
        assertEquals(expected, repo.meta.value.marks())
    }

    // BKP-01 + BKP-02: backup → pasta nova → restaurar reproduz a pasta (bytes, inclusive o .thoughtsky.json)
    @Test
    fun backupThenRestoreReproducesTheFolder() = runTest {
        val invalidUtf8 = byteArrayOf(0x41, 0xC3.toByte(), 0x28)
        put("Reunião.md", "# Reunião\n#trabalho")
        File(root, "Bytes.md").writeBytes(invalidUtf8)
        put(".lixeira/Velha.md", "Velha")
        MetaStore(FileStorage(root)).write(NoteMeta(pinned = setOf("Reunião.md"), locked = setOf(".lixeira/Velha.md"), archived = setOf("Bytes.md")))
        val original = files().associateWith { bytesOf(it).toList() }
        val out = ByteArrayOutputStream()
        BackupService(FileStorage(root)).writeBackup(out)

        root = File(tmp.root, "Nova")
        store = NoteFileStore(FileStorage(root))
        store.ensureRoot()
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val result = RestoreService(repo, store).restore(ByteArrayInputStream(out.toByteArray()))

        assertEquals(RestoreResult.RESTORED, result)
        assertEquals(original, files().associateWith { bytesOf(it).toList() })
    }

    // Design (Risks): o restaurar usa o Mutex do repositório; uma gravação espera ele terminar
    @Test
    fun restoreHoldsTheRepositoryLock() = runBlocking {
        val repo = NoteRepository(store, Dispatchers.IO)
        val reading = CountDownLatch(1)
        val release = CountDownLatch(1)
        val backup = ByteArrayInputStream(zip("A.md" to utf8("A")))
        val slow = object : InputStream() {
            override fun read(): Int {
                val one = ByteArray(1)
                return if (read(one, 0, 1) == -1) -1 else one[0].toInt() and 0xFF
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                reading.countDown()
                release.await(5, TimeUnit.SECONDS)
                return backup.read(b, off, len)
            }
        }

        val restoring = async(Dispatchers.IO) { RestoreService(repo, store).restore(slow) }
        assertTrue(reading.await(5, TimeUnit.SECONDS))
        val saving = async(Dispatchers.IO) { repo.save(null, "Nova\ntexto") }
        delay(300)
        assertFalse(saving.isCompleted)

        release.countDown()
        assertEquals(RestoreResult.RESTORED, restoring.await())
        assertEquals("Nova.md", saving.await())
        assertEquals(listOf("A.md", "Nova.md"), repo.notes.value.map { it.fileName }.sorted())
    }

    // ANX-06: anexos na restauração
    private fun restore(bytes: ByteArray) = runBlocking {
        RestoreService(NoteRepository(store, Dispatchers.IO), store).restore(ByteArrayInputStream(bytes))
    }

    @Test
    fun restoreCreatesMissingAttachment() {
        val photo = byteArrayOf(0, 1, 2, -1, -2)
        assertEquals(RestoreResult.RESTORED, restore(zip("A.md" to utf8("A"), "anexos/foto.jpg" to photo)))
        assertArrayEquals(photo, bytesOf("anexos/foto.jpg"))
    }

    @Test
    fun restoreKeepsExistingAttachmentWithDifferentContent() {
        put("anexos/foto.jpg", "meu")
        restore(zip("A.md" to utf8("A"), "anexos/foto.jpg" to utf8("do backup"), "anexos/outra.png" to utf8("o")))
        assertEquals("meu", File(root, "anexos/foto.jpg").readText())
        assertEquals("o", File(root, "anexos/outra.png").readText())
    }

    @Test
    fun restoreIgnoresAttachmentNamesWithFoldersOrDotDot() {
        restore(
            zip(
                "A.md" to utf8("A"),
                "anexos/sub/x.jpg" to utf8("1"),
                "anexos/../fora.jpg" to utf8("2"),
                "anexos/..\\fora2.jpg" to utf8("3"),
                "anexos/a\\b.jpg" to utf8("4"),
                "anexos/bom.jpg" to utf8("5"),
                "anexos/.." to utf8("6"),
                "anexos/a..b.jpg" to utf8("7"),
            ),
        )
        // `a..b.jpg` is a legit name (the backup writes it): only `..` as the whole name is a way out.
        assertEquals(listOf("a..b.jpg", "bom.jpg"), File(root, "anexos").list()!!.sorted())
        assertFalse(File(root, "fora.jpg").exists())
        assertFalse(File(tmp.root, "fora.jpg").exists())
    }

    // MOD-04: os modelos voltam para Modelos/ como as notas: iguais são pulados, diferentes ganham " 2"; caminhos para fora são ignorados
    @Test
    fun restoreBringsTheTemplatesBack() {
        put("Modelos/Reunião.md", "minha")
        put("Modelos/Igual.md", "igual")
        restore(
            zip(
                "A.md" to utf8("A"),
                "Modelos/Reunião.md" to utf8("do backup"),
                "Modelos/Igual.md" to utf8("igual"),
                "Modelos/Compras.md" to utf8("Compras"),
                "Modelos/../fora.md" to utf8("x"),
            ),
        )
        assertEquals(listOf("Compras.md", "Igual.md", "Reunião 2.md", "Reunião.md"), File(root, "Modelos").list()!!.sorted())
        assertEquals("minha", File(root, "Modelos/Reunião.md").readText())
        assertEquals("do backup", File(root, "Modelos/Reunião 2.md").readText())
        assertFalse(File(root, "fora.md").exists())
    }
}
