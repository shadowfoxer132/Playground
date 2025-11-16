// File: StatSystem.kt
// Purpose: Realistic realm scaling with exponential HP growth and regen-friendly pacing.

package com.xianxia.rpg

object StatSystem {

    data class Stats(
        val maxHp: Int,
        val qiAttack: Int,
        val defense: Int,
        val luck: Int,
        val trade: Int,
        val critChance: Int
    )

    // ---- Main accessor ----
    fun getStats(): Stats {
        val base = getBaseStats()
        val equip = getEquipmentBonus()
        val sect = getSectBonus()

        return Stats(
            maxHp = (base.maxHp + equip.maxHp + sect.maxHp).coerceAtLeast(1),
            qiAttack = (base.qiAttack + equip.qiAttack + sect.qiAttack).coerceAtLeast(1),
            defense = (base.defense + equip.defense + sect.defense).coerceAtLeast(0),
            luck = (base.luck + equip.luck + sect.luck).coerceAtLeast(0),
            trade = (base.trade + equip.trade + sect.trade).coerceAtLeast(0),
            critChance = (base.critChance + equip.critChance + sect.critChance)
                .coerceIn(5, 80)
        )
    }

    // ---- Base Stat Scaling ----

    private const val MINOR_PER_MAJOR = 10

    private fun getBaseStats(): Stats {
        val major = GameEngine.currentRealmIndex.coerceAtLeast(0)
        val minor = getMinorStepApprox().coerceIn(1, MINOR_PER_MAJOR)

        // New baseline for smoother early game
        val baseHp = 500.0
        val baseAtk = 25.0
        val baseDef = 12.0
        val baseLuck = 5.0

        // Major Realm — heavy exponential scaling:
        // Each major realm roughly doubles HP and boosts offense by ~80%.
        val majorHpMult = Math.pow(2.0, major.toDouble())     // HP doubles per major
        val majorAtkMult = Math.pow(1.8, major.toDouble())    // +80% ATK per major
        val majorDefMult = Math.pow(1.6, major.toDouble())    // +60% DEF per major
        val majorLuckMult = 1.0 + major * 0.25

        // Minor Realm — small increases between majors
        val minorProgress = (minor - 1).toDouble() / (MINOR_PER_MAJOR - 1).coerceAtLeast(1)
        val minorHpMult = 1.0 + minorProgress * 0.25
        val minorAtkMult = 1.0 + minorProgress * 0.20
        val minorDefMult = 1.0 + minorProgress * 0.15
        val minorLuckMult = 1.0 + minorProgress * 0.10

        val hp = (baseHp * majorHpMult * minorHpMult).toInt().coerceAtLeast(200)
        val atk = (baseAtk * majorAtkMult * minorAtkMult).toInt().coerceAtLeast(10)
        val def = (baseDef * majorDefMult * minorDefMult).toInt().coerceAtLeast(4)
        val luck = (baseLuck * majorLuckMult * minorLuckMult).toInt().coerceAtLeast(1)

        return Stats(
            maxHp = hp,
            qiAttack = atk,
            defense = def,
            luck = luck,
            trade = 0,
            critChance = 12
        )
    }

    private fun getMinorStepApprox(): Int {
        val major = GameEngine.currentRealmIndex
        val base = GameEngine.getRealmThreshold(major)
        val next = GameEngine.getRealmThreshold(major + 1)
        if (next == Long.MAX_VALUE || next <= base) return MINOR_PER_MAJOR

        val qi = PlayerData.qi.coerceAtLeast(0L)
        if (qi <= base) return 1

        val span = (next - base).coerceAtLeast(MINOR_PER_MAJOR.toLong())
        val segment = (span / MINOR_PER_MAJOR).coerceAtLeast(1L)
        val effectiveQi = qi.coerceIn(base + 1, next - 1)
        val progress = (effectiveQi - base).coerceAtLeast(0L)
        val idx = (progress / segment).toInt()
        return (idx + 1).coerceIn(1, MINOR_PER_MAJOR)
    }

    // ---- Equipment Bonus ----
    fun getEquipmentBonus(): Stats {
        val weapon = InventorySystem.getEquippedWeapon()
        val armor = InventorySystem.getEquippedArmor()

        val bonusHp = (weapon?.hp ?: 0) + (armor?.hp ?: 0)
        val bonusAtk = (weapon?.attack ?: 0) + (armor?.attack ?: 0)
        val bonusDef = (weapon?.defense ?: 0) + (armor?.defense ?: 0)
        val bonusLuck = (weapon?.luck ?: 0) + (armor?.luck ?: 0)

        return Stats(
            maxHp = bonusHp,
            qiAttack = bonusAtk,
            defense = bonusDef,
            luck = bonusLuck,
            trade = 0,
            critChance = 0
        )
    }

    // ---- Sect Bonus ----
    private fun getSectBonus(): Stats {
        val b = SectSystem.StatBuffs
        return Stats(
            maxHp = b.hpBonus,
            qiAttack = b.attackBonus,
            defense = 0,
            luck = b.luckBonus,
            trade = 0,
            critChance = 0
        )
    }

    // ---- Display Helper ----
    fun getStatsString(): String {
        val s = getStats()
        return buildString {
            append("HP: ${s.maxHp}\n")
            append("ATK: ${s.qiAttack}\n")
            append("DEF: ${s.defense}\n")
            append("LUCK: ${s.luck}\n")
        }.trimEnd()
    }
}

operator fun StatSystem.Stats.get(key: String): Int? = when (key) {
    "hp" -> maxHp
    "atk" -> qiAttack
    "def" -> defense
    "luck" -> luck
    "trade" -> trade
    "crit", "critChance" -> critChance
    else -> null
}
