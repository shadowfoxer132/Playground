// File: NpcSystem.kt
// Purpose: Defines NPC stat generation and scaling compatible with new StatSystem
package com.xianxia.rpg

import kotlin.random.Random

object NpcSystem {

    data class NpcStats(
        val name: String,
        val realm: Int,
        val hp: Int,
        val atk: Int,
        val def: Int,
        val luck: Int,
        val charm: Int,
        val body: Int,
        val mind: Int,
        val soul: Int
    )

    private val npcNames = listOf(
        "Wandering Disciple",
        "Sect Outer Member",
        "Rogue Cultivator",
        "Spirit Hunter",
        "Qi Condensation Master",
        "Elder of the Pavilion",
        "Silent Hermit",
        "Celestial Envoy"
    )

    // Generates an NPC with scaling based on realm and player stats
    fun generateNpc(realmLevel: Int = 1): NpcStats {
        val base = StatSystem.getStats()
        val bonus = StatSystem.getEquipmentBonus()

        val realmScale = 1f + (realmLevel * 0.25f)
        val variance = { v: Int -> (v * realmScale + Random.nextInt(-v / 10, v / 10)).toInt() }

        val body = variance((base["hp"] ?: 50) / 20)
        val mind = variance((base["atk"] ?: 10) / 3)
        val soul = variance((base["def"] ?: 5) / 2)
        val luck = variance((base["luck"] ?: 3))
        val charm = Random.nextInt(5, 15)

        val hp = (base["hp"] ?: 100) + bonus["hp"]!! + body * 10
        val atk = (base["atk"] ?: 15) + bonus["atk"]!! + mind * 2
        val def = (base["def"] ?: 10) + bonus["def"]!! + soul * 2

        return NpcStats(
            name = npcNames.random(),
            realm = realmLevel,
            hp = hp,
            atk = atk,
            def = def,
            luck = luck,
            charm = charm,
            body = body,
            mind = mind,
            soul = soul
        )
    }

    fun getNpcSummary(npc: NpcStats): String {
        return """
            ${npc.name}
            Realm: ${npc.realm}
            HP: ${npc.hp} | ATK: ${npc.atk} | DEF: ${npc.def}
            Body: ${npc.body} | Mind: ${npc.mind} | Soul: ${npc.soul}
            Luck: ${npc.luck} | Charm: ${npc.charm}
        """.trimIndent()
    }
}
