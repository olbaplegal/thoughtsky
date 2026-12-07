package dev.thoughtsky.app

import android.app.AppOpsManager
import org.robolectric.Shadows.shadowOf

/**
 * Robolectric allows every app op by default; a freshly installed app has no all files access,
 * so the app op starts in its device default (fall back to the permission, not granted).
 */
class TestThoughtskyApplication : ThoughtskyApplication() {
    override fun onCreate() {
        super.onCreate()
        shadowOf(getSystemService(AppOpsManager::class.java)).setMode(
            "android:manage_external_storage", // AppOpsManager.OPSTR_MANAGE_EXTERNAL_STORAGE (hidden)
            applicationInfo.uid,
            packageName,
            AppOpsManager.MODE_DEFAULT,
        )
    }
}
