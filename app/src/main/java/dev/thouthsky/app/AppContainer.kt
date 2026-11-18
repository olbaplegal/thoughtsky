package dev.thouthsky.app

import android.app.Application
import android.os.Environment
import dev.thouthsky.app.data.NoteFileStore
import dev.thouthsky.app.data.NoteRepository
import dev.thouthsky.app.platform.AndroidStoragePermission
import dev.thouthsky.app.platform.StoragePermission
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Manual dependency injection: one instance per app, created by [ThouthskyApplication]. */
class AppContainer(
    root: File,
    val permission: StoragePermission,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val store = NoteFileStore(root)
    val repository = NoteRepository(store, ioDispatcher)

    /** Creates the notes folder when missing and re-reads it. Call only with the permission granted. */
    suspend fun openFolder() {
        withContext(ioDispatcher) { store.ensureRoot() }
        repository.refresh()
    }
}

open class ThouthskyApplication : Application() {
    val container: AppContainer by lazy {
        val root = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Thouthsky")
        AppContainer(root, AndroidStoragePermission(this, root))
    }
}
