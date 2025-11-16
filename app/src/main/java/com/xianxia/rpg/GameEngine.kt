// File: GameEngine.kt
// Purpose:
//   Core cultivation logic with 10-step minor realms, manual major breakthroughs,
//   passive Qi, HP regen, offline gains, and mission hooks.
//   - Realm names & thresholds come from CultivationRanks (major realms).
//   - Each major realm has 10 automatic minor steps (1..10) based on Qi.
//   - Qi is capped at the next major requirement; no overflow past breakthrough.
//   - ONLY major realm breakthroughs require a manual click.
//   - Pacing tuned slower to match idle-style thresholds.
//
// Notes on pacing:
//   - Passive Qi now grows slowly: base 1/sec + small bumps per 5 majors.
//   - Click Qi is reduced and scales gently with major/minor.
//   - All gains route through applyCappedQiGain() so minors auto-advance from Qi.

package com.xianxia.rpg

import android.content.Context
import kotlin.math.min

object GameEngine {

    // ---------- Persistence ----------

    private const val PREF_NAME = "xianxia_progress"
    private const val KEY_QI = "qi"
    private const val KEY_REALM = "realm_index"
    private const val KEY_MINOR = "minor_step"
    private const val KEY_HP = "hp"
    private const val KEY_LAST_TICK = "last_tick_ms"

    private const val MINOR_PER_MAJOR = 10

    // Major realm index into CultivationRanks
    // (advanced ONLY via attemptManualBreakthrough)
    var currentRealmIndex: Int = 0
        private set

    // 1..MINOR_PER_MAJOR: automatic step inside the current major realm
    private var currentMinorStep: Int = 1

    // =========================================================
    // Realm Labels & Thresholds
    // =========================================================

    fun getCurrentRealmName(): String {
        val majorName = CultivationRanks.getName(currentRealmIndex)
        // Example: "Qi Condensation (4/10)"
        return "$majorName (${currentMinorStep}/$MINOR_PER_MAJOR)"
    }

    fun getRealmName(index: Int): String =
        CultivationRanks.getName(index)

    // For StatSystem / others
    fun getRealmThreshold(index: Int): Long =
        CultivationRanks.getQiRequired(index)

    /**
     * Label for the "Next:" UI line.
     *
     * - While climbing minors (auto):     "Next minor: X Qi"
     * - When ready for major breakthrough:"Breakthrough: X Qi (Tap)"
     * - At absolute top:                  "Max Realm"
     */
    fun getNextRequirementLabel(): String {
        val next = getNextThreshold()
        if (next == Long.MAX_VALUE) return "Max Realm"

        return if (currentMinorStep < MINOR_PER_MAJOR) {
            "Next minor: $next Qi"
        } else {
            "Breakthrough: $next Qi (Tap)"
        }
    }

    /**
     * Qi needed for the *next step within the current major*:
     *  - Minor 1-9: evenly split between current & next major.
     *  - Minor 10:  exact threshold of next major (breakthrough requirement).
     *
     * NOTE: This is purely for UI; minors auto-advance via recalcRealm().
     */
    private fun getNextThreshold(): Long {
        val base = getRealmThreshold(currentRealmIndex)
        val nextMajor = getRealmThreshold(currentRealmIndex + 1)
        if (nextMajor == Long.MAX_VALUE) return Long.MAX_VALUE

        return if (currentMinorStep < MINOR_PER_MAJOR) {
            val span = (nextMajor - base).coerceAtLeast(MINOR_PER_MAJOR.toLong())
            val segment = (span / MINOR_PER_MAJOR).coerceAtLeast(1L)
            base + (segment * currentMinorStep)
        } else {
            nextMajor
        }
    }

    // =========================================================
    // Qi Cap (Major Breakthrough Gate)
    // =========================================================

    /**
     * Qi cap for the **current major realm**:
     *  - If there is a next major: cap = its required Qi.
     *  - If at the final major: no cap (Long.MAX_VALUE).
     */
    private fun getQiCapForCurrentRealm(): Long {
        val nextIndex = currentRealmIndex + 1
        val nextReq = CultivationRanks.getQiRequired(nextIndex)
        return if (nextReq == Long.MAX_VALUE || nextReq <= 0L) {
            Long.MAX_VALUE
        } else {
            nextReq
        }
    }

    /**
     * Apply Qi gain but clamp at the current realm's major breakthrough requirement.
     * Any excess above the cap is discarded.
     *
     * Minors are automatic:
     *  - As Qi moves between [currentMajor, nextMajor), recalcRealm() updates minor step.
     *  - No manual click for minors.
     *
     * Returns the *actual* Qi gained.
     */
    private fun applyCappedQiGain(delta: Long): Long {
        if (delta <= 0L) return 0L

        val cap = getQiCapForCurrentRealm()
        val before = PlayerData.qi.coerceAtLeast(0L)

        // Already capped at major requirement: wait for manual breakthrough.
        if (cap != Long.MAX_VALUE && before >= cap) {
            PlayerData.qi = cap
            recalcRealm()
            return 0L
        }

        val after = if (cap == Long.MAX_VALUE) {
            before + delta
        } else {
            (before + delta).coerceAtMost(cap)
        }

        val gained = (after - before).coerceAtLeast(0L)
        PlayerData.qi = after
        recalcRealm()
        return gained
    }

    // Public helper for any external capped Qi awards
    fun addQiCapped(amount: Long): Long = applyCappedQiGain(amount)

    // =========================================================
    // Passive Qi / Click Qi (slower pacing)
    // =========================================================

    /**
     * Idle-style passive rate:
     *   base 1/sec + +1 per 5 major realms, +1 every 3 minor steps inside a major.
     *   This grows much slower than thresholds, stretching time-to-breakthrough.
     */
    fun getPassiveRate(): Int {
        val base = 1
        val majorBump = (currentRealmIndex / 5)          // +1 every 5 majors
        val minorBump = ((currentMinorStep - 1) / 3)     // +1 at minors 4 and 7
        val sectBonus = SectSystem.getPassiveBonus()
        val total = base + majorBump + minorBump + sectBonus
        return total.coerceAtLeast(1)
    }

    /**
     * Click gains are intentionally modest:
     *   3 + floor(major/4) + floor((minor-1)/3)
     * Feels better than flat 1 while keeping idle pacing intact.
     */
    fun getClickBonus(): Int = 0

    fun gainClickQi(): Long {
        val clickBase =
            3L +
            (currentRealmIndex / 4).toLong() +      // small bump every 4 majors
            ((currentMinorStep - 1) / 3).toLong()   // small bump at minors 4 and 7
        val total = (clickBase + getClickBonus()).coerceAtLeast(1L)

        val gained = applyCappedQiGain(total)
        if (gained > 0L) {
            SectMissions.updateProgress(qiDelta = gained)
        }
        return gained
    }

    /**
     * Passive Qi tick (e.g. once per second).
     * Returns *actual* Qi gained after cap.
     */
    fun tickPassive(): Long {
        val rate = getPassiveRate()
        if (rate <= 0) return 0L

        val gained = applyCappedQiGain(rate.toLong())
        if (gained > 0L) {
            SectMissions.updateProgress(qiDelta = gained)
        }
        return gained
    }

    // =========================================================
    // HP Regen
    // =========================================================

    fun getHpRegenPerSecond(maxHp: Int): Int {
        if (maxHp <= 0) return 0
        // Baseline: ~full heal per 60s; scales with realm + minor.
        val baseRegen = (maxHp / 60.0).toInt().coerceAtLeast(5)
        val realmFactor = 1.0 + (currentRealmIndex * 0.25)
        val minorFactor = 1.0 + ((currentMinorStep - 1) * 0.03)
        return (baseRegen * realmFactor * minorFactor).toInt().coerceAtLeast(1)
    }

    fun tickHpRegen() {
        if (AiSystem.isBattleActive()) return

        val stats = StatSystem.getStats()
        val maxHp = stats.maxHp
        if (maxHp <= 0) return

        val regen = getHpRegenPerSecond(maxHp)
        if (regen <= 0) return

        val newHp = (CombatSystem.playerCurrentHp + regen).coerceIn(0, maxHp)
        CombatSystem.playerCurrentHp = newHp
    }

    // =========================================================
    // Realm Progress / Minor Steps (AUTO)
    // =========================================================

    /**
     * AUTO minor progression:
     *  - Uses current Qi to set minor step 1..10 inside current major realm.
     *  - Does NOT auto-increment major realm; that requires manual breakthrough.
     */
    fun recalcRealm() {
        val base = getRealmThreshold(currentRealmIndex)
        val nextMajor = getRealmThreshold(currentRealmIndex + 1)

        // No further major realm → lock minor at max.
        if (nextMajor == Long.MAX_VALUE || nextMajor <= base) {
            currentMinorStep = MINOR_PER_MAJOR
            return
        }

        val qi = PlayerData.qi

        if (qi <= base) {
            currentMinorStep = 1
            return
        }

        val span = (nextMajor - base).coerceAtLeast(MINOR_PER_MAJOR.toLong())
        val segment = (span / MINOR_PER_MAJOR).coerceAtLeast(1L)

        // Clamp to [base+1, nextMajor-1] so 10/10 is just before manual breakthrough.
        val effectiveQi = qi.coerceIn(base + 1, nextMajor - 1)
        val progress = (effectiveQi - base).coerceAtLeast(0L)
        val stepIndex = (progress / segment).toInt()

        currentMinorStep = (stepIndex + 1).coerceIn(1, MINOR_PER_MAJOR)
    }

    // =========================================================
    // Manual Breakthrough (MAJOR ONLY)
    // =========================================================

    /**
     * Only advances MAJOR realms.
     * Requirements:
     *  - currentMinorStep == 10 (auto from Qi)
     *  - Qi >= next major's required Qi (we cap at this)
     *
     * Minor steps (1..10) are automatic; no click needed.
     */
    fun attemptManualBreakthrough(): String {
        val nextMajor = currentRealmIndex + 1
        if (nextMajor > CultivationRanks.getMaxIndex()) {
            return "You stand at the peak of cultivation."
        }

        if (currentMinorStep < MINOR_PER_MAJOR) {
            return "Your foundation is unstable. Reach the 10th minor realm first."
        }

        val requiredQi = CultivationRanks.getQiRequired(nextMajor)
        if (requiredQi == Long.MAX_VALUE) {
            return "You stand at the peak of cultivation."
        }

        if (PlayerData.qi < requiredQi) {
            val diff = requiredQi - PlayerData.qi
            return "Your Qi is insufficient. You require $diff more Qi to attempt this breakthrough."
        }

        // Advance major realm; Qi already >= required.
        currentRealmIndex = nextMajor
        currentMinorStep = 1

        SectMissions.updateProgress(breakthroughs = 1)

        val newName = CultivationRanks.getName(currentRealmIndex)
        return "You shatter your bottleneck and ascend to $newName!"
    }

    /**
     * Helper for notification/alarm code to know if a major breakthrough
     * is currently available (10/10 and Qi capped at next major).
     */
    fun isBreakthroughReady(): Boolean {
        val nextMajor = currentRealmIndex + 1
        if (nextMajor > CultivationRanks.getMaxIndex()) return false

        val requiredQi = CultivationRanks.getQiRequired(nextMajor)
        if (requiredQi <= 0L || requiredQi == Long.MAX_VALUE) return false

        return currentMinorStep >= MINOR_PER_MAJOR && PlayerData.qi >= requiredQi
    }

    // =========================================================
    // Load / Save + Offline Gains
    // =========================================================

    fun loadFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        val qi = prefs.getLong(KEY_QI, 0L).coerceAtLeast(0L)
        val realm = prefs.getInt(KEY_REALM, 0).coerceAtLeast(0)
        val minor = prefs.getInt(KEY_MINOR, 1).coerceIn(1, MINOR_PER_MAJOR)
        val hpStored = prefs.getInt(KEY_HP, -1)
        val lastTick = prefs.getLong(KEY_LAST_TICK, 0L)

        PlayerData.qi = qi
        currentRealmIndex = realm
        currentMinorStep = minor
        recalcRealm()

        val stats = StatSystem.getStats()
        val maxHp = stats.maxHp.coerceAtLeast(1)

        val loadHp = if (hpStored in 0..maxHp) hpStored else maxHp
        CombatSystem.playerCurrentHp = loadHp.coerceIn(0, maxHp)

        // Offline gains (capped; minors auto from Qi)
        if (lastTick > 0L) {
            val now = System.currentTimeMillis()
            val elapsedSeconds = ((now - lastTick) / 1000L).coerceAtLeast(0L)
            if (elapsedSeconds > 0L) {
                applyOfflineGains(elapsedSeconds, maxHp)
            }
        }

        if (CombatSystem.playerCurrentHp > stats.maxHp) {
            CombatSystem.playerCurrentHp = stats.maxHp
        }
    }

    fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val stats = StatSystem.getStats()
        val maxHp = stats.maxHp.coerceAtLeast(1)
        val hp = CombatSystem.playerCurrentHp.coerceIn(0, maxHp)

        prefs.edit()
            .putLong(KEY_QI, PlayerData.qi.coerceAtLeast(0L))
            .putInt(KEY_REALM, currentRealmIndex)
            .putInt(KEY_MINOR, currentMinorStep)
            .putInt(KEY_HP, hp)
            .putLong(KEY_LAST_TICK, System.currentTimeMillis())
            .apply()
    }

    private fun applyOfflineGains(elapsedSeconds: Long, maxHp: Int) {
        if (elapsedSeconds <= 0L) return

        // Passive Qi while offline (capped; minors auto via recalcRealm)
        val passiveRate = getPassiveRate().coerceAtLeast(0)
        if (passiveRate > 0) {
            val rawGain = elapsedSeconds * passiveRate.toLong()
            val gained = applyCappedQiGain(rawGain)
            if (gained > 0L) {
                SectMissions.updateProgress(qiDelta = gained)
            }
        }

        // HP regen while offline
        if (maxHp > 0) {
            val regen = getHpRegenPerSecond(maxHp).coerceAtLeast(0)
            if (regen > 0) {
                val missing = (maxHp - CombatSystem.playerCurrentHp).coerceAtLeast(0)
                if (missing > 0) {
                    val potential = elapsedSeconds * regen.toLong()
                    val hpGain = min(potential, missing.toLong()).toInt()
                    if (hpGain > 0) {
                        CombatSystem.playerCurrentHp =
                            (CombatSystem.playerCurrentHp + hpGain).coerceIn(0, maxHp)
                    }
                }
            }
        }

        recalcRealm()
    }

    // =========================================================
    // Reset / Debug
    // =========================================================

    fun resetAll() {
        currentRealmIndex = 0
        currentMinorStep = 1
        PlayerData.qi = 0L
        try {
            val stats = StatSystem.getStats()
            CombatSystem.playerCurrentHp = stats.maxHp
        } catch (_: Throwable) {
            CombatSystem.playerCurrentHp = 1
        }
    }

    fun debugSetRealm(index: Int, minor: Int = 1) {
        currentRealmIndex = index.coerceAtLeast(0)
        currentMinorStep = minor.coerceIn(1, MINOR_PER_MAJOR)
        recalcRealm()
    }
}
