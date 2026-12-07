package dev.thoughtsky.app.platform

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import dev.thoughtsky.app.domain.RelockAfter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** APP-LOCK-01: the app lock of [LockSession] ("Bloquear o app"), with its clock and choices driven by the test. */
class AppLockSessionTest {

    private var now = 1_000_000L
    private var relock = RelockAfter.IMMEDIATELY
    private var lockApp = true
    private val session = LockSession(clock = { now }, relockAfter = { relock }, lockAppOn = { lockApp })

    private val process = object : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }.also { session.lockAllOnStop(it.lifecycle) }

    private fun background(away: Long = 0) {
        process.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        now += away
        process.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    // Com a opção desligada o app nunca pede; ligada, pede até ser desbloqueado
    @Test
    fun locksOnlyWhenTheOptionIsOnUntilUnlocked() {
        lockApp = false
        assertFalse(session.appNeedsUnlock())
        lockApp = true
        assertTrue(session.appNeedsUnlock())
        assertTrue(session.appLocked.value)
        session.unlockApp()
        assertFalse(session.appLocked.value)
        assertFalse(session.appNeedsUnlock())
    }

    // Desbloquear o app abre todas as notas bloqueadas, até elas se bloquearem de novo
    @Test
    fun unlockingTheAppUnlocksEveryNote() {
        session.unlockApp()
        assertTrue(session.isUnlocked("Segredo.md"))
        assertTrue(session.isUnlocked("Diário.md"))
        session.lockAll()
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // "Imediatamente": ir para segundo plano bloqueia o app (e as notas) na hora
    @Test
    fun immediatelyLocksTheAppInTheBackground() {
        session.unlockApp()
        background()
        assertTrue(session.appNeedsUnlock())
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // Com um tempo, o app só bloqueia se ficar fora esse tempo; voltar antes zera a contagem
    @Test
    fun aTimeLocksTheAppOnlyAfterItPasses() {
        relock = RelockAfter.ONE_MINUTE
        session.unlockApp()
        background(away = 59_000)
        assertFalse(session.appNeedsUnlock())
        assertTrue(session.isUnlocked("Segredo.md"))

        background(away = 59_000)
        assertFalse(session.appNeedsUnlock())

        background(away = 60_000)
        assertTrue(session.appNeedsUnlock())
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // A tela do PIN de um pedido aberto não bloqueia o app; se o pedido falha, o bloqueio vale
    @Test
    fun aPromptOpenInTheBackgroundDoesNotLockUnlessItFails() = runBlocking {
        val fake = FakeAuthenticator().apply { hold = true }
        val guarded = session.guarding(fake)
        session.unlockApp()

        val ok = async(Dispatchers.Unconfined) { guarded.authenticate("x") }
        background()
        fake.finish(true)
        ok.await()
        assertFalse(session.appNeedsUnlock())

        val failed = async(Dispatchers.Unconfined) { guarded.authenticate("x") }
        background()
        fake.finish(false)
        failed.await()
        assertTrue(session.appNeedsUnlock())
    }
}
