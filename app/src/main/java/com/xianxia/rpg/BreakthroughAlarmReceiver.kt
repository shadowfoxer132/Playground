// File: BreakthroughAlarmReceiver.kt
// Purpose:
//   Receives the scheduled alarm while the app is closed.
//   - Reloads state via GameEngine.loadFromPrefs(context), which applies offline gains.
//   - If a major breakthrough is now available, shows a notification via BreakthroughNotifier.

package com.xianxia.rpg

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BreakthroughAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != BreakthroughNotifier.ACTION_BREAKTHROUGH_ALARM) return

        // Rebuild state & apply offline gains based on saved timestamps.
        GameEngine.loadFromPrefs(context)

        // If we hit the breakthrough condition, post the notification.
        BreakthroughNotifier.notifyIfEligible(context)
    }
}
