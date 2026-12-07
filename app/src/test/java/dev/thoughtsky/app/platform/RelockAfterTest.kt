package dev.thoughtsky.app.platform

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import dev.thoughtsky.app.domain.RelockAfter
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** PRIV-01: the "lock notes after" time in [LockSession], with a fake clock. */
class RelockAfterTest {

    private var now = 1_000_000L
    private var choice = RelockAfter.ONE_MINUTE
    private val session = LockSession(clock = { now }, relockAfter = { choice })

    private val process = object : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }

    private fun goToBackground() = process.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    private fun comeBack() = process.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

    // PRIV-01 AC 2: "Imediatamente" rebloqueia ao sair, como hoje
    @Test
    fun immediatelyLocksEverythingOnLeaving() {
        choice = RelockAfter.IMMEDIATELY
        session.unlock("Segredo.md")
        session.unlock("Diário.md")
        session.left()
        assertFalse(session.isUnlocked("Segredo.md"))
        assertFalse(session.isUnlocked("Diário.md"))
    }

    // PRIV-01 AC 2: "Imediatamente" rebloqueia quando o app vai para segundo plano, como hoje
    @Test
    fun immediatelyLocksEverythingInTheBackground() {
        choice = RelockAfter.IMMEDIATELY
        session.lockAllOnStop(process.lifecycle)
        session.unlock("Segredo.md")
        goToBackground()
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // PRIV-01 AC 3: com 1 minuto, sair e voltar antes de 60 s não pede de novo
    @Test
    fun oneMinuteKeepsNotesUnlockedBeforeSixtySeconds() {
        session.unlock("Segredo.md")
        session.unlock("Diário.md")
        session.left()
        now += 59_999
        assertTrue(session.isUnlocked("Segredo.md"))
        assertTrue(session.isUnlocked("Diário.md"))
    }

    // PRIV-01 AC 3: com 1 minuto, aos 60 s tudo volta a exigir a autenticação
    @Test
    fun oneMinuteLocksEverythingAfterSixtySeconds() {
        session.unlock("Segredo.md")
        session.unlock("Diário.md")
        session.left()
        now += 60_000
        assertFalse(session.isUnlocked("Segredo.md"))
        assertFalse(session.isUnlocked("Diário.md"))
    }

    // PRIV-01 AC 3: o app ir para segundo plano também só conta o tempo
    @Test
    fun backgroundStartsTheTimeInsteadOfLocking() {
        session.lockAllOnStop(process.lifecycle)
        session.unlock("Segredo.md")
        goToBackground()
        comeBack()
        now += 30_000
        assertTrue(session.isUnlocked("Segredo.md"))

        goToBackground()
        now += 60_000
        comeBack()
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // PRIV-01 AC 3: sair da nota e depois o app ir para segundo plano não recomeça o tempo
    @Test
    fun backgroundAfterLeavingKeepsCountingFromLeaving() {
        session.lockAllOnStop(process.lifecycle)
        session.unlock("Segredo.md")
        session.left()
        now += 30_000
        goToBackground()
        comeBack()
        now += 30_000
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // PRIV-01 AC 3: os outros tempos (5 e 15 minutos)
    @Test
    fun fiveAndFifteenMinutesUseTheirTimes() {
        choice = RelockAfter.FIVE_MINUTES
        session.unlock("Segredo.md")
        session.left()
        now += 299_999
        assertTrue(session.isUnlocked("Segredo.md"))
        session.left()
        now += 300_000
        assertFalse(session.isUnlocked("Segredo.md"))

        choice = RelockAfter.FIFTEEN_MINUTES
        session.unlock("Segredo.md")
        session.left()
        now += 899_999
        assertTrue(session.isUnlocked("Segredo.md"))
        session.left()
        now += 900_000
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // PRIV-01 AC 4: o tempo passar com a nota aberta não a fecha; a regra vale ao sair e voltar
    @Test
    fun noteShownAgainIsNotAffectedUntilLeavingAgain() {
        session.unlock("Segredo.md")
        session.left()
        now += 30_000
        assertTrue(session.isUnlocked("Segredo.md")) // reaberta antes do prazo

        now += 10 * 60_000 // fica aberta muito além de 1 minuto
        assertTrue(session.isUnlocked("Segredo.md"))

        session.left() // o tempo conta de novo a partir daqui
        now += 59_999
        assertTrue(session.isUnlocked("Segredo.md"))
        session.left()
        now += 60_000
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // A opção vale na hora: trocar para "Imediatamente" faz o próximo sair rebloquear
    @Test
    fun choiceIsReadWhenLeaving() {
        session.unlock("Segredo.md")
        session.left()
        assertTrue(session.isUnlocked("Segredo.md"))
        choice = RelockAfter.IMMEDIATELY
        session.left()
        assertFalse(session.isUnlocked("Segredo.md"))
    }

    // Edge case (LOCK): a nota renomeada segue desbloqueada sob o novo nome durante o prazo, e bloqueia depois
    @Test
    fun renamedNoteFollowsTheTime() {
        session.unlock("Segredo.md")
        session.left()
        session.renamed("Segredo.md", "Cofre.md")
        now += 30_000
        assertTrue(session.isUnlocked("Cofre.md"))
        assertFalse(session.isUnlocked("Segredo.md"))
        session.left()
        now += 60_000
        assertFalse(session.isUnlocked("Cofre.md"))
    }

    /** Starts a prompt through [guarded]; it stays open until [FakeAuthenticator.finish]. */
    @OptIn(DelicateCoroutinesApi::class)
    private fun startPrompt(guarded: Authenticator) =
        GlobalScope.async(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) { guarded.authenticate("Desbloquear") }

    // Adiamento durante a autenticação continua: segundo plano com o PIN aberto não conta como sair
    @Test
    fun backgroundDuringSuccessfulAuthenticationDoesNotStartTheTime() {
        val fake = FakeAuthenticator().apply { hold = true }
        val guarded = session.guarding(fake)
        session.lockAllOnStop(process.lifecycle)
        session.unlock("Diário.md")

        startPrompt(guarded)
        goToBackground()
        comeBack()
        fake.finish(true)
        now += 5 * 60_000
        assertTrue(session.isUnlocked("Diário.md"))
    }

    /** Unlocked note, background during an open prompt that then fails [afterStop] ms after the background. */
    private fun failPromptAfterBackground(afterStop: Long) {
        val fake = FakeAuthenticator().apply { hold = true }
        val guarded = session.guarding(fake)
        session.lockAllOnStop(process.lifecycle)
        session.unlock("Diário.md")
        startPrompt(guarded)
        goToBackground()
        now += afterStop
        comeBack()
        fake.finish(false)
    }

    // Adiamento durante a autenticação continua: se o PIN falha, o tempo conta a partir do segundo plano
    @Test
    fun backgroundDuringFailedAuthenticationCountsFromTheBackground() {
        failPromptAfterBackground(afterStop = 40_000)
        now += 19_999
        assertTrue(session.isUnlocked("Diário.md"))
    }

    @Test
    fun backgroundDuringFailedAuthenticationLocksWhenTheTimePasses() {
        failPromptAfterBackground(afterStop = 40_000)
        now += 20_000
        assertFalse(session.isUnlocked("Diário.md"))
    }

    // Com "Imediatamente", o PIN que falha depois do segundo plano bloqueia na hora, como hoje
    @Test
    fun backgroundDuringFailedAuthenticationLocksAtOnceWhenImmediately() {
        choice = RelockAfter.IMMEDIATELY
        failPromptAfterBackground(afterStop = 1)
        assertFalse(session.isUnlocked("Diário.md"))
    }
}
