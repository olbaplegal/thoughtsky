package dev.thoughtsky.app.platform

import androidx.core.content.FileProvider

/**
 * Forgets the folders [FileProvider] keeps in a static cache. Each Robolectric test has its own cache
 * folder, so a test that shares a file after another one did needs it cleared first.
 */
fun clearFileProviderCache() {
    val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>
    synchronized(cache) { cache.clear() }
}
