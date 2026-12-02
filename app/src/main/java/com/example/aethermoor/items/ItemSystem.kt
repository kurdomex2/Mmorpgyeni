package com.example.aethermoor.items

import com.example.aethermoor.combat.CombatFormulas
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import java.util.UUID
import kotlin.random.Random

data class EnhanceOutcome(
    val success: Boolean,
    val downgraded: Boolean,
    val protectedByTalisman: Boolean,
    val newLevel: Int,
    val newPity: Int,
    val usedChance: Float
)

data class CraftOutcome(
    val item: ItemInstance,
    val quality: String // NORMAL, GOOD, MASTERWORK
)

object ItemSystem {

    fun rollEquipmentInstance(def: ItemDefinition, rng: Random = Random.Default): ItemInstance {
        val extraCount = def.rarity.extraStatCount
        var eAtk = 0f
        var eDef = 0f
        var eHp = 0
        var eCrit = 0f
        repeat(extraCount) {
            when (rng.nextInt(4)) {
                0 -> eAtk += (2 + def.levelReq * 0.8f)
                1 -> eDef += (2 + def.levelReq * 0.7f)
                2 -> eHp += (15 + def.levelReq * 6)
                else -> eCrit += 0.01f
            }
        }
        return ItemInstance(
            uid = UUID.randomUUID().toString(),
            defId = def.id,
            quantity = 1,
            enhanceLevel = 0,
            durability = def.maxDurability,
            bound = def.bind == BindType.BOP,
            extraAtk = eAtk,
            extraDef = eDef,
            extraHp = eHp,
            extraCrit = eCrit
        )
    }

    fun addItemToInventory(
        inventory: List<ItemInstance>,
        def: ItemDefinition,
        qty: Int = 1,
        maxSlots: Int = 40
    ): List<ItemInstance> {
        val mutable = inventory.toMutableList()
        val stackable = def.type == ItemType.CONSUMABLE || def.type == ItemType.MATERIAL || def.type == ItemType.GEM
        if (stackable) {
            val idx = mutable.indexOfFirst { it.defId == def.id && it.quantity < 999 }
            if (idx >= 0) {
                val cur = mutable[idx]
                mutable[idx] = cur.copy(quantity = (cur.quantity + qty).coerceAtMost(999))
                return mutable
            }
        }
        if (mutable.size < maxSlots) {
            if (stackable) {
                mutable.add(ItemInstance(UUID.randomUUID().toString(), def.id, quantity = qty, durability = 0))
            } else {
                repeat(qty) {
                    if (mutable.size < maxSlots) mutable.add(rollEquipmentInstance(def))
                }
            }
        }
        return mutable
    }

    fun consumeItemCount(inventory: List<ItemInstance>, defId: String, qty: Int): List<ItemInstance>? {
        val total = inventory.filter { it.defId == defId }.sumOf { it.quantity }
        if (total < qty) return null
        var remaining = qty
        val result = mutableListOf<ItemInstance>()
        for (item in inventory) {
            if (item.defId == defId && remaining > 0) {
                if (item.quantity > remaining) {
                    result.add(item.copy(quantity = item.quantity - remaining))
                    remaining = 0
                } else {
                    remaining -= item.quantity
                }
            } else {
                result.add(item)
            }
        }
        return result
    }

    /** GDD 8.3 Enhancement with transparent probability, +2% pity per fail, and Protection Talisman */
    fun attemptEnhance(
        currentLevel: Int,
        currentPity: Int,
        useProtection: Boolean,
        rng: Random = Random.Default
    ): EnhanceOutcome {
        val target = (currentLevel + 1).coerceAtMost(10)
        val chance = CombatFormulas.effectiveEnhanceChance(target, currentPity)
        val success = rng.nextFloat() < chance
        return if (success) {
            EnhanceOutcome(
                success = true,
                downgraded = false,
                protectedByTalisman = false,
                newLevel = target,
                newPity = 0,
                usedChance = chance
            )
        } else {
            val canDowngrade = target >= 7
            val downgraded = canDowngrade && !useProtection
            EnhanceOutcome(
                success = false,
                downgraded = downgraded,
                protectedByTalisman = canDowngrade && useProtection,
                newLevel = if (downgraded) (currentLevel - 1).coerceAtLeast(0) else currentLevel,
                newPity = currentPity + 1,
                usedChance = chance
            )
        }
    }

    /** GDD 11 Crafting: No failure — 70% Normal, 25% Good, 5% Masterwork */
    fun craftRecipe(def: ItemDefinition, qty: Int, rng: Random = Random.Default): CraftOutcome {
        val roll = rng.nextFloat()
        val quality = when {
            roll < 0.05f -> "MASTERWORK"
            roll < 0.30f -> "GOOD"
            else -> "NORMAL"
        }
        val base = if (def.slot != ItemSlot.NONE) {
            rollEquipmentInstance(def, rng).copy(qualityTag = quality)
        } else {
            ItemInstance(UUID.randomUUID().toString(), def.id, quantity = qty, durability = 0, qualityTag = quality)
        }
        return CraftOutcome(base, quality)
    }

    fun calculateRepairCost(equipment: Map<ItemSlot, ItemInstance>, catalog: GameCatalog): Int {
        var missing = 0
        equipment.values.forEach { inst ->
            val maxDur = catalog.items[inst.defId]?.maxDurability ?: 100
            if (maxDur > 0 && inst.durability < maxDur) {
                missing += (maxDur - inst.durability)
            }
        }
        return missing * 2
    }
}
