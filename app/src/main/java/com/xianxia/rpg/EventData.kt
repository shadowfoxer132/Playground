// File: EventData.kt
// Purpose: Lightweight fate/tribulation system hooked into realms, Qi, and economy
package com.xianxia.rpg

import kotlin.random.Random

object EventData {
    private data class Event(
        val id: String,
        val minRealmIndex: Int,
        val maxRealmIndex: Int,
        val weight: Int,
        val condition: () -> Boolean,
        val effect: () -> String
    )

    private val meditationEvents: List<Event> = listOf(
        Event("minor_insight", 0, 25, 26, { true }) {
            val gain = 15 + GameEngine.currentRealmIndex * 2
            PlayerData.qi += gain
            "A brief clarity blossoms in your mind. (+$gain Qi)"
        },
        Event("gentle_fortune", 5, 120, 14, { true }) {
            val stones = 5L + (GameEngine.currentRealmIndex / 4).toLong()
            EconomySystem.addStones(stones)
            "A forgotten pouch surfaces in memory. (+$stones Spirit Stones)"
        },
        Event("shallow_heart_demon", 8, 80, 10, { CombatSystem.playerCurrentHp > 10 }) {
            val stats = StatSystem.getStats()
            val loss = (stats.maxHp / 12).coerceAtLeast(5)
            CombatSystem.playerCurrentHp = (CombatSystem.playerCurrentHp - loss).coerceAtLeast(1)
            "Doubts stir within. Heart demon gnaws (-$loss HP)."
        }
    )

    private fun pick(events: List<Event>, realmIndex: Int): Event? {
        val pool = events.filter {
            realmIndex in it.minRealmIndex..it.maxRealmIndex && it.weight > 0 && it.condition()
        }
        if (pool.isEmpty()) return null
        val total = pool.sumOf { it.weight }
        val roll = Random.nextInt(total)
        var acc = 0
        for (e in pool) {
            acc += e.weight
            if (roll < acc) return e
        }
        return null
    }

    fun tryMeditationEvent(): String? {
        val idx = GameEngine.currentRealmIndex
        if (Random.nextInt(100) >= 16) return null
        val ev = pick(meditationEvents, idx) ?: return null
        return ev.effect()
    }

    fun tryArenaWinEvent(): String? = null
    fun tryIdleEvent(): String? = null
}
