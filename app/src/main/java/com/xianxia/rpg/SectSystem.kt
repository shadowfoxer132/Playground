// File: SectSystem.kt
// Purpose: Single-sect allegiance, join requirements, persistent arena win tracking,
//          and global stat/economy bonuses used by other systems.

package com.xianxia.rpg

import android.content.Context

object SectSystem {

    private const val PREF_NAME = "xianxia_prefs"
    private const val KEY_SECT_ID = "sect_id"
    private const val KEY_ARENA_WINS = "arena_wins"

    data class Sect(
        val id: String,
        val name: String,
        val story: String,
        val reqRealmIndex: Int,
        val reqArenaWins: Int,
        val reqStones: Long,
        val qiRegenFlat: Int,
        val qiRewardPercent: Int,
        val stoneBonusPercent: Int,
        val attackBonus: Int,
        val hpBonus: Int,
        val luckBonus: Int
    )

    /**
     * Live sect buffs used by:
     *  - GameEngine for passive Qi/sec (qiRegenFlat)
     *  - Reward helpers below for Qi & Spirit Stones
     *  - StatSystem (if you wire these into final stats)
     */
    object StatBuffs {
        var qiRegenFlat: Int = 0
        var qiRewardPercent: Int = 0
        var stoneBonusPercent: Int = 0
        var attackBonus: Int = 0
        var hpBonus: Int = 0
        var luckBonus: Int = 0

        fun clear() {
            qiRegenFlat = 0
            qiRewardPercent = 0
            stoneBonusPercent = 0
            attackBonus = 0
            hpBonus = 0
            luckBonus = 0
        }
    }

    // ---------- Sect Definitions (unchanged IDs for compatibility) ----------

    private val sects: Map<String, Sect> = listOf(
        Sect(
            id = "azure_sword",
            name = "Azure Peak Sword Sect",
            story = "A lineage of precise sword cultivators who temper each strike beneath cold skies.",
            reqRealmIndex = 14,
            reqArenaWins = 8,
            reqStones = 180L,
            qiRegenFlat = 0,
            qiRewardPercent = 0,
            stoneBonusPercent = 0,
            attackBonus = 18,
            hpBonus = 40,
            luckBonus = 0
        ),
        Sect(
            id = "verdant_cauldron",
            name = "Verdant Cauldron Pavilion",
            story = "Alchemists of deep focus whose halls never sleep, refining Qi and essence without end.",
            reqRealmIndex = 18,
            reqArenaWins = 5,
            reqStones = 260L,
            qiRegenFlat = 4,
            qiRewardPercent = 25,
            stoneBonusPercent = 0,
            attackBonus = 0,
            hpBonus = 30,
            luckBonus = 0
        ),
        Sect(
            id = "twilight_mirage",
            name = "Twilight Mirage Hall",
            story = "A hidden hall of negotiators and wanderers who walk between fate and opportunity.",
            reqRealmIndex = 12,
            reqArenaWins = 3,
            reqStones = 140L,
            qiRegenFlat = 0,
            qiRewardPercent = 0,
            stoneBonusPercent = 30,
            attackBonus = 0,
            hpBonus = 20,
            luckBonus = 10
        ),
        Sect(
            id = "ironheart_guard",
            name = "Ironheart Guardian Sect",
            story = "Defenders who bind oaths to stone walls and shield the innocent with unyielding bodies.",
            reqRealmIndex = 13,
            reqArenaWins = 6,
            reqStones = 160L,
            qiRegenFlat = 1,
            qiRewardPercent = 0,
            stoneBonusPercent = 0,
            attackBonus = 6,
            hpBonus = 90,
            luckBonus = 0
        )
    ).associateBy { it.id }

    // ---------- Runtime State ----------

    private var currentSect: Sect? = null
    private var arenaWins: Int = 0

    // =========================================================
    // Persistence
    // =========================================================

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_SECT_ID, null)
        arenaWins = prefs.getInt(KEY_ARENA_WINS, 0).coerceAtLeast(0)

        currentSect = id?.let { sects[it] }
        applyBuffs()
    }

    fun save(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SECT_ID, currentSect?.id)
            .putInt(KEY_ARENA_WINS, arenaWins.coerceAtLeast(0))
            .apply()
    }

    fun resetAll() {
        currentSect = null
        arenaWins = 0
        StatBuffs.clear()
    }

    // =========================================================
    // Public Getters
    // =========================================================

    fun getCurrentSectName(): String = currentSect?.name ?: "Unaffiliated"

    fun getSectBonusSummary(): String {
        val sect = currentSect ?: return "No sect allegiance. Seek Elder Shen to choose your path."
        return buildString {
            append("Sect: ${sect.name}\n")
            append("${sect.story}\n\n")
            append("Active Bonuses:\n")
            if (sect.qiRegenFlat != 0) append("+${sect.qiRegenFlat} Qi per second\n")
            if (sect.qiRewardPercent != 0) append("+${sect.qiRewardPercent}% Qi rewards\n")
            if (sect.stoneBonusPercent != 0) append("+${sect.stoneBonusPercent}% Spirit Stone gains\n")
            if (sect.attackBonus != 0) append("+${sect.attackBonus} Attack\n")
            if (sect.hpBonus != 0) append("+${sect.hpBonus} HP\n")
            if (sect.luckBonus != 0) append("+${sect.luckBonus} Luck\n")
        }.trimEnd()
    }

    // Used by GameEngine to add to passive Qi/sec
    fun getPassiveBonus(): Int = StatBuffs.qiRegenFlat

    // =========================================================
    // Previews & Join Logic
    // =========================================================

    fun previewSect(sectId: String): String {
        val sect = sects[sectId] ?: return "That sect name carries no weight here."
        val (ok, reason) = canJoinInternal(sect)

        val reqRealm = "Realm index ${sect.reqRealmIndex}"

        return buildString {
            append("${sect.name}\n")
            append("${sect.story}\n\n")
            append("Requirements:\n")
            append("- Realm at least: $reqRealm\n")
            append("- Arena Wins: ${sect.reqArenaWins}\n")
            append("- Spirit Stones: ${sect.reqStones}\n\n")
            append("Offers:\n")
            if (sect.qiRegenFlat != 0) append("+${sect.qiRegenFlat} Qi per second\n")
            if (sect.qiRewardPercent != 0) append("+${sect.qiRewardPercent}% Qi rewards\n")
            if (sect.stoneBonusPercent != 0) append("+${sect.stoneBonusPercent}% Spirit Stone gains\n")
            if (sect.attackBonus != 0) append("+${sect.attackBonus} Attack\n")
            if (sect.hpBonus != 0) append("+${sect.hpBonus} HP\n")
            if (sect.luckBonus != 0) append("+${sect.luckBonus} Luck\n")
            append("\n")
            append(if (ok) "You meet the conditions. Choose wisely." else reason)
        }.trimEnd()
    }

    fun tryJoinSect(sectId: String): String {
        if (currentSect != null) {
            return "Your oath already binds you to ${currentSect!!.name}."
        }

        val sect = sects[sectId] ?: return "That sect has no recognized hall here."
        val (ok, reason) = canJoinInternal(sect)
        if (!ok) return reason

        // Contribution cost
        if (sect.reqStones > 0) {
            if (!EconomySystem.canAfford(sect.reqStones) ||
                !EconomySystem.spendStones(sect.reqStones)
            ) {
                return "Your contribution falls short of ${sect.reqStones} Spirit Stones."
            }
        }

        currentSect = sect
        applyBuffs()
        return "You bow before Elder Shen.\nYour name is inscribed under ${sect.name}."
    }

    // =========================================================
    // Integration Helpers (used by AiSystem / rewards)
    // =========================================================

    fun recordArenaWin() {
        arenaWins++
    }

    fun getArenaWins(): Int = arenaWins

    fun applyQiRewardBonus(base: Int): Int {
        if (base <= 0) return base
        val extra = base * StatBuffs.qiRewardPercent / 100
        return base + extra
    }

    fun applyStoneBonus(base: Long): Long {
        if (base <= 0L) return base
        val extra = base * StatBuffs.stoneBonusPercent / 100
        return base + extra
    }

    // =========================================================
    // Internal
    // =========================================================

    private fun canJoinInternal(sect: Sect): Pair<Boolean, String> {
        val realmIndex = GameEngine.currentRealmIndex
        val stones = EconomySystem.spiritStones  // public val with private set; safe to read

        if (realmIndex < sect.reqRealmIndex) {
            return false to "Your cultivation is not yet sufficient for ${sect.name}."
        }
        if (arenaWins < sect.reqArenaWins) {
            return false to "You have only $arenaWins Arena victories. ${sect.name} requires ${sect.reqArenaWins}."
        }
        if (stones < sect.reqStones) {
            return false to "Your available Spirit Stones ($stones) do not meet the offering of ${sect.reqStones}."
        }
        return true to "All conditions are met."
    }

    private fun applyBuffs() {
        StatBuffs.clear()
        val sect = currentSect ?: return
        StatBuffs.qiRegenFlat = sect.qiRegenFlat
        StatBuffs.qiRewardPercent = sect.qiRewardPercent
        StatBuffs.stoneBonusPercent = sect.stoneBonusPercent
        StatBuffs.attackBonus = sect.attackBonus
        StatBuffs.hpBonus = sect.hpBonus
        StatBuffs.luckBonus = sect.luckBonus
    }
}
