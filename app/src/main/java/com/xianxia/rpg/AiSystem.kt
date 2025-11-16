// File: AiSystem.kt
// Purpose: Turn-based arena combat with rich narration.
// Shows HP, damage numbers, and supports player skills.
// Compatible with existing SceneManager actions:
//  - "fight"   -> fightRandomEnemy()
//  - "attack"  -> performPlayerAttack()
//  - "defend"  -> performPlayerDefend()
//  - "skill"   -> performPlayerSkill()
//  - "flee"    -> performPlayerFlee()

package com.xianxia.rpg

import kotlin.random.Random

object AiSystem {

    private val enemyNames = arrayOf(
        "Stone Beast",
        "Bandit Cultivator",
        "Demonic Shade",
        "Rogue Elder",
        "Feral Spirit",
        "Bone Wolf"
    )

    private var battleActive: Boolean = false
    private var currentEnemy: CombatSystem.Fighter? = null

    fun isBattleActive(): Boolean = battleActive

    // ---------- Enemy creation ----------

    private fun createEnemyForPlayer(): CombatSystem.Fighter {
        val s = StatSystem.getStats()
        val idx = GameEngine.currentRealmIndex.coerceAtLeast(0)

        // Slightly scales with realm, but not insane.
        val diff = (1.10 + idx * 0.02).coerceAtMost(1.45)

        val name = enemyNames[Random.nextInt(enemyNames.size)]

        val hp = (s.maxHp * diff * (0.9 + Random.nextDouble() * 0.2))
            .toInt()
            .coerceAtLeast((s.maxHp * 0.8).toInt())

        val atk = (s.qiAttack * diff * (0.85 + Random.nextDouble() * 0.3))
            .toInt()
            .coerceAtLeast((s.qiAttack * 0.75).toInt())

        val def = (s.defense * diff * (0.8 + Random.nextDouble() * 0.3))
            .toInt()
            .coerceAtLeast((s.defense * 0.7).toInt())

        val skills: List<String> = when {
            name.contains("Demonic", true) || name.contains("Shade", true) -> listOf(
                "Shadow Claw", "Soul Drain", "Abyssal Howl"
            )
            name.contains("Elder", true) || name.contains("Cultivator", true) -> listOf(
                "Sword Qi Slash", "Heavenly Palm", "Severing Gaze"
            )
            name.contains("Wolf", true) || name.contains("Beast", true) -> listOf(
                "Feral Pounce", "Bone Rend", "Savage Roar"
            )
            else -> listOf("Wild Strike", "Crude Guard", "Rushing Blow")
        }

        // Also initializes CombatSystem.enemyCurrentHp
        return CombatSystem.createEnemyFighter(name, hp, atk, def, skills)
    }

    // ---------- Battle control ----------

    fun resetBattle() {
        battleActive = false
        currentEnemy = null
        CombatSystem.enemyCurrentHp = 0
    }

    fun fightRandomEnemy(): String {
        val stats = StatSystem.getStats()
        val maxHp = stats.maxHp.coerceAtLeast(1)
        val curHp = CombatSystem.playerCurrentHp.coerceIn(0, maxHp)

        if (curHp < maxHp) {
            return "Your meridians are frayed and your breath unsteady.\n" +
                    "You must recover to full before challenging the arena."
        }

        if (!battleActive) {
            val player = CombatSystem.createPlayerFighter()
            val enemy = createEnemyForPlayer()
            currentEnemy = enemy
            battleActive = true

            // Sync HP
            CombatSystem.playerCurrentHp = player.maxHp
            CombatSystem.enemyCurrentHp = enemy.maxHp

            UiBridge.updateHp(
                playerHp = CombatSystem.playerCurrentHp,
                playerMax = player.maxHp,
                enemyName = enemy.name,
                enemyHp = enemy.maxHp,
                enemyMax = enemy.maxHp,
                line = "The arena falls silent as ${enemy.name} steps onto the stone platform."
            )

            return buildString {
                appendLine("A ${enemy.name} locks onto you, killing intent condensing in its eyes.")
                appendLine("Enemy Stats: HP ${enemy.maxHp}, ATK ${enemy.attack}, DEF ${enemy.defense}")
                appendLine()
                append("Your move: [Attack] / [Defend] / [Skill] / [Flee]")
            }
        }

        // If already in battle and player hits "Fight" again, treat as Attack.
        return performPlayerAttack()
    }

    // ---------- Player Actions ----------

    fun performPlayerAttack(): String {
        if (!battleActive) return "No enemy stands before you."
        val enemy = currentEnemy ?: return "The opponent has already fallen."
        val player = CombatSystem.createPlayerFighter()

        val enemyHpBefore = CombatSystem.enemyCurrentHp.coerceIn(0, enemy.maxHp)

        val base = (player.attack - enemy.defense / 3).coerceAtLeast(1)
        val variance = 0.85 + Random.nextDouble() * 0.30
        val dmg = (base * variance).toInt().coerceAtLeast(1)

        val enemyHpAfter = (enemyHpBefore - dmg).coerceAtLeast(0)
        CombatSystem.enemyCurrentHp = enemyHpAfter

        UiBridge.updateHp(
            playerHp = CombatSystem.playerCurrentHp,
            playerMax = player.maxHp,
            enemyName = enemy.name,
            enemyHp = enemyHpAfter,
            enemyMax = enemy.maxHp,
            line = null
        )

        val hitText = "You step in with a sharp strike, carving through Qi for $dmg damage."
        val hpLine =
            "${enemy.name}'s aura trembles (${enemyHpAfter} / ${enemy.maxHp} HP remaining)."

        if (enemyHpAfter <= 0) {
            return "$hitText\n$hpLine\n\n${resolveVictory(enemy)}"
        }

        val enemyText = enemyTurn(player, enemy, defended = false)
        return "$hitText\n$hpLine\n\n$enemyText"
    }

    fun performPlayerDefend(): String {
        if (!battleActive) return "There is no incoming blade to guard against."
        val enemy = currentEnemy ?: return "Your foe is already gone."
        val player = CombatSystem.createPlayerFighter()

        val stance =
            "You root your stance, Qi layering across your skin like tempered armor."

        val enemyText = enemyTurn(player, enemy, defended = true)
        return "$stance\n\n$enemyText"
    }

    fun performPlayerSkill(): String {
        if (!battleActive) return "No opponent stands worthy of your techniques."
        val enemy = currentEnemy ?: return "The target has already fallen."
        val player = CombatSystem.createPlayerFighter()

        val equipped = SkillsSystem.getEquippedSkills().filterNotNull()
        if (equipped.isEmpty()) {
            return "Your mind flickers—no techniques are properly attuned."
        }

        val skill = equipped.random()

        val flavor = when (skill.id) {
            "piercing_qi_palm" ->
                "Qi floods your meridians as you unleash **${skill.name}**, a piercing palm aimed at the enemy's core."
            "stonewall_guard" ->
                "You twist ${skill.name} into an offensive burst, condensed defense erupting outward."
            "flowing_dantian_strike" ->
                "Your steps flow with ${skill.name}, dantian rotating as chains of strikes crash down."
            "silent_step_slash" ->
                "Space folds for a breath as ${skill.name} guides a slash from nowhere."
            else ->
                "You channel ${skill.name}, weaving Qi into a lethal art."
        }

        val enemyHpBefore = CombatSystem.enemyCurrentHp.coerceIn(0, enemy.maxHp)

        val base = (player.attack * 1.35 - enemy.defense / 4).toInt().coerceAtLeast(1)
        val variance = 0.90 + Random.nextDouble() * 0.30
        val dmg = (base * variance).toInt().coerceAtLeast(2)

        val enemyHpAfter = (enemyHpBefore - dmg).coerceAtLeast(0)
        CombatSystem.enemyCurrentHp = enemyHpAfter

        UiBridge.updateHp(
            playerHp = CombatSystem.playerCurrentHp,
            playerMax = player.maxHp,
            enemyName = enemy.name,
            enemyHp = enemyHpAfter,
            enemyMax = enemy.maxHp,
            line = null
        )

        val hitLine = "$flavor\nIt crashes into ${enemy.name} for $dmg damage."
        val hpLine =
            if (enemyHpAfter > 0)
                "${enemy.name} staggers, Qi fraying (${enemyHpAfter} / ${enemy.maxHp} HP)."
            else
                "${enemy.name}'s defenses shatter—the technique cleaves through completely."

        if (enemyHpAfter <= 0) {
            return "$hitLine\n$hpLine\n\n${resolveVictory(enemy)}"
        }

        val enemyText = enemyTurn(player, enemy, defended = false)
        return "$hitLine\n$hpLine\n\n$enemyText"
    }

    fun performPlayerFlee(): String {
        if (!battleActive) return "There is nothing chasing you."
        val enemy = currentEnemy ?: return "You already escaped that trial."

        val chance = 30 + GameEngine.currentRealmIndex * 5
        val roll = Random.nextInt(100)

        return if (roll < chance) {
            val msg = "You twist your Qi, slipping past ${enemy.name}'s killing intent.\nYou escape the arena."
            resetBattle()
            msg
        } else {
            val player = CombatSystem.createPlayerFighter()
            val base = (enemy.attack * 0.7).toInt().coerceAtLeast(1)
            val variance = 0.85 + Random.nextDouble() * 0.25
            val dmg = (base * variance).toInt().coerceAtLeast(1)

            val maxHp = player.maxHp
            val hpBefore = CombatSystem.playerCurrentHp.coerceIn(0, maxHp)
            val hpAfter = (hpBefore - dmg).coerceAtLeast(0)
            CombatSystem.playerCurrentHp = hpAfter

            UiBridge.updateHp(
                playerHp = hpAfter,
                playerMax = maxHp,
                enemyName = enemy.name,
                enemyHp = CombatSystem.enemyCurrentHp,
                enemyMax = enemy.maxHp,
                line = null
            )

            if (hpAfter <= 0) {
                val defeat = resolveDefeat(enemy)
                "You turn to flee, but ${enemy.name}'s strike catches your back for $dmg damage.\n" +
                        "Your HP: 0 / $maxHp\n\n$defeat"
            } else {
                "You attempt to flee, but ${enemy.name} rakes across your back for $dmg damage.\n" +
                        "Your HP: $hpAfter / $maxHp\n\nYou are forced to continue the battle.\n" +
                        "Your move: [Attack] / [Defend] / [Skill] / [Flee]"
            }
        }
    }

    // ---------- Enemy Turn Logic ----------

    private fun enemyTurn(
        player: CombatSystem.Fighter,
        enemy: CombatSystem.Fighter,
        defended: Boolean
    ): String {
        if (!battleActive) return "The duel has already ended."

        val maxHp = player.maxHp
        val hpBefore = CombatSystem.playerCurrentHp.coerceIn(0, maxHp)

        val base = (enemy.attack - player.defense / 4).coerceAtLeast(1)
        val variance = 0.85 + Random.nextDouble() * 0.30
        var dmg = (base * variance).toInt().coerceAtLeast(1)

        if (defended) {
            dmg = (dmg * 0.5).toInt().coerceAtLeast(1)
        }

        val hpAfter = (hpBefore - dmg).coerceAtLeast(0)
        CombatSystem.playerCurrentHp = hpAfter

        UiBridge.updateHp(
            playerHp = hpAfter,
            playerMax = maxHp,
            enemyName = enemy.name,
            enemyHp = CombatSystem.enemyCurrentHp.coerceAtLeast(0),
            enemyMax = enemy.maxHp,
            line = null
        )

        val attackLine = when {
            defended ->
                "${enemy.name}'s strike howls down, but your fortified Qi diverts the force. You take $dmg damage."
            else ->
                "${enemy.name} surges forward, unleashing a vicious blow for $dmg damage."
        }

        val hpLine = "Your HP: $hpAfter / $maxHp"

        if (hpAfter <= 0) {
            val defeat = resolveDefeat(enemy)
            return "$attackLine\n$hpLine\n\n$defeat"
        }

        return "$attackLine\n$hpLine\n\nYour move: [Attack] / [Defend] / [Skill] / [Flee]"
    }

    // ---------- Resolution ----------

    private fun resolveVictory(enemy: CombatSystem.Fighter): String {
        if (!battleActive) {
            // In case it's called twice, just return a flavor line.
            return "The echoes of victory still linger in the arena."
        }

        battleActive = false
        currentEnemy = null
        CombatSystem.enemyCurrentHp = 0
        // Player HP remains whatever they had at end of fight.

        SectSystem.recordArenaWin()
        SectMissionSystem.updateProgress(arenaDelta = 1)

        val baseStones = 8L + GameEngine.currentRealmIndex * 4L
        val rewardStones = SectSystem.applyStoneBonus(baseStones.coerceAtLeast(8L))
        EconomySystem.addStones(rewardStones)

        val qiGainBase = Random.nextInt(8, 16)
        val qiGain = SectSystem.applyQiRewardBonus(qiGainBase)
        PlayerData.qi += qiGain

        UiBridge.updateHp(
            playerHp = CombatSystem.playerCurrentHp,
            playerMax = StatSystem.getStats().maxHp.coerceAtLeast(1),
            enemyName = "",
            enemyHp = 0,
            enemyMax = 0,
            line = null
        )

        return "Victory! ${enemy.name} collapses, its Qi scattering into the night.\n" +
                "Rewards: +$rewardStones Spirit Stones, +$qiGain Qi."
    }

    private fun resolveDefeat(enemy: CombatSystem.Fighter): String {
        battleActive = false
        currentEnemy = null
        CombatSystem.enemyCurrentHp = 0

        UiBridge.updateHp(
            playerHp = CombatSystem.playerCurrentHp.coerceAtLeast(0),
            playerMax = StatSystem.getStats().maxHp.coerceAtLeast(1),
            enemyName = "",
            enemyHp = 0,
            enemyMax = 0,
            line = null
        )

        return "Defeat... ${enemy.name}'s final strike tears through your defenses.\n" +
                "Disciples drag you from the arena as your vision fades. Only humiliation and resolve remain."
    }
}
