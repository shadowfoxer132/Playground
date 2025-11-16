// File: PlayerData.kt
// Purpose: Single source of truth for core player values (Qi etc.)

package com.xianxia.rpg

object PlayerData {

    // Core resource for all progression.
    // Using Long so late-game / idle gains never overflow.
    var qi: Long = 0L

    // Optional combat-facing snapshots (some systems may use these;
    // kept as Ints to match CombatSystem / StatSystem expectations).
    var currentHp: Int = 0
    var maxHp: Int = 0
    var attack: Int = 0
    var defense: Int = 0
    var luck: Int = 0
}
