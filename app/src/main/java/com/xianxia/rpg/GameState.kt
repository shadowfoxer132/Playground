// File: GameState.kt
// Purpose: Centralized save/load wrapper around GameEngine,
//          plus offline gains for Qi + HP.

package com.xianxia.rpg

import android.content.Context
import kotlin.math.min

object GameState {

    private const val PREF_NAME = "xianxia_prefs"
    private const val KEY_LAST_TIME = "last_time"

    // ---------- Load ----------

    fun load(context: Context) {
        // GameEngine handles Qi, realm, HP, etc.
        GameEngine.loadFromPrefs(context)
    }

    // ---------- Offline Gains ----------

    fun applyOfflineGains(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_TIME, -1L)

        if (last <= 0L) {
            save(context)
            return null
        }

        val now = System.currentTimeMillis()
        val diffSeconds = ((now - last) / 1000L).coerceAtLeast(0L)
        if (diffSeconds <= 0L) {
            save(context)
            return null
        }

        val messages = mutableListOf<String>()

        // Passive Qi gain (unbounded)
        val passiveRate = GameEngine.getPassiveRate()
        if (passiveRate > 0) {
            val qiGain = diffSeconds * passiveRate.toLong()
            if (qiGain > 0L) {
                PlayerData.qi += qiGain
                GameEngine.recalcRealm()
                messages.add("+$qiGain Qi refined during meditation.")
            }
        }

        // HP regen up to max HP
        val stats = StatSystem.getStats()
        val maxHp = stats.maxHp.coerceAtLeast(1)
        val regenPerSec = GameEngine.getHpRegenPerSecond(maxHp)

        val startHp = CombatSystem.playerCurrentHp.coerceIn(0, maxHp)
        val missing = (maxHp - startHp).coerceAtLeast(0)

        if (regenPerSec > 0 && missing > 0) {
            val potential = diffSeconds * regenPerSec.toLong()
            val hpGain = min(potential, missing.toLong()).toInt()
            if (hpGain > 0) {
                CombatSystem.playerCurrentHp = (startHp + hpGain).coerceIn(0, maxHp)
                messages.add("+$hpGain HP restored while resting.")
            }
        }

        save(context)

        return if (messages.isEmpty()) {
            null
        } else {
            "While away:\n" + messages.joinToString("\n")
        }
    }

    // ---------- Save ----------

    fun save(context: Context) {
        GameEngine.saveToPrefs(context)

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_LAST_TIME, System.currentTimeMillis())
            .apply()
    }

    // ---------- Hard Reset (legacy helper) ----------

    fun hardReset(context: Context) {
        PlayerData.qi = 0L
        CombatSystem.playerCurrentHp = StatSystem.getStats().maxHp
        GameEngine.saveToPrefs(context)

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_LAST_TIME, System.currentTimeMillis())
            .apply()
    }

    // ---------- resetAll for MainActivity debug wipe ----------

    fun resetAll() {
        // In-memory reset; MainActivity.saveAll() will persist clean state.
        PlayerData.qi = 0L
        val stats = StatSystem.getStats()
        CombatSystem.playerCurrentHp = stats.maxHp
        // Any deeper realm/engine reset should be handled inside GameEngine
        // when saveToPrefs/loadFromPrefs are next invoked.
    }
}
