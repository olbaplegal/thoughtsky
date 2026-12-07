package dev.thouthsky.app

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.DecelerateInterpolator
import dev.thouthsky.app.platform.AndroidLanguageChanger
import dev.thouthsky.app.platform.withAppLanguage
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import dev.thouthsky.app.platform.ActivityAttachmentPicker
import dev.thouthsky.app.platform.ActivityDocumentCreator
import dev.thouthsky.app.platform.ActivityDocumentPicker
import dev.thouthsky.app.platform.ActivityFileOpener
import dev.thouthsky.app.platform.BiometricAuthenticator
import dev.thouthsky.app.ui.AppNavHost
import dev.thouthsky.app.ui.LocalSettings
import dev.thouthsky.app.ui.ProvideSettings
import dev.thouthsky.app.ui.theme.ThouthskyTheme

/** Longest the opening screen waits for the notes, so a slow or failing read never leaves the app stuck on it. */
private const val SPLASH_LIMIT_MS = 2_000L

/** How long the opening screen takes to fade out, uncovering the list. */
private const val SPLASH_EXIT_MS = 250L

/** A [FragmentActivity] because BiometricPrompt needs one. */
class MainActivity : FragmentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(withAppLanguage(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as ThouthskyApplication).container
        container.authenticator = BiometricAuthenticator(this)
        container.documentCreator = ActivityDocumentCreator(this)
        container.documentPicker = ActivityDocumentPicker(this)
        container.attachmentPicker = ActivityAttachmentPicker(this)
        container.fileOpener = ActivityFileOpener(this)
        container.languageChanger = AndroidLanguageChanger(this)
        setContent {
            ProvideSettings(container.settingsStore) {
                val settings = LocalSettings.current
                ThouthskyTheme(settings.theme) { AppNavHost(container) }
            }
        }
        keepSplashUntilNotesLoad(container)
        fadeOutSplash()
    }

    /**
     * Holds the first frame (the system keeps the opening screen with the logo) until the notes folder has been
     * read, so the list never shows up empty for a moment. Without the permission nothing is read: no wait.
     */
    private fun keepSplashUntilNotesLoad(container: AppContainer) {
        if (!container.permission.isGranted() || container.repository.loaded.value) return
        val content = findViewById<View>(android.R.id.content)
        val deadline = SystemClock.uptimeMillis() + SPLASH_LIMIT_MS
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val ready = container.repository.loaded.value || SystemClock.uptimeMillis() >= deadline
                if (ready) content.viewTreeObserver.removeOnPreDrawListener(this)
                return ready
            }
        })
    }

    /**
     * The opening screen fades out, uncovering the list. The logo's small zoom happens while it is shown
     * (`splash_logo_zoom`). Android 12+ only: Android 11 has no system opening screen.
     */
    private fun fadeOutSplash() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        splashScreen.setOnExitAnimationListener { splash ->
            splash.animate().alpha(0f).setDuration(SPLASH_EXIT_MS).setInterpolator(DecelerateInterpolator())
                .withEndAction { splash.remove() }.start()
        }
    }
}
