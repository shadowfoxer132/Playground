// File: StartResetPrompt.kt
// Purpose: Debug-only dialog to fully reset all player data safely,
//          simulating a "day 1 install" as closely as possible.

package com.xianxia.rpg

import android.app.AlertDialog
import android.content.Context

object StartResetPrompt {

    fun show(context: Context, onReset: () -> Unit) {
        AlertDialog.Builder(context).apply {
            setTitle("Reset Progress?")
            setMessage(
                "This will erase ALL progress:\n" +
                    "- Qi, realms, and breakthroughs\n" +
                    "- HP and combat state\n" +
                    "- Inventory and equipment\n" +
                    "- Spirit Stones and economy\n" +
                    "- Sect allegiance and missions\n" +
                    "- Lifetime trackers and cached data\n\n" +
                    "Use only for debugging. Continue?"
            )
            setPositiveButton("RESET") { _, _ ->
                performFullReset(context)
                onReset()
            }
            setNegativeButton("Cancel", null)
            show()
        }
    }

    /**
     * Perform a full in-memory + on-disk wipe.
     * The caller (MainActivity) is responsible for reloading a fresh state
     * and restarting any loops after this completes.
     */
    private fun performFullReset(context: Context) {

        // ---------- In-memory resets (best-effort) ----------

        try { GameEngine.resetAll() } catch (_: Throwable) { }

        try {
            PlayerData.qi = 0L
        } catch (_: Throwable) { }

        try {
            CombatSystem.playerCurrentHp = 0
            CombatSystem.enemyCurrentHp = 0
        } catch (_: Throwable) { }

        try { InventorySystem.resetAll() } catch (_: Throwable) { }
        try { EconomySystem.resetAll() } catch (_: Throwable) { }
        try { SectSystem.resetAll() } catch (_: Throwable) { }
        try { SectMissions.resetAll() } catch (_: Throwable) { }
        try { GlobalTracker.resetAll() } catch (_: Throwable) { }
        try { GameState.resetAll() } catch (_: Throwable) { }

        // ---------- Persistent storage clears ----------

        fun clearPrefs(name: String) {
            try {
                context.getSharedPreferences(name, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
            } catch (_: Throwable) { }
        }

        // Core + realms + sect prefs
        clearPrefs("xianxia_prefs")             // GameState, SectSystem, legacy keys
        clearPrefs("xianxia_progress")          // GameEngine core progress

        // Inventory / economy
        clearPrefs("xianxia_inventory")         // InventorySystem
        clearPrefs("xianxia_economy")           // EconomySystem

        // Missions / globals
        clearPrefs("sect_missions")             // SectMissions
        clearPrefs("xianxia_global_tracker_v1") // GlobalTracker

        // If you add new systems with their own PREF_NAMEs,
        // list them here so the debug reset stays authoritative.
    }
}
