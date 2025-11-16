// File: CombatSystem.kt
// Purpose:
// - Central HP tracking for player and enemy
// - Fighter blueprint used by AiSystem for arena combat
// - Backwards compatible helpers for damage/heal
// - Safe clamps so changes in stats/realms don't desync HP

package com.xianxia.rpg

import kotlin.math.max
import kotlin.math.min

object CombatSystem {

    data class Fighter(
        val name: String,
        val maxHp: Int,
        val attack: Int,
        val defense: Int,
        val skills: List<String> = emptyList()
    )

    // Live HP pools used across systems (AiSystem, GameEngine offline regen, UiBridge, etc.)
    var playerCurrentHp: Int = 0
    var enemyCurrentHp: Int = 0

    /**
     * Build the current player fighter from StatSystem + SkillsSystem.
     * - Keeps existing signature + behavior (no callers break).
     * - Ensures playerCurrentHp is always clamped into [1, maxHp].
     */
    fun createPlayerFighter(): Fighter {
        val stats = StatSystem.getStats()
        val maxHp = max(1, stats.maxHp)

        // If HP not initialized or out of range, start at full.
        if (playerCurrentHp <= 0 || playerCurrentHp > maxHp) {
            playerCurrentHp = maxHp
        } else {
            playerCurrentHp = playerCurrentHp.coerceIn(0, maxHp)
        }

        val equippedSkills = SkillsSystem.getEquippedSkillNames()

        return Fighter(
            name = "You",
            maxHp = maxHp,
            attack = stats.qiAttack,
            defense = stats.defense,
            skills = equippedSkills
        )
    }

    /**
     * Build an enemy fighter and sync enemyCurrentHp.
     * Backwards compatible for any existing AiSystem usage.
     */
    fun createEnemyFighter(
        name: String,
        maxHp: Int,
        attack: Int,
        defense: Int,
        skills: List<String> = emptyList()
    ): Fighter {
        val hp = max(0, maxHp)
        enemyCurrentHp = hp
        return Fighter(
            name = name,
            maxHp = hp,
            attack = max(0, attack),
            defense = max(0, defense),
            skills = skills
        )
    }

    /**
     * Apply raw damage to the player and push the new HP through UiBridge.
     * Kept for compatibility; AiSystem and others may call directly.
     */
    fun dealDamageToPlayer(amount: Int): Int {
        val stats = StatSystem.getStats()
        val maxHp = max(1, stats.maxHp)
        val dmg = max(0, amount)

        val before = playerCurrentHp.coerceIn(0, maxHp)
        val after = max(0, before - dmg)
        playerCurrentHp = after

        UiBridge.updateHp(
            playerHp = playerCurrentHp,
            playerMax = maxHp,
            enemyName = "",
            enemyHp = enemyCurrentHp,
            enemyMax = 0,
            line = null
        )

        return playerCurrentHp
    }

    /**
     * Heal the player (e.g., regen, consumables) and sync via UiBridge.
     */
    fun healPlayer(amount: Int): Int {
        val stats = StatSystem.getStats()
        val maxHp = max(1, stats.maxHp)
        val heal = max(0, amount)

        val before = playerCurrentHp.coerceIn(0, maxHp)
        val after = min(maxHp, before + heal)
        playerCurrentHp = after

        UiBridge.updateHp(
            playerHp = playerCurrentHp,
            playerMax = maxHp,
            enemyName = "",
            enemyHp = enemyCurrentHp,
            enemyMax = 0,
            line = null
        )

        return playerCurrentHp
    }

    /**
     * Clamp player HP against current stats after:
     * - realm breakthroughs,
     * - sect bonuses,
     * - gear changes,
     * - or loading saved data.
     *
     * Use this from loaders / recalculation points if needed.
     */
    fun clampToCurrentStats() {
        val stats = StatSystem.getStats()
        val maxHp = max(1, stats.maxHp)

        playerCurrentHp = when {
            playerCurrentHp <= 0 -> maxHp
            playerCurrentHp > maxHp -> maxHp
            else -> playerCurrentHp.coerceIn(0, maxHp)
        }
    }

    /**
     * Full combat reset (used for debug / hard reset).
     */
    fun resetAll() {
        playerCurrentHp = 0
        enemyCurrentHp = 0
    }
}
