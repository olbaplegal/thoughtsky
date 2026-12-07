package dev.thoughtsky.app.platform

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockSessionTest {

    private val session = LockSession()

    // LOCK-02 AC 4: depois de autenticar, a nota fica aberta nesta sessão (só ela)
    @Test
    fun unlockOpensOnlyThatNote() {
        assertFalse(session.isUnlocked("Segredo.md"))
        session.unlock("Segredo.md")
        assertTrue(session.isUnlocked("Segredo.md"))
        assertFalse(session.isUnlocked("Outra.md"))
    }

    // Edge case: a nota desbloqueada que muda de nome segue desbloqueada só sob o novo nome
    @Test
    fun renamedKeepsUnlockUnderNewName() {
        session.unlock("Segredo.md")
        session.renamed("Segredo.md", "Cofre.md")
        assertTrue(session.isUnlocked("Cofre.md"))
        assertFalse(session.isUnlocked("Segredo.md"))

        session.renamed("Outra.md", "Nova.md")
        assertFalse(session.isUnlocked("Nova.md"))
    }

    // LOCK-02 AC 6: sair da nota bloqueia tudo de novo
    @Test
    fun lockAllLocksEveryNote() {
        session.unlock("Segredo.md")
        session.unlock("Diário.md")
        session.lockAll()
        assertFalse(session.isUnlocked("Segredo.md"))
        assertFalse(session.isUnlocked("Diário.md"))
    }

    // LOCK-02 AC 6: o app ir para segundo plano (ON_STOP) bloqueia tudo; ON_PAUSE sozinho não
    @Test
    fun stoppingTheLifecycleLocksEverything() {
        val owner = object : LifecycleOwner {
            val registry = LifecycleRegistry.createUnsafe(this)
            override val lifecycle: Lifecycle get() = registry
        }
        session.lockAllOnStop(owner.lifecycle)
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        session.unlock("Segredo.md")

        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        assertTrue(session.isUnlocked("Segredo.md"))

        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        assertFalse(session.isUnlocked("Segredo.md"))
    }
}
