// File: SceneManager.kt
// Purpose: Central scene + action router wired to existing systems.
// Handles:
//  - Meditation (click-cultivate & breakthroughs)
//  - Turn-based Arena via AiSystem
//  - Market (herbs, basic gear shop, wealth)
//  - Tavern (gambling + reputation)
//  - Sect Hall (join sects + missions)

package com.xianxia.rpg

import kotlin.random.Random

object SceneManager {

    enum class Scene {
        MEDITATION,
        ARENA,
        MARKET,
        TAVERN,
        SECT_HALL
    }

    var currentScene: Scene = Scene.MEDITATION
        private set

    // ---------- Scene helpers ----------

    fun setScene(scene: Scene): String {
        // Prevent silently escaping an active duel.
        if (currentScene == Scene.ARENA && scene != Scene.ARENA && AiSystem.isBattleActive()) {
            return "The duel is not yet decided. Finish the clash or attempt to [Flee]."
        }

        currentScene = scene
        return getSceneDescription()
    }

    fun getSceneLabel(): String = when (currentScene) {
        Scene.MEDITATION -> "Cultivation Grounds"
        Scene.ARENA      -> "Arena"
        Scene.MARKET     -> "Market"
        Scene.TAVERN     -> "Drunken Immortal Tavern"
        Scene.SECT_HALL  -> "Sect Hall"
    }

    fun getSceneDescription(): String = when (currentScene) {
        Scene.MEDITATION ->
            "You sit within a quiet courtyard. The world fades; only Qi remains."
        Scene.ARENA ->
            if (AiSystem.isBattleActive()) {
                "The arena stones hum with killing intent. Your foe watches your every breath."
            } else {
                "Stone pillars circle the arena. Opponents await to test your path.\nChoose [Fight] to begin."
            }
        Scene.MARKET ->
            "Lanterns sway above stalls of herbs, talismans, worn blades, and humble robes."
        Scene.TAVERN ->
            "Laughter, wine, and whispered rumors of fate fill the dim hall."
        Scene.SECT_HALL ->
            "Pillars bear sect crests. Elder Shen weighs the worth of every disciple."
    }

    // ---------- Input router ----------

    fun handleAction(input: String): String {
        val action = input.trim().lowercase()

        return when (currentScene) {
            Scene.MEDITATION -> handleMeditation(action)
            Scene.ARENA      -> handleArena(action)
            Scene.MARKET     -> handleMarket(action)
            Scene.TAVERN     -> handleTavern(action)
            Scene.SECT_HALL  -> handleSectHall(action)
        }
    }

    // =========================================================
    // MEDITATION
    // =========================================================

    private fun handleMeditation(action: String): String {
        return when (action) {
            "meditate", "cultivate", "train" -> {
                val gain = GameEngine.gainClickQi()
                "You steady your breath; Qi threads through your meridians. (+$gain Qi)"
            }

            "breakthrough" -> GameEngine.attemptManualBreakthrough()

            // quick navigation helpers
            "arena"  -> setScene(Scene.ARENA)
            "market" -> setScene(Scene.MARKET)
            "tavern" -> setScene(Scene.TAVERN)
            "sect"   -> setScene(Scene.SECT_HALL)

            else -> getSceneDescription()
        }
    }

    // =========================================================
    // ARENA – Turn-based, driven by AiSystem
    // =========================================================

    private fun handleArena(action: String): String {
        val inBattle = AiSystem.isBattleActive()
        val a = action

        return when {
            // Start a new duel
            !inBattle && (a == "fight") -> AiSystem.fightRandomEnemy()

            // While in battle, these map to AiSystem turn-based actions
            inBattle && (a == "fight" || a == "attack") ->
                AiSystem.performPlayerAttack()

            inBattle && a == "defend" ->
                AiSystem.performPlayerDefend()

            inBattle && a == "skill" ->
                AiSystem.performPlayerSkill()

            inBattle && a == "flee" ->
                AiSystem.performPlayerFlee()

            // Try to go back to meditation / return
            (a == "meditate" || a == "return") -> {
                if (inBattle) {
                    "You remain locked in combat.\nResolve the duel with [Attack], [Defend], [Skill], or risk [Flee]."
                } else {
                    setScene(Scene.MEDITATION)
                }
            }

            // Scene-switch shortcuts (only when no active duel)
            !inBattle && a == "market" -> setScene(Scene.MARKET)
            !inBattle && a == "tavern" -> setScene(Scene.TAVERN)
            !inBattle && a == "sect"   -> setScene(Scene.SECT_HALL)

            else -> {
                if (inBattle) {
                    "Your move: [Attack] / [Defend] / [Skill] / [Flee]"
                } else {
                    "Stone pillars circle the arena. Opponents await.\nChoose [Fight] to call forth a foe."
                }
            }
        }
    }

    // =========================================================
    // MARKET – Herbs, basic shop gear, wealth
    // =========================================================

    private fun handleMarket(action: String): String {
        return when (action) {
            // Existing trades
            "buy herb"  -> EconomySystem.trade("Qi Herb", true)
            "buy wine"  -> EconomySystem.trade("Spirit Wine", true)
            "sell core" -> EconomySystem.trade("Beast Core Shard", false)

            // Shop listing (robes + helms)
            "shop"      -> EconomySystem.getShopStockString()

            // Quick-buy basic gear (wired from MainScreen buttons)
            "buy robe1" -> EconomySystem.trade("Wanderer’s Cloth Robe", true)
            "buy robe2" -> EconomySystem.trade("Moonweave Novice Robe", true)
            "buy helm1" -> EconomySystem.trade("Straw Hat of Focus", true)
            "buy helm2" -> EconomySystem.trade("Ironbrow Circlet", true)

            "wealth"    -> EconomySystem.getWealthString()

            // Navigation
            "meditate", "cultivate" -> setScene(Scene.MEDITATION)
            "arena"                 -> setScene(Scene.ARENA)
            "tavern"                -> setScene(Scene.TAVERN)
            "sect"                  -> setScene(Scene.SECT_HALL)

            else -> "Lanterns sway above stalls of herbs and humble armors.\n" +
                    "(Buy Herb / Buy Wine / Sell Core / Shop / Wealth)"
        }
    }

    // =========================================================
    // TAVERN – Gambling & reputation flavor
    // =========================================================

    private fun handleTavern(action: String): String {
        return when (action) {
            "talk gambler" -> {
                val success = Random.nextInt(100) < 55
                ReputationSystem.interactResult("gambler", success)
            }

            "gamble small" -> tavernGamble(10L)
            "gamble big"   -> tavernGamble(30L)
            "wealth"       -> EconomySystem.getWealthString()

            // Navigation
            "meditate", "cultivate" -> setScene(Scene.MEDITATION)
            "arena"                 -> setScene(Scene.ARENA)
            "market"                -> setScene(Scene.MARKET)
            "sect"                  -> setScene(Scene.SECT_HALL)

            else -> "Cups clash and dice roll beneath smoky rafters.\n" +
                    "(Talk Gambler / Gamble Small / Gamble Big / Wealth)"
        }
    }

    private fun tavernGamble(bet: Long): String {
        if (!EconomySystem.canAfford(bet)) {
            return "Your pouch is too light for a $bet-stone wager."
        }

        EconomySystem.spendStones(bet)
        val roll = Random.nextInt(100)

        return if (roll < 45) {
            val win = bet * 3
            EconomySystem.addStones(win)
            ReputationSystem.interactResult("gambler", true) +
                "\nLuck favors you. You gain $win Spirit Stones."
        } else {
            ReputationSystem.interactResult("gambler", false) +
                "\nThe house wins. You lose $bet Spirit Stones."
        }
    }

    // =========================================================
    // SECT HALL – Elder Shen, joining sects, missions
    // =========================================================

    private fun handleSectHall(action: String): String {
        return when (action) {
            "talk elder" -> buildSectPreview(includeJoinPrompts = true)

            "join azure"    -> SectSystem.tryJoinSect("azure_sword")
            "join verdant"  -> SectSystem.tryJoinSect("verdant_cauldron")
            "join twilight" -> SectSystem.tryJoinSect("twilight_mirage")
            "join iron"     -> SectSystem.tryJoinSect("ironheart_guard")

            "mission"          -> SectMissionSystem.assignRandomMission()
            "mission status"   -> SectMissionSystem.getMissionStatus()
            "mission complete" -> SectMissionSystem.completeMission()

            // Navigation
            "meditate", "cultivate" -> setScene(Scene.MEDITATION)
            "arena"                 -> setScene(Scene.ARENA)
            "market"                -> setScene(Scene.MARKET)
            "tavern"                -> setScene(Scene.TAVERN)

            else -> "Pillars bear sect crests.\n" +
                    "Use: Talk Elder / Mission / Mission Status / Mission Complete."
        }
    }

    // Constructs Elder Shen's preview text with JOIN prompts.
    private fun buildSectPreview(includeJoinPrompts: Boolean): String {
        val azure   = SectSystem.previewSect("azure_sword")
        val verdant = SectSystem.previewSect("verdant_cauldron")
        val twilight= SectSystem.previewSect("twilight_mirage")
        val iron    = SectSystem.previewSect("ironheart_guard")

        fun block(preview: String, joinText: String): String {
            return if (includeJoinPrompts) {
                preview.trimEnd() + "\n" + joinText
            } else {
                preview.trimEnd()
            }
        }

        val azureBlock    = block(azure,   "JOIN AZURE")
        val verdantBlock  = block(verdant, "JOIN VERDANT")
        val twilightBlock = block(twilight,"JOIN TWILIGHT")
        val ironBlock     = block(iron,    "JOIN IRON")

        return buildString {
            append("Elder Shen studies your foundation.\n\n")
            append(azureBlock).append("\n\n")
            append(verdantBlock).append("\n\n")
            append(twilightBlock).append("\n\n")
            append(ironBlock)
        }.trim()
    }
}
