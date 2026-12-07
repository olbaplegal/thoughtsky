package dev.thoughtsky.app.ui

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.thoughtsky.app.platform.Authenticator
import dev.thoughtsky.app.platform.LockSession
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlinx.coroutines.launch

/**
 * Shows [content] only while the note keyed [key] is not locked or is unlocked in [lockSession].
 * Opened without an unlocked session (e.g. a direct route) it shows nothing and calls [onRefused];
 * back from the background (which locked everything) it asks again and calls [onRefused] on failure, unless the app
 * itself is locked ([AppLockGate] asks then, and unlocking the app unlocks the note).
 */
@Composable
fun LockedNoteGate(
    key: String,
    isLocked: (key: String) -> Boolean,
    lockSession: LockSession,
    authenticator: Authenticator,
    onRefused: () -> Unit,
    content: @Composable () -> Unit,
) {
    fun needsAuthentication() = isLocked(key) && !lockSession.isUnlocked(key)
    val refused = remember { needsAuthentication() }
    var hidden by remember { mutableStateOf(refused) }
    val scope = rememberCoroutineScope()
    val unlockTitle = stringResource(R.string.unlock_prompt_title)
    LaunchedEffect(Unit) { if (refused) onRefused() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        // Coming back from the PIN screen of a prompt still open is not a new opening.
        if (refused || lockSession.isAuthenticating) return@LifecycleEventEffect
        // The app's lock screen covers the note and asks instead: unlocking the app opens the note too.
        if (lockSession.appNeedsUnlock() || !needsAuthentication()) return@LifecycleEventEffect
        hidden = true
        scope.launch {
            if (authenticator.canAuthenticate() && authenticator.authenticate(unlockTitle)) {
                lockSession.unlock(key)
                hidden = false
            } else {
                onRefused()
            }
        }
    }
    if (hidden) {
        Box(Modifier.fillMaxSize().background(ThoughtskyTheme.colors.background))
    } else {
        content()
    }
}
