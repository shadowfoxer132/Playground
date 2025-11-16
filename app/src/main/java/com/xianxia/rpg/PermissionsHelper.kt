// File: PermissionsHelper.kt
// Purpose:
//   Centralized runtime permission handling.
//   - Requests POST_NOTIFICATIONS once on Android 13+.
//   - Designed to be lightweight and self-contained.
//   - Can be extended later for other permissions.

package com.xianxia.rpg

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionsHelper {

    private const val PREF_NAME = "xianxia_permissions"
    private const val KEY_NOTIF_ASKED = "notif_permission_asked"

    const val REQ_NOTIFICATIONS = 1001

    // Call from Activity.onCreate() (after super.onCreate)
    fun requestNotificationIfNeeded(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // No runtime POST_NOTIFICATIONS permission below 33
            return
        }

        val context = activity.applicationContext
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        // Already asked once; don't nag.
        if (prefs.getBoolean(KEY_NOTIF_ASKED, false)) {
            return
        }

        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            prefs.edit().putBoolean(KEY_NOTIF_ASKED, true).apply()
            return
        }

        // Request permission once.
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQ_NOTIFICATIONS
        )

        // Mark as asked so we don't spam future launches.
        prefs.edit().putBoolean(KEY_NOTIF_ASKED, true).apply()
    }

    /**
     * Optional central handler for permission results.
     * Currently only cares about notifications; returns true if handled.
     */
    fun handleRequestPermissionsResult(
        activity: Activity,
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ): Boolean {
        if (requestCode != REQ_NOTIFICATIONS) return false

        // If granted, nothing special is required right now since
        // BreakthroughNotifier uses NotificationManager which will work.
        // If denied, we also silently continue.
        return true
    }
}
