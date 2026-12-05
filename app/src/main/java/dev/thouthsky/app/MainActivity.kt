package dev.thouthsky.app

import android.content.Context
import android.os.Bundle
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
    }
}
