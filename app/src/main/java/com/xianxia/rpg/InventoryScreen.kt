// File: InventoryScreen.kt
// Fullscreen Inner Inventory with Equipped / Skills / Inventory tabs.
// Uses InventorySystem, SkillsSystem, StatSystem; equip is clickable.
package com.xianxia.rpg

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class InventoryScreen(private val activity: AppCompatActivity) {

    private enum class TopTab { EQUIPPED, SKILLS, INVENTORY }
    private enum class InvTab { WEAPONS, ARMOR, CONSUMABLES }

    private var rootOverlay: FrameLayout? = null
    private var topTab: TopTab = TopTab.EQUIPPED
    private var invTab: InvTab = InvTab.WEAPONS

    private var topContent: LinearLayout? = null
    private var rightPanel: LinearLayout? = null
    private var leftFilterColumn: LinearLayout? = null

    // ---------- Public ----------

    fun show() {
        if (rootOverlay != null) return

        val root = activity.window?.decorView
            ?.findViewById<ViewGroup>(android.R.id.content) ?: return

        val overlay = FrameLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#E6000000")) // dark translucent
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050508"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setPadding(24, 32, 24, 24)
        }

        val title = TextView(activity).apply {
            text = "Inner Inventory"
            setTextColor(Color.parseColor("#FFD700"))
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val tabRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16, 0, 8) }
        }

        fun topTabButton(label: String, which: TopTab) =
            Button(activity).apply {
                text = label
                textSize = 13f
                setAllCaps(false)
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { setMargins(4, 0, 4, 0) }
                setOnClickListener {
                    topTab = which
                    render()
                }
            }

        tabRow.addView(topTabButton("Equipped", TopTab.EQUIPPED))
        tabRow.addView(topTabButton("Skills", TopTab.SKILLS))
        tabRow.addView(topTabButton("Inventory", TopTab.INVENTORY))

        topContent = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, 8, 0, 8) }
        }

        val closeBtn = Button(activity).apply {
            text = "Close"
            textSize = 12f
            setAllCaps(false)
            setTextColor(Color.parseColor("#FFD700"))
            setBackgroundColor(Color.parseColor("#202020"))
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.END
                setMargins(0, 8, 0, 0)
            }
            setOnClickListener { dismiss() }
        }

        container.addView(title)
        container.addView(tabRow)
        container.addView(topContent)
        container.addView(closeBtn)

        overlay.addView(container)
        root.addView(overlay)

        rootOverlay = overlay
        render()
    }

    // ---------- Internal lifecycle ----------

    private fun dismiss() {
        val root = activity.window?.decorView
            ?.findViewById<ViewGroup>(android.R.id.content) ?: return
        rootOverlay?.let { root.removeView(it) }
        rootOverlay = null
    }

    private fun render() {
        val content = topContent ?: return
        content.removeAllViews()
        when (topTab) {
            TopTab.EQUIPPED -> renderEquipped(content)
            TopTab.SKILLS -> renderSkills(content)
            TopTab.INVENTORY -> renderInventory(content)
        }
    }

    // ---------- EQUIPPED TAB ----------

    private fun renderEquipped(parent: LinearLayout) {
        parent.addView(label("Equipped Gear", 18f, "#FFD700", true))

        val stats = StatSystem.getStats()
        val weapon = InventorySystem.getEquippedWeapon()
        val armor = InventorySystem.getEquippedArmor()

        val equipInfo = buildString {
            append("Weapon: ").append(weapon?.name ?: "None").append('\n')
            append("Armor : ").append(armor?.name ?: "None").append('\n')
        }
        parent.addView(label(equipInfo, 14f, "#C0FFA8", false))

        var bonusHp = 0
        var bonusAtk = 0
        var bonusDef = 0
        var bonusLuck = 0

        fun addBonus(item: InventorySystem.Item?) {
            if (item == null) return
            bonusHp += item.hp
            bonusAtk += item.attack
            bonusDef += item.defense
            bonusLuck += item.luck
        }

        addBonus(weapon)
        addBonus(armor)

        val total = buildString {
            append("Total Stats\n")
            append("HP   ${stats.maxHp + bonusHp}  (+$bonusHp)\n")
            append("ATK  ${stats.qiAttack + bonusAtk}  (+$bonusAtk)\n")
            append("DEF  ${stats.defense + bonusDef}  (+$bonusDef)\n")
            append("Luck ${stats.luck + bonusLuck}  (+$bonusLuck)")
        }
        parent.addView(label(total, 13f, "#9AD4FF", false))
    }

    // ---------- SKILLS TAB ----------

    private fun renderSkills(parent: LinearLayout) {
        parent.addView(label("Equipped Skills", 18f, "#FFD700", true))

        val equipped = SkillsSystem.getEquippedSkillNames()
        if (equipped.isEmpty()) {
            parent.addView(label("No skills equipped.", 14f, "#C0C0C0", false))
        } else {
            val eqText = buildString {
                equipped.forEachIndexed { i, name ->
                    append("${i + 1}. $name\n")
                }
            }.trimEnd()
            parent.addView(label(eqText, 14f, "#C0FFA8", false))
        }

        parent.addView(label("\nAll Techniques", 16f, "#FFD700", true))

        val all = SkillsSystem.getAllSkills()
        if (all.isEmpty()) {
            parent.addView(label("You have yet to comprehend any techniques.", 13f, "#C0C0C0", false))
        } else {
            val allText = buildString {
                all.forEach { s ->
                    append("• ${s.name}\n")
                }
            }.trimEnd()
            parent.addView(label(allText, 13f, "#9AD4FF", false))
        }
    }

    // ---------- INVENTORY TAB ----------

    private fun renderInventory(parent: LinearLayout) {
        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Left: filters
        leftFilterColumn = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#101010"))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                0.3f
            ).apply { setMargins(0, 0, 8, 0) }
        }

        fun filterButton(label: String, tab: InvTab) =
            Button(activity).apply {
                text = label
                textSize = 12f
                setAllCaps(false)
                setTextColor(Color.parseColor("#FFD700"))
                setBackgroundColor(
                    if (invTab == tab) Color.parseColor("#202020")
                    else Color.parseColor("#101010")
                )
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                ).apply { setMargins(2, 2, 2, 2) }
                setOnClickListener {
                    invTab = tab
                    render()
                }
            }

        leftFilterColumn?.apply {
            addView(filterButton("Weapons", InvTab.WEAPONS))
            addView(filterButton("Armor", InvTab.ARMOR))
            addView(filterButton("Consumables", InvTab.CONSUMABLES))
        }

        // Right: scrollable items
        val scroll = ScrollView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                0.7f
            )
        }

        rightPanel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(8, 8, 8, 16)
        }

        scroll.addView(rightPanel)
        container.addView(leftFilterColumn)
        container.addView(scroll)
        parent.addView(container)

        fillInventoryList()
    }

    private fun fillInventoryList() {
        val panel = rightPanel ?: return
        panel.removeAllViews()

        val header = when (invTab) {
            InvTab.WEAPONS -> "Weapons"
            InvTab.ARMOR -> "Armor"
            InvTab.CONSUMABLES -> "Consumables & Materials"
        }
        panel.addView(label(header, 16f, "#FFD700", true))

        val all = InventorySystem.getAllItems()

        val filtered = when (invTab) {
            InvTab.WEAPONS ->
                all.filter { it.first.type == InventorySystem.ItemType.WEAPON }
            InvTab.ARMOR ->
                all.filter { it.first.type == InventorySystem.ItemType.ARMOR }
            InvTab.CONSUMABLES ->
                all.filter {
                    it.first.type == InventorySystem.ItemType.CONSUMABLE ||
                            it.first.type == InventorySystem.ItemType.MATERIAL
                }
        }

        if (filtered.isEmpty()) {
            panel.addView(label("No items of this type.", 13f, "#C0C0C0", false))
            return
        }

        val equippedWeaponId = InventorySystem.getEquippedWeapon()?.id
        val equippedArmorId = InventorySystem.getEquippedArmor()?.id

        for ((item, count) in filtered) {
            val isEquipped = (item.id == equippedWeaponId || item.id == equippedArmorId)

            val line = buildString {
                append(item.name).append(" x$count")
                if (isEquipped) append("  [Equipped]")
                if (item.attack != 0 || item.defense != 0 || item.hp != 0 || item.luck != 0) {
                    append("  ")
                    if (item.attack != 0) append("ATK+${item.attack} ")
                    if (item.defense != 0) append("DEF+${item.defense} ")
                    if (item.hp != 0) append("HP+${item.hp} ")
                    if (item.luck != 0) append("Luck+${item.luck} ")
                }
            }.trim()

            val row = TextView(activity).apply {
                text = line
                textSize = 14f
                setTextColor(
                    if (isEquipped) Color.parseColor("#C0FFA8")
                    else Color.parseColor("#FFE27A")
                )
                setPadding(0, 8, 0, 4)
                isClickable = true
                isFocusable = true
            }

            // Click-to-equip for gear
            if (item.type == InventorySystem.ItemType.WEAPON ||
                item.type == InventorySystem.ItemType.ARMOR
            ) {
                row.setOnClickListener {
                    InventorySystem.equip(item.id)
                    fillInventoryList()
                }
            }

            panel.addView(row)

            if (item.description.isNotEmpty()) {
                val desc = TextView(activity).apply {
                    text = item.description
                    textSize = 11f
                    setTextColor(Color.parseColor("#9AD4FF"))
                    setPadding(8, 0, 0, 6)
                }
                panel.addView(desc)
            }
        }
    }

    // ---------- Helpers ----------

    private fun label(
        text: String,
        size: Float,
        colorHex: String,
        bold: Boolean
    ): TextView {
        return TextView(activity).apply {
            this.text = text
            textSize = size
            setTextColor(Color.parseColor(colorHex))
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }
}
