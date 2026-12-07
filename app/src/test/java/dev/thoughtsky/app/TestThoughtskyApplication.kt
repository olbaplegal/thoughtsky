package dev.thoughtsky.app

import android.os.Environment
import androidx.datastore.preferences.preferencesDataStoreFile
import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.platform.AndroidTexts
import dev.thoughtsky.app.platform.FolderAccess
import java.io.File

/**
 * The app under Robolectric: the notes are a plain folder ([notesFolder], Documents/Thoughtsky) and no folder
 * counts as picked until a test sets [folderPicked] (as the user choosing it in the system folder picker).
 */
class TestThoughtskyApplication : ThoughtskyApplication() {
    var folderPicked = false

    val notesFolder get() = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Thoughtsky")

    override fun createContainer() = AppContainer(
        FileStorage(notesFolder),
        object : FolderAccess {
            override fun isGranted() = folderPicked
            override fun pick(onPicked: () -> Unit) = Unit
            override fun folderName() = notesFolder.name
        },
        settingsFile = preferencesDataStoreFile("thoughtsky_settings"),
        texts = AndroidTexts(this),
    )
}
