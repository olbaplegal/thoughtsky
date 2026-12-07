package dev.thouthsky.app

import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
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
}
