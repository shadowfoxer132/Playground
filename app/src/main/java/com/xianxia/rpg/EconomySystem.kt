// File: EconomySystem.kt
// Purpose:
//  - Manage Spirit Stones with persistence
//  - Handle buys/sells via InventorySystem
//  - Provide basic shop stock (robes/helms) with clickable BUY support
//  - Remain backward compatible with existing trade(itemName, buy) calls
//  - Expose buyShopItemByIndex() used by MainScreen BUY spans

package com.xianxia.rpg

import android.content.Context

object EconomySystem {

    // ---------- Persistence ----------

    private const val PREF_NAME = "xianxia_economy"
    private const val KEY_STONES = "spirit_stones"

    private var initialized = false

    var spiritStones: Long = 0L
        private set

    fun load(context: Context) {
        if (initialized) return
        initialized = true
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        spiritStones = prefs.getLong(KEY_STONES, 0L).coerceAtLeast(0L)
    }

    fun save(context: Context) {
        if (!initialized) return
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_STONES, spiritStones.coerceAtLeast(0L))
            .apply()
    }

    // ---------- Core stone ops ----------

    fun addStones(amount: Long) {
        if (amount == 0L) return
        val next = spiritStones + amount
        spiritStones = if (next < 0L) 0L else next

        // Mission tracking: only count positive gain
        if (amount > 0L) {
            SectMissions.updateProgress(stonesDelta = amount)
        }
    }

    fun spendStones(amount: Long): Boolean {
        if (amount <= 0L) return true
        if (spiritStones >= amount) {
            spiritStones -= amount

            // Mission tracking: spending as negative delta
            SectMissions.updateProgress(stonesDelta = -amount)

            return true
        }
        return false
    }

    fun canAfford(amount: Long): Boolean = spiritStones >= amount

    fun getWealthString(): String =
        "Spirit Stones: $spiritStones"

    // Full-wipe helper used by MainActivity debug reset
    fun resetAll() {
        spiritStones = 0L
        initialized = false
    }

    // ---------- Catalog helpers ----------

    // Name → itemId mapping used for generic trade() and legacy flows.
    private val nameToItemId: Map<String, String> = mapOf(
        // Core items
        "Qi Herb" to "qi_herb",
        "Spirit Wine" to "spirit_wine",
        "Beast Core Shard" to "beast_core_shard",
        "Iron Edge Sword" to "iron_edge",
        "Stoneplate Armor" to "stoneplate",
        "Jade Fortune Talisman" to "jade_talisman",

        // Shop robes
        "Wanderer’s Cloth Robe" to "robe_wanderer",
        "Moonweave Novice Robe" to "robe_moonweave",
        "Emberline Battle Robe" to "robe_emberline",
        "Riverflow Disciple Robe" to "robe_riverflow",
        "Obsidian Cloud Robe" to "robe_obsidian_cloud",

        // Shop helms
        "Straw Hat of Focus" to "helm_straw_hat",
        "Ironbrow Circlet" to "helm_ironbrow",
        "Cloudsteel Headband" to "helm_cloudsteel",
        "Warded Charm Circlet" to "helm_warded_circlet",
        "Dragon Scale Crest" to "helm_dragon_crest"
    )

    private fun getBasePrice(item: InventorySystem.Item): Long {
        return item.basePrice.coerceAtLeast(1L)
    }

    // Buy price scales slightly with Trade/Luck; always >= 1
    private fun getBuyPrice(item: InventorySystem.Item): Long {
        val base = getBasePrice(item)
        val stats = StatSystem.getStats()
        val trade = stats.trade
        val luck = stats.luck

        val discount = (trade.toDouble() / 300.0) + (luck.toDouble() / 800.0)
        val modifier = 1.0 - discount.coerceAtMost(0.45)
        val price = (base * modifier).toLong()
        return price.coerceAtLeast(1L)
    }

    // Sell price is a fraction of base; improved slightly by Trade
    private fun getSellPrice(item: InventorySystem.Item): Long {
        val base = getBasePrice(item)
        val stats = StatSystem.getStats()
        val trade = stats.trade

        val bonus = (trade.toDouble() / 400.0)
        val modifier = (0.55 + bonus).coerceAtMost(0.95)
        val price = (base * modifier).toLong()
        return price.coerceAtLeast(1L)
    }

    // ---------- Generic trade API (existing callers use this) ----------

    fun trade(itemName: String, buy: Boolean): String {
        val itemId = nameToItemId[itemName]
            ?: return "No one here trades in $itemName."

        val item = InventorySystem.getItem(itemId)
            ?: return "$itemName is not available."

        return if (buy) {
            buyItem(item)
        } else {
            sellItem(item)
        }
    }

    private fun buyItem(item: InventorySystem.Item): String {
        val price = getBuyPrice(item)
        if (!canAfford(price)) {
            return "You lack the Spirit Stones. Cost: $price."
        }
        if (!spendStones(price)) {
            return "The deal falters; your pouch is too light."
        }

        InventorySystem.addItem(item.id, 1)
        return "You purchase ${item.name} for $price Spirit Stones.\n" +
                "It settles into your Inner Inventory."
    }

    private fun sellItem(item: InventorySystem.Item): String {
        if (!InventorySystem.hasItem(item.id, 1)) {
            return "You have no ${item.name} to sell."
        }
        val price = getSellPrice(item)
        if (!InventorySystem.removeItem(item.id, 1)) {
            return "The trade slips away; your satchel comes up empty."
        }
        addStones(price)
        return "You sell ${item.name} for $price Spirit Stones."
    }

    // ---------- SHOP (Robes + Helms) ----------

    // Order here MUST match MainScreen BUY indices.
    private val shopItemIds = listOf(
        "robe_wanderer",
        "robe_moonweave",
        "robe_emberline",
        "robe_riverflow",
        "robe_obsidian_cloud",
        "helm_straw_hat",
        "helm_ironbrow",
        "helm_cloudsteel",
        "helm_warded_circlet",
        "helm_dragon_crest"
    )

    fun getShopStockString(): String {
        val sb = StringBuilder()
        sb.append("The shopkeeper unveils neatly folded robes and helms:\n\n")

        for (id in shopItemIds) {
            val item = InventorySystem.getItem(id) ?: continue
            val price = getBuyPrice(item)

            sb.append("• ${item.name}  -  $price Stones  [")

            val parts = mutableListOf<String>()
            if (item.hp != 0) parts.add("HP+${item.hp}")
            if (item.defense != 0) parts.add("DEF+${item.defense}")
            if (item.attack != 0) parts.add("ATK+${item.attack}")
            if (item.luck != 0) parts.add("Luck+${item.luck}")
            sb.append(parts.joinToString(" "))

            sb.append("]\n")
            sb.append("   BUY\n\n")
        }

        sb.append("Choose by tapping BUY beneath a robe or helm.")
        return sb.toString().trimEnd()
    }

    /**
     * Helper for MainScreen clickable BUY spans.
     * Maps the Nth BUY in getShopStockString() → concrete item purchase.
     */
    fun buyShopItemByIndex(index: Int): String {
        if (index !in shopItemIds.indices) {
            return "The stall has no such item."
        }

        val id = shopItemIds[index]
        val item = InventorySystem.getItem(id)
            ?: return "The chosen item flickers and vanishes. (Missing data)"

        val price = getBuyPrice(item)
        if (!canAfford(price)) {
            return "Your pouch is too light for ${item.name}. Cost: $price Stones."
        }
        if (!spendStones(price)) {
            return "The coin-counter shakes his head; the numbers do not favor you."
        }

        InventorySystem.addItem(id, 1)

        return "You acquire ${item.name} for $price Spirit Stones.\n" +
                "The fabric hums faintly as it joins your Inner Inventory."
    }
}
