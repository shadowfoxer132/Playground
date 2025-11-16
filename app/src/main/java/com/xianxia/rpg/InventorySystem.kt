// File: InventorySystem.kt
// Purpose: Unified items, bag, and equipment for all systems.
// Item data itself is defined in EquippableCatalog to keep this lean.

package com.xianxia.rpg

import android.content.Context

object InventorySystem {

    // ---------- Core Types (unchanged public API) ----------

    enum class ItemType { WEAPON, ARMOR, CONSUMABLE, MATERIAL }

    enum class Rarity { COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC, RELIC }

    data class Item(
        val id: String,
        val name: String,
        val type: ItemType,
        val description: String = "",
        val basePrice: Long = 0L,
        val rarity: Rarity = Rarity.COMMON,
        val sectId: String? = null,
        val eventTag: String? = null,
        val hp: Int = 0,
        val attack: Int = 0,
        val defense: Int = 0,
        val luck: Int = 0
    )

    // ---------- Persistence Keys ----------

    private const val PREF_NAME = "xianxia_inventory"
    private const val KEY_BAG = "bag"
    private const val KEY_WEAPON = "equip_weapon"
    private const val KEY_ARMOR = "equip_armor"

    private var initialized = false

    // Bag: itemId -> count
    private val bag: MutableMap<String, Int> = mutableMapOf()
    private var equippedWeaponId: String? = null
    private var equippedArmorId: String? = null

    // ---------- Catalog ----------
    // Single-line change: all item data now lives in EquippableCatalog.

    private val catalog: Map<String, Item> = EquippableCatalog.catalog

    // ---------- Catalog Access ----------

    fun getItem(id: String): Item? = catalog[id]

    fun getAllCatalogItems(): Collection<Item> = catalog.values

    // ---------- Initialization / Persistence ----------

    fun load(context: Context) {
        if (initialized) return
        initialized = true

        bag.clear()
        equippedWeaponId = null
        equippedArmorId = null

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val bagEncoded = prefs.getString(KEY_BAG, null)
        if (!bagEncoded.isNullOrEmpty()) {
            val entries = bagEncoded.split(";")
            for (entry in entries) {
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val id = parts[0]
                    val count = parts[1].toIntOrNull() ?: continue
                    if (catalog.containsKey(id) && count > 0) {
                        bag[id] = count
                    }
                }
            }
        }

        val w = prefs.getString(KEY_WEAPON, null)
        if (w != null && catalog.containsKey(w)) {
            equippedWeaponId = w
        }

        val a = prefs.getString(KEY_ARMOR, null)
        if (a != null && catalog.containsKey(a)) {
            equippedArmorId = a
        }
    }

    fun save(context: Context) {
        if (!initialized) return
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        val bagEncoded = bag.entries
            .filter { it.value > 0 }
            .joinToString(";") { "${it.key}:${it.value}" }

        prefs.edit()
            .putString(KEY_BAG, bagEncoded)
            .putString(KEY_WEAPON, equippedWeaponId)
            .putString(KEY_ARMOR, equippedArmorId)
            .apply()
    }

    // ---------- Bag Operations ----------

    fun addItem(id: String, amount: Int = 1) {
        if (amount <= 0) return
        if (!catalog.containsKey(id)) return
        bag[id] = (bag[id] ?: 0) + amount
    }

    fun addItem(item: Item, amount: Int = 1) {
        addItem(item.id, amount)
    }

    fun hasItem(id: String, amount: Int = 1): Boolean {
        if (amount <= 0) return true
        return (bag[id] ?: 0) >= amount
    }

    fun removeItem(id: String, amount: Int = 1): Boolean {
        if (amount <= 0) return true
        val current = bag[id] ?: return false
        if (current < amount) return false
        val left = current - amount
        if (left > 0) bag[id] = left else bag.remove(id)
        return true
    }

    fun getAllItems(): List<Pair<Item, Int>> {
        return bag.mapNotNull { (id, count) ->
            val item = catalog[id]
            if (item != null && count > 0) item to count else null
        }
    }

    fun getItemsByType(type: ItemType): List<Item> {
        return getAllItems()
            .filter { it.first.type == type }
            .flatMap { (item, count) -> List(count) { item } }
    }

    // ---------- Equipment ----------

    fun equip(itemId: String): String {
        val item = catalog[itemId] ?: return "That item does not exist."
        if (!hasItem(itemId, 1)) return "You do not possess ${item.name}."

        return when (item.type) {
            ItemType.WEAPON -> {
                equippedWeaponId = itemId
                "Equipped ${item.name} as weapon."
            }
            ItemType.ARMOR -> {
                equippedArmorId = itemId
                "Equipped ${item.name} as armor."
            }
            else -> "You cannot equip ${item.name}."
        }
    }

    fun getEquippedWeapon(): Item? =
        equippedWeaponId?.let { catalog[it] }

    fun getEquippedArmor(): Item? =
        equippedArmorId?.let { catalog[it] }

    fun getEquipmentSummary(): String {
        val weapon = getEquippedWeapon()?.name ?: "None"
        val armor = getEquippedArmor()?.name ?: "None"
        return "Weapon: $weapon\nArmor: $armor"
    }

    // ---------- Reset (for debug/full wipe) ----------

    fun resetAll() {
        bag.clear()
        equippedWeaponId = null
        equippedArmorId = null
        initialized = false
    }
}
