package dev.thouthsky.app.ui

import dev.thouthsky.app.platform.Authenticator
import dev.thouthsky.app.platform.LockSession
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Asks for biometrics/PIN; without any credential on the phone, calls [onNoCredential] instead. */
suspend fun authenticateToUnlock(authenticator: Authenticator, onNoCredential: () -> Unit): Boolean {
    if (!authenticator.canAuthenticate()) {
        onNoCredential()
        return false
    }
    return authenticator.authenticate(UNLOCK_PROMPT_TITLE)
}

/**
 * Opens [fileName] right away when it is not [locked] or is still unlocked in [lockSession]. A locked note opens only after
 * [authenticateToUnlock] succeeds, which unlocks it in [lockSession]; otherwise nothing opens.
 * Shared by every screen that opens notes (lesson L-011: one guard, tested in each screen).
 */
fun CoroutineScope.openWithUnlock(
    fileName: String,
    locked: Boolean,
    authenticator: Authenticator,
    lockSession: LockSession,
    onNoCredential: () -> Unit,
    onOpen: (fileName: String) -> Unit,
) {
    // Still unlocked in this session (left less than the chosen time ago): no new prompt.
    if (!locked || lockSession.isUnlocked(fileName)) return onOpen(fileName)
    launch {
        if (authenticateToUnlock(authenticator, onNoCredential)) {
            lockSession.unlock(fileName)
            onOpen(fileName)
        }
    }
}
