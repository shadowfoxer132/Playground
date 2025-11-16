// File: NotificationPermissionHelper.kt
// Purpose:
//   Request POST_NOTIFICATIONS once on Android 13+ in a simple, self-contained way.
//   - No dependencies on other game systems.
//   - Only asks the first time; respects the user's choice.

package com.xianxia.rpg

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object NotificationPermissionHelper {

    private const val PREFS_NAME = "xianxia_notification_prefs"
    private const val KEY_ASKED = "asked_post_notifications"
    private const val REQ_CODE = 9001

    /**
     * Call from MainActivity.onCreate().
     * Requests POST_NOTIFICATIONS on Android 13+ exactly once.
     */
    fun requestIfNeeded(activity: Activity) {
        if (Build.VERSION.SDK_INT < 33) return

        val alreadyGranted = ContextCompat.checkSelfPermission(
            activity,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) return

        val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alreadyAsked = prefs.getBoolean(KEY_ASKED, false)
        if (alreadyAsked) {
            // We've already asked once; don't nag.
            return
        }

        // Mark as asked so we don't spam requests.
        prefs.edit().putBoolean(KEY_ASKED, true).apply()

        ActivityCompat.requestPermissions(
            activity,
            arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
            REQ_CODE
        )
    }

    /**
     * Forward from MainActivity.onRequestPermissionsResult.
     * Currently no extra UX; hook here if you want to show a message.
     */
    fun handleRequestResult(
        activity: Activity,
        requestCode: Int,
        grantResults: IntArray
    ) {
        if (Build.VERSION.SDK_INT < 33) return
        if (requestCode != REQ_CODE) return
        // Optional: if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) { ... }
    }
}
