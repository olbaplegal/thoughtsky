package dev.thoughtsky.app.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import java.io.File

/** "All files access", needed to keep the notes in a fixed public folder. */
interface StoragePermission {
    fun isGranted(): Boolean

    /** Opens the system screen where the user grants all files access to this app. */
    fun requestIntent(): Intent
}

/** [root] is the notes folder; the check is for the storage volume that holds it. */
class AndroidStoragePermission(private val context: Context, private val root: File) : StoragePermission {
    override fun isGranted(): Boolean = Environment.isExternalStorageManager(root)

    override fun requestIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
}
