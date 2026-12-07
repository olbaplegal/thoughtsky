package dev.thoughtsky.app.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/** The notes folder, picked once by the user with the system folder picker (AD-011). */
interface FolderAccess {
    /** True when a folder was picked and the app can still read and write it. */
    fun isGranted(): Boolean

    /** Opens the system folder picker; [onPicked] runs after a folder was chosen (not on cancel). */
    fun pick(onPicked: () -> Unit = {})

    /** Name of the picked folder (as "Pasta das notas" shows it), or null when none is picked. */
    fun folderName(): String?
}

/**
 * [FolderAccess] over the Storage Access Framework: the picked folder's tree address is kept on the device
 * (`thoughtsky_folder`) with a persisted read and write grant. [current] is what [dev.thoughtsky.app.data.SafStorage]
 * reads; it is checked again on every [isGranted] (the user may revoke the grant in the system settings).
 * The picker needs an activity: [attach] it in the activity's `onCreate`.
 */
class SafFolderAccess(private val context: Context) : FolderAccess {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private var launch: ((Uri?) -> Unit)? = null
    private var afterPick: (() -> Unit)? = null

    /** The picked folder still granted, or null. */
    @Volatile
    var current: Uri? = stored()?.takeIf(::granted)
        private set

    /** Registers the folder picker of [activity]; a result that arrives after it was recreated is handled too. */
    fun attach(activity: ComponentActivity) {
        val launcher = activity.registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> uri?.let(::picked) }
        launch = { initial -> launcher.launch(initial) }
    }

    override fun isGranted(): Boolean {
        current = stored()?.takeIf(::granted)
        return current != null
    }

    override fun pick(onPicked: () -> Unit) {
        afterPick = onPicked
        launch?.invoke(current ?: INITIAL)
    }

    override fun folderName(): String? {
        val tree = current ?: return null
        val root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        return runCatching {
            context.contentResolver.query(root, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null as Bundle?, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()
    }

    private fun picked(uri: Uri) {
        val resolver = context.contentResolver
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        stored()?.takeIf { it != uri && granted(it) }?.let {
            runCatching { resolver.releasePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        }
        prefs.edit().putString(KEY, uri.toString()).apply()
        current = uri
        afterPick?.invoke()
        afterPick = null
    }

    private fun stored(): Uri? = prefs.getString(KEY, null)?.let(Uri::parse)

    private fun granted(uri: Uri) = context.contentResolver.persistedUriPermissions
        .any { it.uri == uri && it.isReadPermission && it.isWritePermission }

    private companion object {
        const val PREFS = "thoughtsky_folder"
        const val KEY = "tree"

        /** Where the picker opens the first time: Documents/Thoughtsky on the phone's own storage. */
        val INITIAL: Uri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Documents/Thoughtsky")
    }
}
