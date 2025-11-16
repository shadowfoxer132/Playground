// File: SectMissionSystem.kt
// Purpose: Handles assignment, tracking, and completion of missions using SectMissions instances,
// fully synchronized with GameEngine progress and unique counters for repeatable missions.
package com.xianxia.rpg

import kotlin.random.Random

object SectMissionSystem {

    private var activeMission: SectMissions.MissionInstance? = null
    private var hasCompleted = false

    // -------------------------------
    // MISSION ASSIGNMENT
    // -------------------------------
    fun assignRandomMission(): String {
        if (activeMission != null && !hasCompleted) {
            return "Elder Shen says:\n\"You are still bound by your current task, disciple.\""
        }

        val sectId = getPlayerSect()
        val available = SectMissions.getMissionsForSect(sectId)
        if (available.isEmpty()) {
            return "Elder Shen sighs: \"There are no suitable tasks for you right now.\""
        }

        val chosen = available.random(Random(System.nanoTime()))
        // ✅ Always start a new independent mission instance, even if it's the same template
        activeMission = SectMissions.startMission(chosen)
        hasCompleted = false

        return buildString {
            append("Elder Shen nods solemnly.\n\n")
            append("Mission Assigned: ${chosen.title}\n")
            append("${chosen.description}\n\n")
            append("Requirements:\n")
            if (chosen.targetArenaWins > 0)
                append("- Arena Wins: ${chosen.targetArenaWins}\n")
            if (chosen.targetStones > 0)
                append("- Spirit Stones: ${chosen.targetStones}\n")
            if (chosen.targetQi > 0)
                append("- Qi Gain: ${chosen.targetQi}\n")
            append("\nRewards:\n+${chosen.rewardQi} Qi\n+${chosen.rewardStones} Spirit Stones")
        }
    }

    // -------------------------------
    // MISSION STATUS
    // -------------------------------
    fun getMissionStatus(): String {
        val mission = activeMission ?: return "No mission has been assigned yet."
        val t = mission.template

        return buildString {
            append("Current Mission: ${t.title}\n${t.description}\n\n")

            if (t.targetArenaWins > 0)
                append("Arena Wins: ${mission.arenaWinsGained} / ${t.targetArenaWins}\n")
            if (t.targetStones > 0)
                append("Stones Gained: ${mission.stonesGained} / ${t.targetStones}\n")
            if (t.targetQi > 0)
                append("Qi Gained: ${mission.qiGained} / ${t.targetQi}\n")

            val status = when {
                hasCompleted -> "Mission Completed"
                mission.isCompleted -> "Ready to Complete"
                else -> "In Progress"
            }
            append("\nStatus: $status")
        }.trimEnd()
    }

    // -------------------------------
    // PROGRESS UPDATES
    // -------------------------------
    fun updateProgress(arenaDelta: Int = 0, stonesDelta: Long = 0L, qiDelta: Long = 0L, breakthroughs: Int = 0) {
        val mission = activeMission ?: return
        if (hasCompleted) return

        // ✅ All updates routed through SectMissions to maintain counters
        SectMissions.updateProgress(arenaDelta, stonesDelta, qiDelta, breakthroughs)

        // ✅ If player completed the objective, flag ready
        if (mission.isCompleted && !hasCompleted) {
            hasCompleted = true
        }
    }

    // -------------------------------
    // COMPLETION
    // -------------------------------
    fun completeMission(): String {
        val mission = activeMission ?: return "You have no active mission."

        if (hasCompleted) {
            val result = SectMissions.completeMission(mission.instanceId)
            activeMission = null
            hasCompleted = false
            return "Elder Shen smiles faintly.\n\n$result"
        }

        return "Elder Shen frowns: \"You have not yet completed your mission.\""
    }

    // -------------------------------
    // RESET
    // -------------------------------
    fun resetAll() {
        activeMission = null
        hasCompleted = false
        SectMissions.resetAll()
    }

    // -------------------------------
    // SECT LOOKUP
    // -------------------------------
    private fun getPlayerSect(): String? {
        val name = SectSystem.getCurrentSectName()
        return when (name) {
            "Azure Peak Sword Sect" -> "azure_sword"
            "Verdant Cauldron Pavilion" -> "verdant_cauldron"
            "Twilight Mirage Hall" -> "twilight_mirage"
            "Ironheart Guardian Sect" -> "ironheart_guard"
            else -> null
        }
    }
}
