package dev.thouthsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteMetaTest {

    // META-01 / Fixar AC 2, 4: marcar e desmarcar fixada
    @Test
    fun withPinnedMarksAndUnmarks() {
        val pinned = NoteMeta().withPinned("Nota.md", true)
        assertEquals(NoteMeta(pinned = setOf("Nota.md")), pinned)
        assertTrue(pinned.isPinned("Nota.md"))
        assertFalse(pinned.isLocked("Nota.md"))

        val unpinned = pinned.withPinned("Nota.md", false)
        assertEquals(NoteMeta(), unpinned)
        assertFalse(unpinned.isPinned("Nota.md"))
    }

    // META-01 / Bloquear AC 2, 7: marcar e desmarcar bloqueada
    @Test
    fun withLockedMarksAndUnmarks() {
        val locked = NoteMeta().withLocked("Nota.md", true)
        assertEquals(NoteMeta(locked = setOf("Nota.md")), locked)
        assertTrue(locked.isLocked("Nota.md"))
        assertFalse(locked.isPinned("Nota.md"))

        val unlocked = locked.withLocked("Nota.md", false)
        assertEquals(NoteMeta(), unlocked)
        assertFalse(unlocked.isLocked("Nota.md"))
    }

    // Fixar AC 5: renomear leva as duas marcas para o nome novo e não mexe nas outras notas
    @Test
    fun renamedMovesBothMarksToNewName() {
        val meta = NoteMeta(pinned = setOf("Velho.md", "Outra.md"), locked = setOf("Velho.md"))
        assertEquals(
            NoteMeta(pinned = setOf("Novo.md", "Outra.md"), locked = setOf("Novo.md")),
            meta.renamed("Velho.md", "Novo.md"),
        )
    }

    @Test
    fun renamedWithoutMarksChangesNothing() {
        val meta = NoteMeta(pinned = setOf("Outra.md"))
        assertEquals(meta, meta.renamed("Velho.md", "Novo.md"))
    }

    // Edge case: apagar para sempre remove o registro (pinned e locked)
    @Test
    fun removedDropsBothMarks() {
        val meta = NoteMeta(pinned = setOf("A.md", "B.md"), locked = setOf("A.md"))
        assertEquals(NoteMeta(pinned = setOf("B.md")), meta.removed("A.md"))
    }

    // Edge case lixeira + design: nomes `.lixeira/<nome>` não colidem com nota viva de mesmo nome
    @Test
    fun trashPrefixedNamesAreIndependentFromLiveNames() {
        val meta = NoteMeta(pinned = setOf("Nota.md"), locked = setOf("Nota.md"))
            .renamed("Nota.md", ".lixeira/Nota.md")
            .withPinned("Nota.md", false)
        assertEquals(NoteMeta(pinned = setOf(".lixeira/Nota.md"), locked = setOf(".lixeira/Nota.md")), meta)
        assertTrue(meta.isPinned(".lixeira/Nota.md"))
        assertFalse(meta.isPinned("Nota.md"))

        val restored = meta.renamed(".lixeira/Nota.md", "Nota 2.md")
        assertEquals(NoteMeta(pinned = setOf("Nota 2.md"), locked = setOf("Nota 2.md")), restored)
        assertEquals(NoteMeta(), meta.removed(".lixeira/Nota.md"))
    }
}
