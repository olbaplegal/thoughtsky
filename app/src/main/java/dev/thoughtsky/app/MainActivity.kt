package dev.thoughtsky.app

import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import dev.thoughtsky.app.platform.AndroidLanguageChanger
import dev.thoughtsky.app.platform.withAppLanguage
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import dev.thoughtsky.app.platform.ActivityAttachmentPicker
import dev.thoughtsky.app.platform.ActivityDocumentCreator
import dev.thoughtsky.app.platform.ActivityDocumentPicker
import dev.thoughtsky.app.platform.ActivityFileOpener
import dev.thoughtsky.app.platform.BiometricAuthenticator
import dev.thoughtsky.app.ui.AppNavHost
import dev.thoughtsky.app.ui.LocalSettings
import dev.thoughtsky.app.ui.ProvideSettings
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

/** Longest the opening screen waits for the notes, so a slow or failing read never leaves the app stuck on it. */
private const val SPLASH_LIMIT_MS = 2_000L

/** A [FragmentActivity] because BiometricPrompt needs one. */
class MainActivity : FragmentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(withAppLanguage(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as ThoughtskyApplication
        app.folderAccess.attach(this)
        val container = app.container
        container.authenticator = BiometricAuthenticator(this)
        container.documentCreator = ActivityDocumentCreator(this)
        container.documentPicker = ActivityDocumentPicker(this)
        container.attachmentPicker = ActivityAttachmentPicker(this)
        container.fileOpener = ActivityFileOpener(this)
        container.languageChanger = AndroidLanguageChanger(this)
        setContent {
            ProvideSettings(container.settingsStore) {
                val settings = LocalSettings.current
                ThoughtskyTheme(settings.theme) { AppNavHost(container) }
            }
        }
        keepSplashUntilNotesLoad(container)
    }

    /**
     * Holds the first frame (the system keeps the opening screen with the logo) until the notes folder has been
     * read, so the list never shows up empty for a moment. Without a folder picked nothing is read: no wait.
     */
    private fun keepSplashUntilNotesLoad(container: AppContainer) {
        if (!container.folder.isGranted() || container.repository.loaded.value) return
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
