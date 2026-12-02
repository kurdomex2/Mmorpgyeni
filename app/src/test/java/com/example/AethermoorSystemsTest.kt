package com.example

import com.example.aethermoor.combat.CombatFormulas
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.aethermoor.items.ItemSystem
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class AethermoorSystemsTest {

    @Test
    fun xpCurve_matchesGddSection7_2() {
        assertEquals(100L, CombatFormulas.xpForNextLevel(1))
        assertEquals(6310L, CombatFormulas.xpForNextLevel(10))
        assertTrue(CombatFormulas.xpForNextLevel(20) in 21900L..22100L)
        assertTrue(CombatFormulas.xpForNextLevel(50) in 114000L..115000L)
    }

    @Test
    fun damageFormula_dodgeCancelsAllDamage() {
        val res = CombatFormulas.calculateDamage(
            attackPower = 500f,
            skillMultiplier = 2.0f,
            attackerLevel = 10,
            targetDefense = 0f,
            critChance = 0.50f,
            critDamageBonus = 1.0f,
            targetBlockChance = 0.40f,
            targetDodgeChance = 1.0f, // clamped to 0.30, use deterministic RNG
            rng = object : Random() {
                override fun nextBits(bitCount: Int): Int = 0
                override fun nextFloat(): Float = 0.01f // always < 0.30 dodge
            }
        )
        assertTrue(res.isDodged)
        assertEquals(0, res.finalDamage)
        assertFalse(res.isBlocked)
        assertFalse(res.isCritical)
    }

    @Test
    fun damageFormula_blockReducesDamageBy40Percent() {
        val noBlock = CombatFormulas.calculateDamage(
            attackPower = 200f,
            skillMultiplier = 1.0f,
            attackerLevel = 10,
            targetDefense = 100f,
            critChance = 0f,
            critDamageBonus = 0.5f,
            targetBlockChance = 0f,
            targetDodgeChance = 0f,
            rng = Random(42)
        )
        val withBlock = CombatFormulas.calculateDamage(
            attackPower = 200f,
            skillMultiplier = 1.0f,
            attackerLevel = 10,
            targetDefense = 100f,
            critChance = 0f,
            critDamageBonus = 0.5f,
            targetBlockChance = 0.40f,
            targetDodgeChance = 0f,
            rng = object : Random() {
                override fun nextBits(bitCount: Int): Int = 0
                override fun nextFloat(): Float = 0.1f // triggers block, no dodge (0%), no crit (0%)
            }
        )
        assertTrue(withBlock.isBlocked)
        assertTrue(withBlock.finalDamage < noBlock.finalDamage)
        val expectedRatio = withBlock.finalDamage.toFloat() / noBlock.finalDamage.toFloat()
        assertTrue("Block should reduce damage by ~40%, ratio=$expectedRatio", expectedRatio in 0.52f..0.68f)
    }

    @Test
    fun enhancementSystem_matchesGddTableAndPity() {
        assertEquals(1.0f, CombatFormulas.baseEnhanceChance(1), 0.001f)
        assertEquals(1.0f, CombatFormulas.baseEnhanceChance(3), 0.001f)
        assertEquals(0.80f, CombatFormulas.baseEnhanceChance(4), 0.001f)
        assertEquals(0.38f, CombatFormulas.baseEnhanceChance(7), 0.001f)
        assertEquals(0.14f, CombatFormulas.baseEnhanceChance(10), 0.001f)

        // +2% pity per fail
        assertEquals(0.44f, CombatFormulas.effectiveEnhanceChance(7, 3), 0.001f)

        // Protection talisman prevents downgrade on +7 fail
        val failProtected = ItemSystem.attemptEnhance(
            currentLevel = 6,
            currentPity = 0,
            useProtection = true,
            rng = object : Random() {
                override fun nextBits(bitCount: Int): Int = 0
                override fun nextFloat(): Float = 0.99f // guaranteed fail
            }
        )
        assertFalse(failProtected.success)
        assertTrue(failProtected.protectedByTalisman)
        assertFalse(failProtected.downgraded)
        assertEquals(6, failProtected.newLevel)
        assertEquals(1, failProtected.newPity)
    }

    @Test
    fun petBonusAlwaysActive_mountBonusOnlyWhenMounted() {
        val pet = PetDefinition("p1", "Kum Fennek", "Sand Fennec", Rarity.UNCOMMON, "SOLARI", 0xFFF5B041L, 6f, 0.03f, 0.02f, 10f, 5f, 7.5f, 0, "", "")
        val mount = MountDefinition("m1", "Grifon", "Griffin", Rarity.EPIC, true, 0.85f, 45f, 0xFF3CE5E0L, 0, "", "")
        val catalog = GameCatalog(
            items = emptyMap(), sets = emptyMap(), skills = emptyMap(), skillsByClass = emptyMap(),
            mobs = emptyMap(), quests = emptyList(), pets = mapOf("p1" to pet), mounts = mapOf("m1" to mount),
            recipes = emptyList(), zones = emptyMap()
        )
        val unmounted = CombatFormulas.calculateDerivedStats(
            HeroClass.VANGUARD, Race.ALDREN, 5, emptyMap(), listOf(OwnedPet("p1", 1, 0, active = true)), null, catalog
        )
        val mounted = CombatFormulas.calculateDerivedStats(
            HeroClass.VANGUARD, Race.ALDREN, 5, emptyMap(), listOf(OwnedPet("p1", 1, 0, active = true)), mount, catalog
        )
        assertEquals(5.0f, unmounted.moveSpeed, 0.01f)
        assertEquals(5.0f * 1.85f, mounted.moveSpeed, 0.01f)
        assertEquals(unmounted.physAtk, mounted.physAtk, 0.01f) // Pet ATK always active in both!
    }

    @Test
    fun auctionHouseRules_enforcesFeesTaxAndBlocksBop() {
        val bopItem = ItemDefinition("b1", "Relic", "Relic", ItemType.WEAPON, ItemSlot.MAIN_HAND, Rarity.EPIC, levelReq = 1, classes = listOf("ALL"), bind = BindType.BOP)
        val freeItem = ItemDefinition("f1", "Ore", "Ore", ItemType.MATERIAL, ItemSlot.NONE, Rarity.COMMON, levelReq = 1, classes = listOf("ALL"), bind = BindType.FREE)
        val boeItem = ItemDefinition("e1", "Sword", "Sword", ItemType.WEAPON, ItemSlot.MAIN_HAND, Rarity.RARE, levelReq = 1, classes = listOf("ALL"), bind = BindType.BOE)

        assertFalse(com.example.aethermoor.social.AuctionHouseRules.canListItem(bopItem, ItemInstance("u1", "b1", 1, bound = false)))
        assertTrue(com.example.aethermoor.social.AuctionHouseRules.canListItem(freeItem, ItemInstance("u2", "f1", 5, bound = false)))
        assertFalse(com.example.aethermoor.social.AuctionHouseRules.canListItem(boeItem, ItemInstance("u3", "e1", 1, bound = true)))

        assertEquals(20L, com.example.aethermoor.social.AuctionHouseRules.listingFee(1000L))
        assertEquals(950L, com.example.aethermoor.social.AuctionHouseRules.netProceedsAfterTax(1000L))
    }

    @Test
    fun guildPerks_pvpRules_andCameraBounds_matchGdd() {
        val maxGuild = com.example.aethermoor.social.GuildState(joined = true, name = "Aether", level = 15)
        assertEquals(0.10f, maxGuild.xpAndGoldBonusPct, 0.001f)
        assertEquals(0.08f, maxGuild.atkBonusPct, 0.001f)

        assertEquals(0.60f, com.example.aethermoor.social.PvPBalanceRules.DAMAGE_MULTIPLIER, 0.001f)
        assertEquals(0.70f, com.example.aethermoor.social.PvPBalanceRules.HEAL_MULTIPLIER, 0.001f)
        assertEquals(0.50f, com.example.aethermoor.social.PvPBalanceRules.CC_DURATION_MULTIPLIER, 0.001f)
        assertTrue(com.example.aethermoor.social.PvPBalanceRules.calculateEloDelta(true, 1000) > 0)
        assertTrue(com.example.aethermoor.social.PvPBalanceRules.calculateEloDelta(false, 1000) < 0)

        assertEquals(0.62f, com.example.aethermoor.social.CameraState(zoom = 0.1f).clampedZoom, 0.001f)
        assertEquals(1.85f, com.example.aethermoor.social.CameraState(zoom = 5.0f).clampedZoom, 0.001f)
    }
}
