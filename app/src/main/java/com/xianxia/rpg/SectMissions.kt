// File: SectMissions.kt
// Purpose: Unified mission database + instance tracker for both sect and unaffiliated missions,
// with persistent save/load between sessions and breakthrough support.

package com.xianxia.rpg

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

object SectMissions {

    private const val PREF_NAME = "sect_missions"
    private const val KEY_ACTIVE = "active_missions"

    // ---------- Data Classes ----------

    data class MissionTemplate(
        val id: String,
        val title: String,
        val description: String,
        val requiredSectId: String?,   // null = universal / neutral
        val neutralAllowed: Boolean,
        val minRealmIndex: Int,
        val targetArenaWins: Int,
        val targetStones: Long,
        val targetQi: Long,
        val targetBreakthroughs: Int = 0,
        val rewardQi: Int,
        val rewardStones: Long
    )

    data class MissionInstance(
        val instanceId: String,
        val template: MissionTemplate,
        var arenaWinsGained: Int = 0,
        var stonesGained: Long = 0L,
        var qiGained: Long = 0L,
        var breakthroughs: Int = 0,
        var isCompleted: Boolean = false
    )

    // ---------- Template Pools ----------

    private val universalMissions = listOf(
        MissionTemplate(
            id = "universal_arena_initiate",
            title = "Arena Initiate",
            description = "Win 3 arena battles to prove your courage.",
            requiredSectId = null,
            neutralAllowed = true,
            minRealmIndex = 0,
            targetArenaWins = 3,
            targetStones = 0L,
            targetQi = 0L,
            rewardQi = 150,
            rewardStones = 40L
        ),
        MissionTemplate(
            id = "universal_spirit_wealth",
            title = "Spirit of Wealth",
            description = "Earn 150 Spirit Stones by any means.",
            requiredSectId = null,
            neutralAllowed = true,
            minRealmIndex = 0,
            targetArenaWins = 0,
            targetStones = 150L,
            targetQi = 0L,
            rewardQi = 220,
            rewardStones = 60L
        ),
        MissionTemplate(
            id = "universal_focus_mind",
            title = "Focus of Mind",
            description = "Accumulate 2000 Qi after accepting this task.",
            requiredSectId = null,
            neutralAllowed = true,
            minRealmIndex = 0,
            targetArenaWins = 0,
            targetStones = 0L,
            targetQi = 2000L,
            rewardQi = 300,
            rewardStones = 20L
        ),
        MissionTemplate(
            id = "universal_breakthrough_path",
            title = "Path of Ascension",
            description = "Achieve 1 major breakthrough after this task begins.",
            requiredSectId = null,
            neutralAllowed = true,
            minRealmIndex = 0,
            targetArenaWins = 0,
            targetStones = 0L,
            targetQi = 0L,
            targetBreakthroughs = 1,
            rewardQi = 500,
            rewardStones = 100L
        ),
        MissionTemplate(
            id = "universal_duelist",
            title = "Duelist’s Path",
            description = "Win 5 arena duels to refine your battle instincts.",
            requiredSectId = null,
            neutralAllowed = true,
            minRealmIndex = 0,
            targetArenaWins = 5,
            targetStones = 0L,
            targetQi = 0L,
            rewardQi = 300,
            rewardStones = 80L
        )
    )

    private val azureMissions = listOf(
        MissionTemplate("azure_blade_test", "Test of Blades", "Win 10 duels to temper your sword.", "azure_sword", false, 1, 10, 0, 0, 0, 400, 120),
        MissionTemplate("azure_contribution", "Azure Contribution", "Contribute 300 Spirit Stones to your sect.", "azure_sword", false, 1, 0, 300, 0, 0, 600, 40),
        MissionTemplate("azure_qi_focus", "Sword Qi Focus", "Gather 4000 Qi after accepting.", "azure_sword", false, 1, 0, 0, 4000, 0, 800, 60),
        MissionTemplate("azure_breakthrough", "Azure Ascension", "Reach 1 new major realm to advance your sword soul.", "azure_sword", false, 1, 0, 0, 0, 1, 800, 120),
        MissionTemplate("azure_discipline", "Discipline Trial", "Win 5 duels without defeat.", "azure_sword", false, 1, 5, 0, 0, 0, 450, 100)
    )

    private val verdantMissions = listOf(
        MissionTemplate("verdant_brew", "Herbal Brew", "Collect 150 Spirit Stones for alchemical supply.", "verdant_cauldron", false, 1, 0, 150, 0, 0, 450, 80),
        MissionTemplate("verdant_essence", "Refine Essence", "Accumulate 3000 Qi for new elixirs.", "verdant_cauldron", false, 1, 0, 0, 3000, 0, 600, 50),
        MissionTemplate("verdant_trial", "Trial of Patience", "Win 4 duels to test your endurance.", "verdant_cauldron", false, 1, 4, 0, 0, 0, 400, 60),
        MissionTemplate("verdant_focus", "Alchemist’s Focus", "Earn 250 Spirit Stones from trade.", "verdant_cauldron", false, 1, 0, 250, 0, 0, 500, 90),
        MissionTemplate("verdant_breakthrough", "Herbal Transcendence", "Advance 1 major realm through cultivation.", "verdant_cauldron", false, 2, 0, 0, 0, 1, 850, 100)
    )

    private val twilightMissions = listOf(
        MissionTemplate("twilight_fate", "Twilight of Fate", "Gamble to win 120 Spirit Stones.", "twilight_mirage", false, 1, 0, 120, 0, 0, 450, 120),
        MissionTemplate("twilight_duel", "Shadow Duel", "Win 7 duels without defeat.", "twilight_mirage", false, 1, 7, 0, 0, 0, 550, 80),
        MissionTemplate("twilight_reflection", "Mirror Meditation", "Accumulate 2500 Qi under moonlight.", "twilight_mirage", false, 1, 0, 0, 2500, 0, 600, 40),
        MissionTemplate("twilight_contribution", "Hall Contribution", "Contribute 300 Spirit Stones.", "twilight_mirage", false, 2, 0, 300, 0, 0, 700, 100),
        MissionTemplate("twilight_breakthrough", "Twilight Ascension", "Achieve 1 breakthrough after this task begins.", "twilight_mirage", false, 2, 0, 0, 0, 1, 900, 120)
    )

    private val ironMissions = listOf(
        MissionTemplate("iron_vanguard", "Iron Vanguard", "Win 6 duels to protect your allies.", "ironheart_guard", false, 1, 6, 0, 0, 0, 500, 90),
        MissionTemplate("iron_defender", "Defender’s Oath", "Survive 5 fights below half HP.", "ironheart_guard", false, 1, 5, 0, 0, 0, 600, 70),
        MissionTemplate("iron_contribution", "Wall Contribution", "Contribute 400 Spirit Stones.", "ironheart_guard", false, 1, 0, 400, 0, 0, 700, 60),
        MissionTemplate("iron_fortitude", "Trial of Fortitude", "Gain 3500 Qi through meditation.", "ironheart_guard", false, 1, 0, 0, 3500, 0, 600, 80),
        MissionTemplate("iron_breakthrough", "Iron Ascension", "Reach 1 new realm in your training.", "ironheart_guard", false, 1, 0, 0, 0, 1, 850, 120)
    )

    // ---------- Active Instance Tracker ----------

    private val activeMissions = mutableMapOf<String, MissionInstance>()

    // ---------- Mission Pool Access ----------

    fun getMissionsForSect(sectId: String?): List<MissionTemplate> {
        val base = universalMissions
        return when (sectId) {
            null, "" -> base
            "azure_sword" -> base + azureMissions
            "verdant_cauldron" -> base + verdantMissions
            "twilight_mirage" -> base + twilightMissions
            "ironheart_guard" -> base + ironMissions
            else -> base
        }
    }

    // ---------- Instance Control ----------

    fun startMission(template: MissionTemplate): MissionInstance {
        val id = "${template.id}_${System.nanoTime()}"
        val instance = MissionInstance(id, template)
        activeMissions[id] = instance
        return instance
    }

    fun getActiveMissions(): List<MissionInstance> = activeMissions.values.toList()

    fun updateProgress(
        arenaDelta: Int = 0,
        stonesDelta: Long = 0,
        qiDelta: Long = 0,
        breakthroughs: Int = 0
    ) {
        for (mission in activeMissions.values) {
            if (mission.isCompleted) continue
            mission.arenaWinsGained += arenaDelta
            mission.stonesGained += stonesDelta
            mission.qiGained += qiDelta
            mission.breakthroughs += breakthroughs
            checkCompletion(mission)
        }
    }

    private fun checkCompletion(mission: MissionInstance) {
        val t = mission.template
        val meetsArena = mission.arenaWinsGained >= t.targetArenaWins
        val meetsStones = mission.stonesGained >= t.targetStones
        val meetsQi = mission.qiGained >= t.targetQi
        val meetsBreak = mission.breakthroughs >= t.targetBreakthroughs
        if (meetsArena && meetsStones && meetsQi && meetsBreak) {
            mission.isCompleted = true
        }
    }

    fun completeMission(instanceId: String): String {
        val instance = activeMissions[instanceId] ?: return "No such mission found."
        if (!instance.isCompleted) return "You have not yet met the mission’s requirements."
        activeMissions.remove(instanceId)
        PlayerData.qi += instance.template.rewardQi
        EconomySystem.addStones(instance.template.rewardStones)
        return "Mission complete: ${instance.template.title}\n" +
            "+${instance.template.rewardQi} Qi, +${instance.template.rewardStones} Spirit Stones earned."
    }

    // ---------- Save / Load ----------

    fun save(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray()
        for (mission in activeMissions.values) {
            val o = JSONObject()
            o.put("id", mission.template.id)
            o.put("instanceId", mission.instanceId)
            o.put("arena", mission.arenaWinsGained)
            o.put("stones", mission.stonesGained)
            o.put("qi", mission.qiGained)
            o.put("breaks", mission.breakthroughs)
            o.put("done", mission.isCompleted)
            arr.put(o)
        }
        prefs.edit().putString(KEY_ACTIVE, arr.toString()).apply()
    }

    fun load(context: Context) {
        activeMissions.clear()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACTIVE, null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val templateId = o.getString("id")
                val template = findTemplateById(templateId) ?: continue
                val instance = MissionInstance(
                    instanceId = o.getString("instanceId"),
                    template = template,
                    arenaWinsGained = o.getInt("arena"),
                    stonesGained = o.getLong("stones"),
                    qiGained = o.getLong("qi"),
                    breakthroughs = o.getInt("breaks"),
                    isCompleted = o.getBoolean("done")
                )
                activeMissions[instance.instanceId] = instance
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun findTemplateById(id: String): MissionTemplate? {
        val all = universalMissions + azureMissions + verdantMissions + twilightMissions + ironMissions
        return all.firstOrNull { it.id == id }
    }

    fun resetAll() {
        activeMissions.clear()
    }
}
