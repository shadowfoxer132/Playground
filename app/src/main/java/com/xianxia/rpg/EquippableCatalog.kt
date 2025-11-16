// File: EquippableCatalog.kt
// Purpose: Centralized item data definitions.
// Holds ALL item stats, rarities, sect exclusives, event drops, shop gear.
// InventorySystem + EconomySystem read from here so behavior code stays lean.

package com.xianxia.rpg

object EquippableCatalog {

    // Single source of truth for every item in the game.
    // Uses InventorySystem.Item / ItemType / Rarity to avoid API changes.

    val catalog: Map<String, InventorySystem.Item> = listOf(

        // ===== Core Materials & Consumables =====

        InventorySystem.Item(
            id = "qi_herb",
            name = "Qi Herb",
            type = InventorySystem.ItemType.CONSUMABLE,
            description = "A gentle herb that soothes meridians. Minor Qi & recovery when consumed.",
            basePrice = 8L,
            rarity = InventorySystem.Rarity.COMMON,
            hp = 10,
            luck = 1
        ),
        InventorySystem.Item(
            id = "spirit_wine",
            name = "Spirit Wine",
            type = InventorySystem.ItemType.CONSUMABLE,
            description = "A burning draught that stirs latent Qi. Brief surge in power.",
            basePrice = 18L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            hp = 15,
            attack = 5,
            luck = 2
        ),
        InventorySystem.Item(
            id = "beast_core_shard",
            name = "Beast Core Shard",
            type = InventorySystem.ItemType.MATERIAL,
            description = "Shard of a demonic core. Used for forging and sect offerings.",
            basePrice = 22L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            attack = 3,
            defense = 3,
            luck = 1
        ),
        InventorySystem.Item(
            id = "jade_talisman",
            name = "Jade Fortune Talisman",
            type = InventorySystem.ItemType.MATERIAL,
            description = "Etched jade that hums with faint destiny.",
            basePrice = 60L,
            rarity = InventorySystem.Rarity.RARE,
            hp = 25,
            luck = 5
        ),

        // ===== Starter Weapon & Armor =====

        InventorySystem.Item(
            id = "iron_edge",
            name = "Iron Edge Sword",
            type = InventorySystem.ItemType.WEAPON,
            description = "A reliable blade. Gives structure to novice sword forms.",
            basePrice = 40L,
            rarity = InventorySystem.Rarity.COMMON,
            attack = 20,
            defense = 3,
            hp = 20,
            luck = 1
        ),
        InventorySystem.Item(
            id = "stoneplate",
            name = "Stoneplate Armor",
            type = InventorySystem.ItemType.ARMOR,
            description = "Rough but steady. Lets you survive early mistakes.",
            basePrice = 40L,
            rarity = InventorySystem.Rarity.COMMON,
            defense = 22,
            hp = 80,
            luck = 0
        ),

        // ===== BASIC SHOP ROBES (5) =====

        InventorySystem.Item(
            id = "robe_wanderer",
            name = "Wanderer’s Cloth Robe",
            type = InventorySystem.ItemType.ARMOR,
            description = "Faded cloth worn by countless travelers. Better than bloodstained rags.",
            basePrice = 35L,
            rarity = InventorySystem.Rarity.COMMON,
            defense = 10,
            hp = 60,
            luck = 1
        ),
        InventorySystem.Item(
            id = "robe_moonweave",
            name = "Moonweave Novice Robe",
            type = InventorySystem.ItemType.ARMOR,
            description = "Soft silver weave that settles restless Qi.",
            basePrice = 65L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            defense = 18,
            hp = 120,
            luck = 2
        ),
        InventorySystem.Item(
            id = "robe_emberline",
            name = "Emberline Battle Robe",
            type = InventorySystem.ItemType.ARMOR,
            description = "Threaded with ember-silk, shrugs off glancing strikes.",
            basePrice = 120L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            defense = 32,
            hp = 220,
            luck = 2
        ),
        InventorySystem.Item(
            id = "robe_riverflow",
            name = "Riverflow Disciple Robe",
            type = InventorySystem.ItemType.ARMOR,
            description = "Its layers move like water, easing evasive steps.",
            basePrice = 180L,
            rarity = InventorySystem.Rarity.RARE,
            defense = 46,
            hp = 360,
            luck = 3
        ),
        InventorySystem.Item(
            id = "robe_obsidian_cloud",
            name = "Obsidian Cloud Robe",
            type = InventorySystem.ItemType.ARMOR,
            description = "Dark silk that swallows killing intent.",
            basePrice = 260L,
            rarity = InventorySystem.Rarity.RARE,
            defense = 64,
            hp = 520,
            luck = 4
        ),

        // ===== BASIC SHOP HELMS (5) =====
        // All ARMOR-type so they fit existing single armor slot.

        InventorySystem.Item(
            id = "helm_straw_hat",
            name = "Straw Hat of Focus",
            type = InventorySystem.ItemType.ARMOR,
            description = "Shades the eyes; wandering cultivators swear it sharpens intent.",
            basePrice = 30L,
            rarity = InventorySystem.Rarity.COMMON,
            defense = 6,
            hp = 30,
            luck = 1
        ),
        InventorySystem.Item(
            id = "helm_ironbrow",
            name = "Ironbrow Circlet",
            type = InventorySystem.ItemType.ARMOR,
            description = "A plain iron band guarding the brow from stray blows.",
            basePrice = 70L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            defense = 16,
            hp = 70,
            luck = 1
        ),
        InventorySystem.Item(
            id = "helm_cloudsteel",
            name = "Cloudsteel Headband",
            type = InventorySystem.ItemType.ARMOR,
            description = "Light metal that hums with faint Qi, easing perception.",
            basePrice = 110L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            defense = 24,
            hp = 120,
            luck = 2
        ),
        InventorySystem.Item(
            id = "helm_warded_circlet",
            name = "Warded Charm Circlet",
            type = InventorySystem.ItemType.ARMOR,
            description = "Inscribed charms tug lethal intent away.",
            basePrice = 180L,
            rarity = InventorySystem.Rarity.RARE,
            defense = 34,
            hp = 200,
            luck = 3
        ),
        InventorySystem.Item(
            id = "helm_dragon_crest",
            name = "Dragon Scale Crest",
            type = InventorySystem.ItemType.ARMOR,
            description = "A sliver of wyrm-scale bound to a diadem; quietly roars at danger.",
            basePrice = 260L,
            rarity = InventorySystem.Rarity.RARE,
            defense = 46,
            hp = 260,
            luck = 4
        ),

        // ===== Tier 2 Gear =====

        InventorySystem.Item(
            id = "serpent_fang_blade",
            name = "Serpent Fang Blade",
            type = InventorySystem.ItemType.WEAPON,
            description = "Curved edge that punishes hesitation.",
            basePrice = 120L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            attack = 55,
            defense = 6,
            hp = 40,
            luck = 3
        ),
        InventorySystem.Item(
            id = "verdant_bark_armor",
            name = "Verdant Bark Armor",
            type = InventorySystem.ItemType.ARMOR,
            description = "Living bark plates that slowly mend wounds.",
            basePrice = 110L,
            rarity = InventorySystem.Rarity.UNCOMMON,
            defense = 50,
            hp = 220,
            luck = 2
        ),

        // ===== Tier 3 Gear =====

        InventorySystem.Item(
            id = "skybreaker_saber",
            name = "Skybreaker Saber",
            type = InventorySystem.ItemType.WEAPON,
            description = "Cloudsteel edge tuned to explosive Qi bursts.",
            basePrice = 260L,
            rarity = InventorySystem.Rarity.RARE,
            attack = 120,
            defense = 10,
            hp = 80,
            luck = 4
        ),
        InventorySystem.Item(
            id = "spiritforged_mail",
            name = "Spiritforged Mail",
            type = InventorySystem.ItemType.ARMOR,
            description = "Inscriptions draw hostile force away from the heart.",
            basePrice = 240L,
            rarity = InventorySystem.Rarity.RARE,
            defense = 110,
            hp = 420,
            luck = 3
        ),

        // ===== Tier 4 Gear =====

        InventorySystem.Item(
            id = "crimson_spear_dawn",
            name = "Crimson Spear of Dawn",
            type = InventorySystem.ItemType.WEAPON,
            description = "Pierces shields of Qi, ideal for arena dominion.",
            basePrice = 480L,
            rarity = InventorySystem.Rarity.EPIC,
            attack = 210,
            defense = 18,
            hp = 140,
            luck = 6
        ),
        InventorySystem.Item(
            id = "phoenix_guard_armor",
            name = "Phoenix Guard Armor",
            type = InventorySystem.ItemType.ARMOR,
            description = "Radiates warmth; wounds knit faster under its glow.",
            basePrice = 450L,
            rarity = InventorySystem.Rarity.EPIC,
            defense = 190,
            hp = 900,
            luck = 5
        ),

        // ===== Tier 5 Gear =====

        InventorySystem.Item(
            id = "immortal_edge",
            name = "Immortal’s Edge",
            type = InventorySystem.ItemType.WEAPON,
            description = "A blade that answers only to those near ascension.",
            basePrice = 1200L,
            rarity = InventorySystem.Rarity.LEGENDARY,
            attack = 380,
            defense = 40,
            hp = 260,
            luck = 10
        ),
        InventorySystem.Item(
            id = "dragonbone_plate",
            name = "Dragonbone Plate",
            type = InventorySystem.ItemType.ARMOR,
            description = "Bone and scale of an ancient wyrm; unyielding aegis.",
            basePrice = 1100L,
            rarity = InventorySystem.Rarity.LEGENDARY,
            defense = 340,
            hp = 2600,
            luck = 8
        ),

        // ===== Sect Exclusives: Azure Peak Sword Sect =====

        InventorySystem.Item(
            id = "azure_sword_oath",
            name = "Azure Oath Longsword",
            type = InventorySystem.ItemType.WEAPON,
            description = "Forged in cold dawn winds. Favored by inner sword disciples.",
            basePrice = 520L,
            rarity = InventorySystem.Rarity.EPIC,
            sectId = "azure_sword",
            attack = 260,
            defense = 25,
            hp = 180,
            luck = 6
        ),
        InventorySystem.Item(
            id = "azure_skycloak",
            name = "Azure Skycloak",
            type = InventorySystem.ItemType.ARMOR,
            description = "A flowing mantle that sharpens focus and footwork.",
            basePrice = 480L,
            rarity = InventorySystem.Rarity.EPIC,
            sectId = "azure_sword",
            defense = 130,
            hp = 700,
            luck = 5
        ),

        // ===== Sect Exclusives: Verdant Cauldron Pavilion =====

        InventorySystem.Item(
            id = "verdant_cauldron_robe",
            name = "Verdant Cauldron Robe",
            type = InventorySystem.ItemType.ARMOR,
            description = "Wards toxins, nurtures vitality; alchemists’ treasured weave.",
            basePrice = 420L,
            rarity = InventorySystem.Rarity.RARE,
            sectId = "verdant_cauldron",
            defense = 90,
            hp = 520,
            luck = 6
        ),
        InventorySystem.Item(
            id = "verdant_spirit_spindle",
            name = "Verdant Spirit Spindle",
            type = InventorySystem.ItemType.WEAPON,
            description = "Slim focus rod; amplifies precise Qi control.",
            basePrice = 380L,
            rarity = InventorySystem.Rarity.RARE,
            sectId = "verdant_cauldron",
            attack = 140,
            defense = 15,
            hp = 120,
            luck = 8
        ),

        // ===== Sect Exclusives: Twilight Mirage Hall =====

        InventorySystem.Item(
            id = "twilight_silk_armor",
            name = "Twilight Veil Silks",
            type = InventorySystem.ItemType.ARMOR,
            description = "Illusory weave; misfortune slides from the wearer.",
            basePrice = 460L,
            rarity = InventorySystem.Rarity.EPIC,
            sectId = "twilight_mirage",
            defense = 100,
            hp = 480,
            luck = 15
        ),
        InventorySystem.Item(
            id = "twilight_mirror_blade",
            name = "Mirrorveil Dagger",
            type = InventorySystem.ItemType.WEAPON,
            description = "Strikes weak points foretold by flickers of fate.",
            basePrice = 420L,
            rarity = InventorySystem.Rarity.EPIC,
            sectId = "twilight_mirage",
            attack = 190,
            defense = 10,
            hp = 80,
            luck = 18
        ),

        // ===== Sect Exclusives: Ironheart Guardian Sect =====

        InventorySystem.Item(
            id = "ironheart_bulwark",
            name = "Ironheart Bulwark Plate",
            type = InventorySystem.ItemType.ARMOR,
            description = "Layered plates blessed to never yield.",
            basePrice = 500L,
            rarity = InventorySystem.Rarity.EPIC,
            sectId = "ironheart_guard",
            defense = 260,
            hp = 1800,
            luck = 3
        ),
        InventorySystem.Item(
            id = "ironheart_greatspear",
            name = "Ironheart Greatspear",
            type = InventorySystem.ItemType.WEAPON,
            description = "Massive spear that rewards unwavering resolve.",
            basePrice = 520L,
            rarity = InventorySystem.Rarity.EPIC,
            sectId = "ironheart_guard",
            attack = 260,
            defense = 30,
            hp = 260,
            luck = 4
        ),

        // ===== Event / Limited Drops =====

        InventorySystem.Item(
            id = "blood_moon_ring",
            name = "Blood Moon Ring",
            type = InventorySystem.ItemType.MATERIAL,
            description = "Forged during a scarlet eclipse; thirsts for combat.",
            basePrice = 800L,
            rarity = InventorySystem.Rarity.MYTHIC,
            eventTag = "blood_moon",
            attack = 80,
            defense = 40,
            hp = 400,
            luck = 10
        ),
        InventorySystem.Item(
            id = "festival_lantern_cloak",
            name = "Lanternlight Festival Cloak",
            type = InventorySystem.ItemType.ARMOR,
            description = "Threads shimmer with blessings of wandering spirits.",
            basePrice = 600L,
            rarity = InventorySystem.Rarity.LEGENDARY,
            eventTag = "lantern_festival",
            defense = 160,
            hp = 900,
            luck = 14
        ),
        InventorySystem.Item(
            id = "fallen_star_blade",
            name = "Fallen Star Blade",
            type = InventorySystem.ItemType.WEAPON,
            description = "Meteoric iron given form; each strike trails starlight.",
            basePrice = 1600L,
            rarity = InventorySystem.Rarity.RELIC,
            eventTag = "meteor_night",
            attack = 520,
            defense = 60,
            hp = 520,
            luck = 20
        )

    ).associateBy { it.id }

    fun getItem(id: String): InventorySystem.Item? = catalog[id]

    fun getAllItems(): Collection<InventorySystem.Item> = catalog.values
}
