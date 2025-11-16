// File: UiBridge.kt
// Purpose: Safely sync live combat HP into MainScreen header
//          and provide helpers for turn-based battle updates
//          without interfering with narration flow.

package com.xianxia.rpg

object UiBridge {

    var mainScreen: MainScreen? = null

    fun bind(screen: MainScreen?) {
        mainScreen = screen
    }

    /**
     * Core HP sync entrypoint.
     *
     * Called by:
     *  - CombatSystem.dealDamageToPlayer / healPlayer
     *  - AiSystem (duel / turn resolution)
     *
     * Behavior:
     *  - Clamps & applies player/enemy HP into CombatSystem
     *  - Refreshes MainScreen header (Qi, Realm, HP, etc.)
     *  - If a non-null log line is provided, appends it immediately (no typewriter)
     *
     * This remains fully backward compatible with existing usages.
     */
    fun updateHp(
        playerHp: Int,
        playerMax: Int,
        enemyName: String,
        enemyHp: Int,
        enemyMax: Int,
        line: String?
    ) {
        val screen = mainScreen ?: return

        // Keep combat systems in sync
        CombatSystem.playerCurrentHp = playerHp.coerceAtLeast(0)
        CombatSystem.enemyCurrentHp = enemyHp.coerceAtLeast(0)

        // Header refresh – Qi from PlayerData (Long), passives from GameEngine.
        screen.updateStats(
            qi = PlayerData.qi,
            realmLabel = GameEngine.getCurrentRealmName(),
            nextLabel = GameEngine.getNextRequirementLabel(),
            passive = GameEngine.getPassiveRate()
        )

        // Optional immediate combat line (used if caller wants inline logs)
        if (!line.isNullOrBlank()) {
            screen.showMessage(line, useTypewriter = false)
        }
    }

    /**
     * Helper for turn-based combat:
     *
     * Use this from a per-turn resolution method in AiSystem:
     *  - Updates HP bars for both sides
     *  - Shows a single concise log line for that turn step
     *
     * Does NOT change signatures used elsewhere; purely additive.
     */
    fun updateBattleTurn(
        playerHp: Int,
        playerMax: Int,
        enemyName: String,
        enemyHp: Int,
        enemyMax: Int,
        logLine: String
    ) {
        val screen = mainScreen ?: return

        // Sync HP into CombatSystem
        CombatSystem.playerCurrentHp = playerHp.coerceIn(0, playerMax.coerceAtLeast(1))
        CombatSystem.enemyCurrentHp = enemyHp.coerceIn(0, enemyMax.coerceAtLeast(0))

        // Refresh header stats
        screen.updateStats(
            qi = PlayerData.qi,
            realmLabel = GameEngine.getCurrentRealmName(),
            nextLabel = GameEngine.getNextRequirementLabel(),
            passive = GameEngine.getPassiveRate()
        )

        // Append this turn's result line (no typewriter for snappy combat feel)
        if (logLine.isNotBlank()) {
            screen.showMessage(logLine, useTypewriter = false)
        }
    }
}
