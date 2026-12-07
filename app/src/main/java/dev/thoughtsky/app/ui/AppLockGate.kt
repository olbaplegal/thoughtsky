package dev.thoughtsky.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.thoughtsky.app.R
import dev.thoughtsky.app.platform.Authenticator
import dev.thoughtsky.app.platform.LockSession
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlinx.coroutines.launch

const val APP_LOCK_TAG = "app_lock"
const val APP_UNLOCK_BUTTON_TAG = "app_lock:unlock"

/**
 * "Bloquear o app" (APP-LOCK-01): while [lockSession] says the app is locked, [content] stays composed (the screen
 * where the user was is kept) but covered by the lock screen and hidden from accessibility. Each time the app is
 * shown locked it asks for biometrics/PIN at once; the "Desbloquear" button asks again after a cancel. A phone
 * without any credential cannot prove anything, so the app just opens (the owner removed the screen lock).
 */
@Composable
fun AppLockGate(lockSession: LockSession, authenticator: Authenticator, content: @Composable () -> Unit) {
    // Decided before the first frame, so a locked app never shows the notes for a moment.
    remember { lockSession.appNeedsUnlock() }
    val locked by lockSession.appLocked.collectAsState()
    val scope = rememberCoroutineScope()
    val title = stringResource(R.string.app_unlock_prompt_title)
    fun ask() {
        if (lockSession.isAuthenticating) return
        if (!authenticator.canAuthenticate()) return lockSession.unlockApp()
        scope.launch { if (authenticator.authenticate(title)) lockSession.unlockApp() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        // Coming back from the PIN screen of a prompt still open is not a new opening.
        if (!lockSession.isAuthenticating && lockSession.appNeedsUnlock()) ask()
    }
    Box(Modifier.fillMaxSize()) {
        Box(if (locked) Modifier.clearAndSetSemantics {} else Modifier) { content() }
        if (locked) AppLockScreen(onUnlock = ::ask)
    }
}

/** The lock screen: the app's name, a lock and "Desbloquear". Back leaves the app instead of reaching the notes. */
@Composable
private fun AppLockScreen(onUnlock: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    val activity = LocalActivity.current
    BackHandler { activity?.moveTaskToBack(true) }
    Surface(color = colors.background, modifier = Modifier.fillMaxSize().testTag(APP_LOCK_TAG)) {
        Column(
            Modifier.systemBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(ThoughtskyIcons.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(40.dp))
            Text(stringResource(R.string.app_name), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Text(
                stringResource(R.string.app_locked_text),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = colors.secondary,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onUnlock,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(52.dp).testTag(APP_UNLOCK_BUTTON_TAG),
            ) {
                Text(stringResource(R.string.app_unlock), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
