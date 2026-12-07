package dev.thoughtsky.app.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlinx.coroutines.delay

/** The setting a search result opened (CFG-03 AC 4): [label] is shown and highlighted, then [onShown] runs. */
class SettingTarget(val label: String, val onShown: () -> Unit)

/** The setting to show on the settings screen being composed, if a search result opened it. */
val LocalSettingTarget = compositionLocalOf<SettingTarget?> { null }

/** Set on the row of the setting a search result opened, while it is highlighted (for tests). */
val SettingHighlighted = SemanticsPropertyKey<Boolean>("SettingHighlighted")
private var SemanticsPropertyReceiver.settingHighlighted by SettingHighlighted

/** How long the screen of the setting stays still before scrolling to it (asked for on 2026-12-05). */
private const val PAUSE_BEFORE_SCROLL_MS = 400L

/** How long the highlight stays at full strength before fading. */
private const val HIGHLIGHT_HOLD_MS = 900L

/**
 * The row of the setting named [label]: when a search result opened it ([LocalSettingTarget]), it is
 * scrolled into view after a short pause on the top of the screen, and its background flashes in the accent.
 */
@Composable
fun Modifier.findable(label: String): Modifier {
    val target = LocalSettingTarget.current
    if (target?.label != label) return this
    val requester = remember { BringIntoViewRequester() }
    val strength = remember { Animatable(0f) }
    val accent = ThoughtskyTheme.colors.accent
    val onShown by rememberUpdatedState(target.onShown)
    LaunchedEffect(label) {
        withFrameNanos {} // laid out before asking to be scrolled into view
        delay(PAUSE_BEFORE_SCROLL_MS)
        requester.bringIntoView()
        strength.animateTo(1f, tween(200))
        delay(HIGHLIGHT_HOLD_MS)
        strength.animateTo(0f, tween(600))
        onShown()
    }
    return this
        .bringIntoViewRequester(requester)
        .semantics { settingHighlighted = true }
        .drawBehind { drawRect(accent.copy(alpha = 0.18f * strength.value)) }
}
