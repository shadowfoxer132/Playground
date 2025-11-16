// File: ReputationSystem.kt
// Purpose: Track reputation and favor toward NPCs and sects; influences dialogue outcomes.
package com.xianxia.rpg

import android.content.Context

object ReputationSystem {

    private const val PREF_NAME = "xianxia_prefs"
    private const val KEY_REPUTATION_PREFIX = "rep_"

    data class ReputationEntry(
        val npcId: String,
        var favor: Int
    )

    private val reputations = mutableMapOf<String, ReputationEntry>()

    private val npcNames = mapOf(
        "gambler" to "Old Liu",
        "merchant" to "Madam Lan",
        "elder" to "Elder Shen"
    )

    fun load(context: Context) {
        reputations.clear()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        for ((id, _) in npcNames) {
            val favor = prefs.getInt(KEY_REPUTATION_PREFIX + id, 0)
            reputations[id] = ReputationEntry(id, favor)
        }
    }

    fun save(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        reputations.values.forEach {
            editor.putInt(KEY_REPUTATION_PREFIX + it.npcId, it.favor)
        }
        editor.apply()
    }

    fun resetAll() {
        reputations.clear()
        for ((id, _) in npcNames) {
            reputations[id] = ReputationEntry(id, 0)
        }
    }

    fun modifyReputation(npcId: String, amount: Int) {
        val entry = reputations.getOrPut(npcId) { ReputationEntry(npcId, 0) }
        entry.favor = (entry.favor + amount).coerceIn(-100, 100)
    }

    fun getReputation(npcId: String): Int {
        return reputations[npcId]?.favor ?: 0
    }

    fun getNpcDisplayName(npcId: String): String {
        return npcNames[npcId] ?: "Unknown NPC"
    }

    fun getReputationSummary(): String {
        if (reputations.isEmpty()) return "You hold no notable reputation yet."
        val builder = StringBuilder("Reputation Summary:\n")
        reputations.values.forEach {
            val npcName = getNpcDisplayName(it.npcId)
            val standing = when {
                it.favor >= 70 -> "Revered"
                it.favor >= 30 -> "Trusted"
                it.favor >= 10 -> "Friendly"
                it.favor > -10 -> "Neutral"
                it.favor > -40 -> "Disliked"
                else -> "Despised"
            }
            builder.append("$npcName: $standing (${it.favor})\n")
        }
        return builder.toString().trimEnd()
    }

    fun interactResult(npcId: String, success: Boolean): String {
        val change = if (success) 3 else -2
        modifyReputation(npcId, change)
        val npcName = getNpcDisplayName(npcId)
        val current = getReputation(npcId)
        val status = when {
            current >= 70 -> "You are greatly respected by $npcName."
            current >= 30 -> "$npcName regards you warmly."
            current >= 0 -> "$npcName acknowledges you politely."
            else -> "$npcName seems wary of your presence."
        }
        return "$status (Favor: $current)"
    }
}
