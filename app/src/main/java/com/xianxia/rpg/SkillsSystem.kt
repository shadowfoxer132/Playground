// File: SkillsSystem.kt
// Purpose: Manage known skills and 4-slot equipped loadout (compatible with CombatSystem)
package com.xianxia.rpg

object SkillsSystem {

    data class Skill(
        val id: String,
        val name: String,
        val description: String
    )

    private val allSkills: MutableList<Skill> = mutableListOf()
    private val equippedSlots: Array<String?> = arrayOfNulls(4)

    init {
        register(
            Skill(
                id = "piercing_qi_palm",
                name = "Piercing Qi Palm",
                description = "A focused strike that drives Qi through weak points."
            )
        )
        register(
            Skill(
                id = "stonewall_guard",
                name = "Stonewall Guard",
                description = "Reinforces the body with layered Qi, softening incoming blows."
            )
        )
        register(
            Skill(
                id = "flowing_dantian_strike",
                name = "Flowing Dantian Strike",
                description = "Rhythmic blows that follow the rotation of the dantian."
            )
        )
        register(
            Skill(
                id = "silent_step_slash",
                name = "Silent Step Slash",
                description = "Footwork that erases presence before a cutting sweep."
            )
        )

        for (i in 0 until 4) {
            equippedSlots[i] = allSkills.getOrNull(i)?.id
        }
    }

    private fun register(skill: Skill) {
        allSkills.add(skill)
    }

    fun getAllSkills(): List<Skill> = allSkills

    fun getEquippedSkills(): List<Skill?> {
        return equippedSlots.map { id ->
            allSkills.firstOrNull { it.id == id }
        }
    }

    fun getEquippedSkillNames(): List<String> {
        return getEquippedSkills().mapNotNull { it?.name }
    }

    fun equipSkill(slotIndex: Int, skillId: String): Boolean {
        if (slotIndex !in 0..3) return false
        val skill = allSkills.firstOrNull { it.id == skillId } ?: return false
        equippedSlots[slotIndex] = skill.id
        return true
    }
}
