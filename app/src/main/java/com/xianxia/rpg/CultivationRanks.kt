// File: CultivationRanks.kt
// Purpose:
//   Central source of truth for all cultivation realms & Qi thresholds.
//   - 1000 realms (10 minors per major stage).
//   - Idle-style pacing: exponential per-major growth + eased minor steps.
//   - Safe Long handling with conservative clamping.
//
// Used by GameEngine / others:
//   - getQiRequired(index), getName(index), getMaxIndex(),
//     getThreshold(index), getRank(index), getNextRequirementLabel(...)

package com.xianxia.rpg

import kotlin.math.pow
import kotlin.math.roundToLong

object CultivationRanks {

    data class Rank(
        val index: Int,      // 0-based realm index
        val name: String,    // Display name
        val qiRequired: Long // Total Qi needed to ENTER this realm
    )

    // -------------------------- Tuning knobs --------------------------
    private const val REALM_COUNT = 1000       // total realms
    private const val STEPS_PER_STAGE = 10     // minors per major

    // Slower progression → raise MAJOR_MULT (1.50 .. 2.00 typical idle range)
    private const val MAJOR_MULT = 1.75

    // Entrance Qi for the first major AFTER index 0 (i.e., realm index 10)
    private const val BASE_REQ = 50_000L

    // Linear floor per major to prevent tiny increments early
    private const val LINEAR_FLOOR = 10_000L

    // Minor-step easing (>= 1). 1.0 = linear. 2.0 = quadratic ease-in (slower early minors).
    private const val EASE_POW = 2.0

    // -------------------------- Names --------------------------
    private val stageNames = listOf(
        "Body Tempering",
        "Qi Condensation",
        "Foundation Establishment",
        "Core Formation",
        "Golden Core",
        "Nascent Soul",
        "Soul Formation",
        "Soul Splitting",
        "Void Refining",
        "Spirit Severing",

        "Saint Foundation",
        "Saint Core",
        "Saint King",
        "Saint Emperor",
        "Half-Step Immortal",
        "Immortal Foundation",
        "Immortal Lord",
        "Immortal King",
        "Immortal Emperor",
        "Void Immortal",

        "Heavenly Lord",
        "Heavenly King",
        "Heavenly Emperor",
        "Ancestral Immortal",
        "Primordial Immortal",
        "World Lord",
        "World King",
        "World Emperor",
        "Cosmic Lord",
        "Cosmic Emperor",

        "Dao Initiate",
        "Dao Lord",
        "Dao King",
        "Dao Emperor",
        "Origin Dao",
        "Primal Source",
        "Chaos Initiate",
        "Chaos Lord",
        "Chaos King",
        "Chaos Emperor",

        "Eternal Initiate",
        "Eternal Lord",
        "Eternal King",
        "Eternal Emperor",
        "Mythic Initiate",
        "Mythic Lord",
        "Mythic King",
        "Mythic Emperor",
        "Immortal Flame Dragon Emperor Form"
    )

    // ---------------------- Ladder generation ----------------------
    private val ranks: List<Rank> = buildList {
        // Precompute entrance requirement for each MAJOR (every 10 indices).
        // major 0 entrance (index 0) = 0 by definition.
        val majorCount = (REALM_COUNT + STEPS_PER_STAGE - 1) / STEPS_PER_STAGE
        val majorEntrance = LongArray(majorCount) { 0L }
        majorEntrance[0] = 0L
        if (majorCount > 1) majorEntrance[1] = BASE_REQ

        for (m in 2 until majorCount) {
            val prev = majorEntrance[m - 1].coerceAtLeast(0L)
            // Multiplicative growth with linear floor; clamp safely.
            val mult = (prev.toDouble() * MAJOR_MULT).roundToLong()
            val next = mult.coerceAtLeast(prev + (LINEAR_FLOOR * m))
            majorEntrance[m] = clampSafe(next)
        }

        // Build all realm indices 0..REALM_COUNT-1
        for (i in 0 until REALM_COUNT) {
            val majorIdx = i / STEPS_PER_STAGE
            val stepInMajor = (i % STEPS_PER_STAGE) + 1 // 1..10
            val name = "${stageNameFor(majorIdx)} $stepInMajor"

            val req = if (i == 0) {
                0L
            } else {
                val base = majorEntrance[majorIdx]
                val nextMajorReq = if (majorIdx + 1 < majorEntrance.size)
                    majorEntrance[majorIdx + 1] else Long.MAX_VALUE

                if (nextMajorReq == Long.MAX_VALUE) {
                    Long.MAX_VALUE
                } else if (stepInMajor == 1) {
                    // Entrance of this major (first minor) uses the major entrance directly.
                    base
                } else {
                    // Minor progression from base → nextMajorReq using eased interpolation.
                    val span = (nextMajorReq - base).coerceAtLeast(STEPS_PER_STAGE.toLong())
                    val t = (stepInMajor - 1).toDouble() / (STEPS_PER_STAGE - 1).toDouble() // 0..1 for steps 1..10
                    val eased = easeInPow(t, EASE_POW)                                     // more cost back-loaded
                    val offset = (span * eased).roundToLong().coerceAtLeast(1L)
                    clampSafe(base + offset)
                }
            }

            add(Rank(i, name, req))
        }
    }

    private fun easeInPow(t: Double, powK: Double): Double =
        if (powK <= 1.0) t else t.pow(powK)

    private fun clampSafe(x: Long): Long =
        x.coerceIn(0L, Long.MAX_VALUE / 2) // keep far from overflow for future scaling

    private fun stageNameFor(majorIdx: Int): String {
        val idx = majorIdx.coerceAtLeast(0)
        val nameIndex = (idx % ((stageNames.size).coerceAtLeast(1)))
        // Repeat last label once we exceed the provided set.
        return stageNames.getOrElse(nameIndex) { stageNames.last() }
    }

    // -------------------------- Accessors --------------------------
    fun getAll(): List<Rank> = ranks

    fun getByIndex(index: Int): Rank =
        ranks.getOrElse(index.coerceIn(0, ranks.lastIndex)) { ranks.last() }

    fun getName(index: Int): String = getByIndex(index).name

    fun getQiRequired(index: Int): Long =
        if (index in ranks.indices) ranks[index].qiRequired else Long.MAX_VALUE

    fun getMaxIndex(): Int = ranks.lastIndex

    // ---------------------- Compatibility helpers ----------------------
    fun getThreshold(index: Int): Long = getQiRequired(index)
    fun getRank(index: Int): Rank? = if (index in ranks.indices) ranks[index] else null

    // ---------------------- Optional UI helpers ----------------------
    fun findHighestReachable(qi: Long): Rank {
        if (qi <= 0L) return ranks.first()
        var res = ranks.first()
        for (r in ranks) {
            if (qi >= r.qiRequired) res = r else break
        }
        return res
    }

    fun getNextRank(currentIndex: Int): Rank? {
        val next = currentIndex + 1
        return if (next in ranks.indices) ranks[next] else null
    }

    fun getNextRequirementLabel(currentIndex: Int, currentQi: Long? = null): String {
        val next = getNextRank(currentIndex) ?: return "Max Realm"
        val need = next.qiRequired
        if (need == Long.MAX_VALUE) return "Max Realm"
        return if (currentQi != null && currentQi >= need) "Max Realm" else "Next: ${need} Qi"
    }
}
