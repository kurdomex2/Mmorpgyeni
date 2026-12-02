package com.example.aethermoor.combat

import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

data class DamageResult(
    val finalDamage: Int,
    val isDodged: Boolean,
    val isBlocked: Boolean,
    val isCritical: Boolean
)

/**
 * Pure deterministic/injectable-RNG GDD combat, stat, XP, and enhancement formulas.
 * Matches AETHERMOOR_GDD.md Sections 5.2, 6.2, 7.2, 7.3, 8.3, 9.1, and 9.2.
 */
object CombatFormulas {

    fun calculateBaseStats(heroClass: HeroClass, level: Int): Stats {
        val lv = level.coerceAtLeast(1)
        return Stats(
            str = 5 + heroClass.strPerLv * lv,
            agi = 5 + heroClass.agiPerLv * lv,
            intStat = 5 + heroClass.intPerLv * lv,
            vit = 5 + heroClass.vitPerLv * lv,
            spi = 5 + heroClass.spiPerLv * lv
        )
    }

    /**
     * Enforces GDD 9.1 & 9.2 strictly:
     * - Active Pet bonuses ALWAYS apply.
     * - Mount speed bonus applies ONLY when mountedMount != null.
     * - Equipment at 0 durability provides NO stats (GDD 8.6).
     * - Title bonus capped at 3% (GDD 7.5).
     */
    fun calculateDerivedStats(
        heroClass: HeroClass,
        race: Race,
        level: Int,
        equipment: Map<ItemSlot, ItemInstance>,
        activePets: List<OwnedPet>,
        mountedMount: MountDefinition?,
        catalog: GameCatalog,
        titleBonusPct: Float = 0f,
        hasAtkUpBuff: Boolean = false,
        guildAtkBonusPct: Float = 0f,
        guildXpGoldBonusPct: Float = 0f
    ): DerivedStats {
        val base = calculateBaseStats(heroClass, level)
        var str = base.str
        var agi = base.agi
        var intStat = base.intStat
        var vit = base.vit
        var spi = base.spi

        var weaponDmg = 10f
        var equipArmor = 0f
        var equipMagicRes = 0f
        var equipHp = 0
        var equipMp = 0
        var equipCrit = 0f
        var equipCritDmg = 0f
        var equipBlock = 0f
        var equipDodge = 0f
        val setCounts = mutableMapOf<String, Int>()

        equipment.values.forEach { inst ->
            val def = catalog.items[inst.defId] ?: return@forEach
            if (def.maxDurability > 0 && inst.durability <= 0) return@forEach // GDD 8.6: 0 durability gives no stats
            val enhMult = 1f + inst.enhanceLevel * 0.10f // GDD 8.3: +10% per enhance level
            val qualityMult = when (inst.qualityTag) {
                "MASTERWORK" -> 1.15f
                "GOOD" -> 1.07f
                else -> 1.0f
            }
            val totalMult = enhMult * qualityMult

            str += (def.str * totalMult).roundToInt()
            agi += (def.agi * totalMult).roundToInt()
            intStat += (def.intStat * totalMult).roundToInt()
            vit += (def.vit * totalMult).roundToInt()
            spi += (def.spi * totalMult).roundToInt()
            weaponDmg += (def.weaponDamage * totalMult) + inst.extraAtk
            equipArmor += (def.defense * totalMult) + inst.extraDef
            equipHp += (def.maxHp * totalMult).roundToInt() + inst.extraHp
            equipMp += (def.maxMp * totalMult).roundToInt()
            equipCrit += def.critChance + inst.extraCrit
            equipCritDmg += def.critDamage
            equipBlock += def.blockChance
            equipDodge += def.dodgeChance

            inst.socketedGemIds.forEach { gemId ->
                val g = catalog.items[gemId] ?: return@forEach
                weaponDmg += g.weaponDamage
                equipArmor += g.defense
                equipHp += g.maxHp
                equipCrit += g.critChance
            }

            def.setId?.let { setCounts[it] = (setCounts[it] ?: 0) + 1 }
        }

        // Active Pet bonuses (ALWAYS ACTIVE per GDD 9.1)
        var petAtk = 0f
        var petDef = 0f
        var petRecovery = 0f
        var petXp = 0f
        var petGold = 0f
        activePets.filter { it.active }.forEach { owned ->
            val pDef = catalog.pets[owned.petId] ?: return@forEach
            val lvMult = 1f + (owned.level - 1) * 0.08f
            petAtk += pDef.atkBonus * lvMult
            petDef += pDef.defBonus * lvMult
            petRecovery += pDef.recoveryBonus * lvMult
            petXp += pDef.xpBonus * lvMult
            petGold += pDef.goldBonus * lvMult
        }

        // Set Bonuses (GDD 8.5)
        var defSetMult = 1f
        var hpSetMult = 1f
        var atkSetMult = 1f
        var cdr = 0f
        val aurelisCount = setCounts["set_aurelis_guard"] ?: 0
        if (aurelisCount >= 2) defSetMult += 0.05f
        if (aurelisCount >= 4) hpSetMult += 0.08f
        if (aurelisCount >= 6) cdr += 0.05f

        val sovCount = setCounts["set_aether_sovereign"] ?: 0
        if (sovCount >= 2) atkSetMult += 0.08f
        if (sovCount >= 4) equipCrit += 0.06f
        if (sovCount >= 6) equipCritDmg += 0.15f

        val clampedTitleBonus = titleBonusPct.coerceIn(0f, 0.03f)
        val clampedGuildAtk = guildAtkBonusPct.coerceIn(0f, 0.08f)
        val clampedGuildXpGold = guildXpGoldBonusPct.coerceIn(0f, 0.10f)
        val buffAtkMult = if (hasAtkUpBuff) 1.15f else 1.0f

        // Exact GDD 5.2 Formulas
        val rawMaxHp = (120 + level * 35 + vit * 10 + equipHp) * (1f + race.hpBonus) * hpSetMult * (1f + clampedTitleBonus)
        val maxMp = 60 + level * 10 + spi * 6 + equipMp
        val physAtk = (str * 2.0f + agi * 0.5f + weaponDmg + petAtk) * atkSetMult * buffAtkMult * (1f + clampedTitleBonus + clampedGuildAtk)
        val magAtk = (intStat * 2.2f + spi * 0.3f + weaponDmg + petAtk) * atkSetMult * buffAtkMult * (1f + clampedTitleBonus + clampedGuildAtk)
        val defense = (equipArmor + vit * 0.8f + petDef) * defSetMult
        val magicResist = equipMagicRes + spi * 0.5f

        val critChance = (0.05f + agi * 0.0005f + race.critBonus + equipCrit).coerceAtMost(0.50f)
        val critDamage = (0.50f + equipCritDmg).coerceAtMost(1.50f)
        val blockChance = (0.05f + heroClass.classBlockBonus + race.blockBonus + equipBlock).coerceAtMost(0.40f)
        val dodgeChance = (0.02f + agi * 0.0003f + equipDodge).coerceAtMost(0.30f)

        // Mount bonus ONLY when mounted (GDD 9.2)
        val mountMult = if (mountedMount != null) (1f + mountedMount.speedBonus) else 1f
        val moveSpeed = 5.0f * (1f + race.speedBonus) * mountMult

        val gearScore = (physAtk.coerceAtLeast(magAtk) * 2f + defense * 1.6f + rawMaxHp * 0.12f + critChance * 300f + blockChance * 200f).roundToInt()

        return DerivedStats(
            maxHp = rawMaxHp.roundToInt(),
            maxMp = maxMp,
            physAtk = physAtk,
            magAtk = magAtk,
            defense = defense,
            magicResist = magicResist,
            critChance = critChance,
            critDamage = critDamage,
            blockChance = blockChance,
            dodgeChance = dodgeChance,
            moveSpeed = moveSpeed,
            recoveryPerSec = 4f + spi * 0.35f + petRecovery,
            xpBonus = race.xpBonus + petXp + clampedGuildXpGold,
            goldBonus = petGold + clampedGuildXpGold,
            cooldownReduction = cdr,
            gearScore = gearScore
        )
    }

    /**
     * Exact GDD 6.2 Damage Formula:
     * Azaltma = Savunma / (Savunma + 50*saldıranSeviye + 400)
     * Ham = SaldırıGücü * SkillÇarpanı
     * Hasar = Ham * (1 - Azaltma) * rand(0.95..1.05)
     * Priority: Dodge -> Block (0.60x) -> Crit (1.5 + critDmgBonus)
     */
    fun calculateDamage(
        attackPower: Float,
        skillMultiplier: Float,
        attackerLevel: Int,
        targetDefense: Float,
        critChance: Float,
        critDamageBonus: Float,
        targetBlockChance: Float,
        targetDodgeChance: Float,
        targetHasShield: Boolean = false,
        rng: Random = Random.Default
    ): DamageResult {
        // 1. Dodge check (cancels block & crit)
        if (rng.nextFloat() < targetDodgeChance.coerceIn(0f, 0.30f)) {
            return DamageResult(0, isDodged = true, isBlocked = false, isCritical = false)
        }

        val reduction = targetDefense / (targetDefense + 50f * attackerLevel.coerceAtLeast(1) + 400f)
        val variance = 0.95f + rng.nextFloat() * 0.10f
        var dmg = attackPower * skillMultiplier * (1f - reduction) * variance

        val isCrit = rng.nextFloat() < critChance.coerceIn(0f, 0.50f)
        if (isCrit) {
            dmg *= (1.5f + critDamageBonus.coerceIn(0f, 1.50f))
        }

        val isBlock = rng.nextFloat() < targetBlockChance.coerceIn(0f, 0.40f)
        if (isBlock) {
            dmg *= 0.60f // GDD 5.3 & 6.2: Block reduces damage (including crit) by 40%
        }

        if (targetHasShield) {
            dmg *= 0.50f
        }

        return DamageResult(
            finalDamage = dmg.roundToInt().coerceAtLeast(1),
            isDodged = false,
            isBlocked = isBlock,
            isCritical = isCrit
        )
    }

    /** Exact GDD 7.2 XP Curve: round(100 * L^1.8) */
    fun xpForNextLevel(level: Int): Long {
        val l = level.coerceIn(1, 60)
        return (100.0 * l.toDouble().pow(1.8)).roundToLong()
    }

    /** Exact GDD 7.3 Level Difference XP Multiplier */
    fun xpLevelDiffMultiplier(playerLevel: Int, mobLevel: Int): Float {
        val diff = mobLevel - playerLevel
        return when {
            diff <= -5 -> 0.10f
            diff >= 5 -> 1.30f
            else -> (1.0f + diff * 0.06f).coerceIn(0.10f, 1.30f)
        }
    }

    /** Exact GDD 8.3 Base Enhancement Success Chance */
    fun baseEnhanceChance(targetLevel: Int): Float = when (targetLevel) {
        1, 2, 3 -> 1.00f
        4 -> 0.80f
        5 -> 0.65f
        6 -> 0.50f
        7 -> 0.38f
        8 -> 0.28f
        9 -> 0.20f
        10 -> 0.14f
        else -> 0f
    }

    /** Effective Enhancement Chance with GDD 8.3 Pity (+2% per consecutive fail) */
    fun effectiveEnhanceChance(targetLevel: Int, consecutiveFails: Int): Float {
        val base = baseEnhanceChance(targetLevel)
        if (base <= 0f) return 0f
        return (base + consecutiveFails.coerceAtLeast(0) * 0.02f).coerceAtMost(1.0f)
    }

    fun enhanceGoldCost(targetLevel: Int): Int = 120 * targetLevel * targetLevel
}
