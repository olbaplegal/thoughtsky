package dev.thoughtsky.app.ui

import dev.thoughtsky.app.R
import dev.thoughtsky.app.platform.Texts
import dev.thoughtsky.app.platform.Authenticator
import dev.thoughtsky.app.platform.LockSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Asks for biometrics/PIN (the prompt titled in [texts]' language); without any credential on the phone, calls [onNoCredential] instead. */
suspend fun authenticateToUnlock(authenticator: Authenticator, texts: Texts, onNoCredential: () -> Unit): Boolean {
    if (!authenticator.canAuthenticate()) {
        onNoCredential()
        return false
    }
    return authenticator.authenticate(texts.get(R.string.unlock_prompt_title))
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
    texts: Texts,
    onNoCredential: () -> Unit,
    onOpen: (fileName: String) -> Unit,
) {
    // Still unlocked in this session (left less than the chosen time ago): no new prompt.
    if (!locked || lockSession.isUnlocked(fileName)) return onOpen(fileName)
    launch {
        if (authenticateToUnlock(authenticator, texts, onNoCredential)) {
            lockSession.unlock(fileName)
            onOpen(fileName)
        }
    }
}
