// File: GlobalTracker.kt
// Purpose: Centralized lifetime-progress tracker & simple flags.
// - Keeps things modular: no coupling sects/arena/core state directly.
// - Backward compatible: nothing else is required to call it.
// - Use from: MainActivity (load/save), SectSystem, AiSystem, etc.

package com.xianxia.rpg

import android.content.Context

object GlobalTracker {

    private const val PREF_NAME = "xianxia_global_tracker_v1"

    private const val KEY_LIFETIME_QI = "lifetime_qi"
    private const val KEY_LIFETIME_CLICKS = "lifetime_clicks"
    private const val KEY_LIFETIME_ARENA_WINS = "lifetime_arena_wins"
    private const val KEY_LIFETIME_ARENA_LOSSES = "lifetime_arena_losses"
    private const val KEY_HIGHEST_REALM_INDEX = "highest_realm_index"

    private const val KEY_SECT_ID = "sect_id"                // last joined / current sect id
    private const val KEY_SECT_JOIN_TS = "sect_join_time"    // for future logic, optional

    private var initialized = false

    var lifetimeQi: Long = 0L
        private set

    var lifetimeClicks: Long = 0L
        private set

    var lifetimeArenaWins: Long = 0L
        private set

    var lifetimeArenaLosses: Long = 0L
        private set

    var highestRealmIndex: Int = 0
        private set

    var currentSectId: String? = null
        private set

    var sectJoinedAt: Long = 0L
        private set

    // ---------- Lifecycle ----------

    fun load(context: Context) {
        if (initialized) return
        initialized = true

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        lifetimeQi = prefs.getLong(KEY_LIFETIME_QI, lifetimeQi)
        lifetimeClicks = prefs.getLong(KEY_LIFETIME_CLICKS, lifetimeClicks)
        lifetimeArenaWins = prefs.getLong(KEY_LIFETIME_ARENA_WINS, lifetimeArenaWins)
        lifetimeArenaLosses = prefs.getLong(KEY_LIFETIME_ARENA_LOSSES, lifetimeArenaLosses)
        highestRealmIndex = prefs.getInt(KEY_HIGHEST_REALM_INDEX, highestRealmIndex)

        currentSectId = prefs.getString(KEY_SECT_ID, currentSectId)
        sectJoinedAt = prefs.getLong(KEY_SECT_JOIN_TS, sectJoinedAt)
    }

    fun save(context: Context) {
        if (!initialized) return

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_LIFETIME_QI, lifetimeQi)
            .putLong(KEY_LIFETIME_CLICKS, lifetimeClicks)
            .putLong(KEY_LIFETIME_ARENA_WINS, lifetimeArenaWins)
            .putLong(KEY_LIFETIME_ARENA_LOSSES, lifetimeArenaLosses)
            .putInt(KEY_HIGHEST_REALM_INDEX, highestRealmIndex)
            .putString(KEY_SECT_ID, currentSectId)
            .putLong(KEY_SECT_JOIN_TS, sectJoinedAt)
            .apply()
    }

    // ---------- Update helpers (call from other systems) ----------

    fun addQiEarned(amount: Long) {
        if (amount <= 0L) return
        lifetimeQi += amount
    }

    fun addClick(count: Long = 1L) {
        if (count <= 0L) return
        lifetimeClicks += count
    }

    fun recordArenaWin() {
        lifetimeArenaWins += 1L
    }

    fun recordArenaLoss() {
        lifetimeArenaLosses += 1L
    }

    fun updateHighestRealmIndex(index: Int) {
        if (index > highestRealmIndex) {
            highestRealmIndex = index
        }
    }

    /**
     * Persist sect membership in a neutral place so JOIN checks can survive restarts.
     * Call this from SectSystem when a join succeeds.
     */
    fun setCurrentSect(sectId: String?) {
        currentSectId = sectId
        sectJoinedAt = if (sectId == null) 0L else System.currentTimeMillis()
    }

    fun hasJoinedSect(sectId: String): Boolean {
        return currentSectId == sectId
    }

    fun hasAnySect(): Boolean = currentSectId != null

    // ---------- Reset (debug / wipe-all) ----------

    fun resetAll() {
        lifetimeQi = 0L
        lifetimeClicks = 0L
        lifetimeArenaWins = 0L
        lifetimeArenaLosses = 0L
        highestRealmIndex = 0
        currentSectId = null
        sectJoinedAt = 0L
        initialized = false
    }
}
