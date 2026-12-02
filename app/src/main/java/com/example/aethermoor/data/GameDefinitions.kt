package com.example.aethermoor.data

import com.example.aethermoor.core.*

data class ItemDefinition(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val type: ItemType,
    val slot: ItemSlot,
    val rarity: Rarity,
    val levelReq: Int,
    val classes: List<String>,
    val weaponDamage: Float = 0f,
    val defense: Float = 0f,
    val str: Int = 0,
    val agi: Int = 0,
    val intStat: Int = 0,
    val vit: Int = 0,
    val spi: Int = 0,
    val maxHp: Int = 0,
    val maxMp: Int = 0,
    val critChance: Float = 0f,
    val critDamage: Float = 0f,
    val blockChance: Float = 0f,
    val dodgeChance: Float = 0f,
    val healHp: Int = 0,
    val healMp: Int = 0,
    val petExp: Int = 0,
    val sockets: Int = 0,
    val bind: BindType = BindType.FREE,
    val maxDurability: Int = 100,
    val sellPrice: Int = 10,
    val buyPrice: Int = 0,
    val setId: String? = null
) {
    fun displayName(lang: Language) = if (lang == Language.TR) nameTr else nameEn
}

data class ItemSetDefinition(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val bonus2Tr: String,
    val bonus2En: String,
    val bonus4Tr: String,
    val bonus4En: String,
    val bonus6Tr: String,
    val bonus6En: String
)

data class ItemInstance(
    val uid: String,
    val defId: String,
    val quantity: Int = 1,
    val enhanceLevel: Int = 0,
    val durability: Int = 100,
    val bound: Boolean = false,
    val extraAtk: Float = 0f,
    val extraDef: Float = 0f,
    val extraHp: Int = 0,
    val extraCrit: Float = 0f,
    val socketedGemIds: List<String> = emptyList(),
    val qualityTag: String = "NORMAL" // NORMAL, GOOD, MASTERWORK
)

data class SkillDefinition(
    val id: String,
    val heroClass: HeroClass,
    val slotIndex: Int,
    val unlockLevel: Int,
    val nameTr: String,
    val nameEn: String,
    val descTr: String,
    val descEn: String,
    val cooldown: Float,
    val cost: Float,
    val gain: Float,
    val range: Float,
    val aoeRadius: Float,
    val scale: Float,
    val statKind: String, // PHYS, MAG, BUFF, HEAL
    val effect: StatusEffectType,
    val effectDuration: Float,
    val colorHex: Long
) {
    fun displayName(lang: Language) = if (lang == Language.TR) nameTr else nameEn
    fun displayDesc(lang: Language) = if (lang == Language.TR) descTr else descEn
}

data class LootDropEntry(val itemId: String, val chance: Float)

data class MobDefinition(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val level: Int,
    val hp: Int,
    val physAtk: Float,
    val defense: Float,
    val aggressive: Boolean,
    val aggroRange: Float,
    val leashRange: Float,
    val attackRange: Float,
    val moveSpeed: Float,
    val xp: Int,
    val goldMin: Int,
    val goldMax: Int,
    val respawnSec: Float,
    val isBoss: Boolean,
    val colorHex: Long,
    val shape: String,
    val drops: List<LootDropEntry>
) {
    fun displayName(lang: Language) = if (lang == Language.TR) nameTr else nameEn
}

data class QuestDefinition(
    val id: String,
    val type: String, // MAIN, SIDE, DAILY, EXPLORE, FACTION
    val levelReq: Int,
    val zoneId: String,
    val giverNpcId: String,
    val titleTr: String,
    val titleEn: String,
    val descTr: String,
    val descEn: String,
    val objKind: String, // TALK, KILL, COLLECT, REACH, FISH, MINE, CRAFT
    val target: String,
    val requiredCount: Int,
    val xp: Int,
    val gold: Int,
    val diamonds: Int,
    val rewardItemId: String?
) {
    fun title(lang: Language) = if (lang == Language.TR) titleTr else titleEn
    fun desc(lang: Language) = if (lang == Language.TR) descTr else descEn
}

data class PetDefinition(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val rarity: Rarity,
    val factionStarter: String,
    val colorHex: Long,
    val recoveryBonus: Float,
    val goldBonus: Float,
    val xpBonus: Float,
    val atkBonus: Float,
    val defBonus: Float,
    val lootRadius: Float,
    val buyPrice: Int,
    val descTr: String,
    val descEn: String
) {
    fun displayName(lang: Language) = if (lang == Language.TR) nameTr else nameEn
    fun displayDesc(lang: Language) = if (lang == Language.TR) descTr else descEn
}

data class OwnedPet(
    val petId: String,
    val level: Int = 1,
    val exp: Int = 0,
    val active: Boolean = false
) {
    val evolutionStage: Int get() = when {
        level >= 14 -> 3
        level >= 7 -> 2
        else -> 1
    }
}

data class MountDefinition(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val rarity: Rarity,
    val canFly: Boolean,
    val speedBonus: Float,
    val flightStamina: Float,
    val colorHex: Long,
    val buyPrice: Int,
    val descTr: String,
    val descEn: String
) {
    fun displayName(lang: Language) = if (lang == Language.TR) nameTr else nameEn
    fun displayDesc(lang: Language) = if (lang == Language.TR) descTr else descEn
}

data class RecipeIngredient(val itemId: String, val qty: Int)

data class CraftRecipe(
    val id: String,
    val skill: LifeSkillType,
    val reqLevel: Int,
    val outputItemId: String,
    val outputQty: Int,
    val goldCost: Int,
    val xpGain: Int,
    val ingredients: List<RecipeIngredient>
)

data class ZoneNpcDef(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val role: String,
    val x: Float,
    val y: Float,
    val dialogTr: String,
    val dialogEn: String
) {
    fun displayName(lang: Language) = if (lang == Language.TR) nameTr else nameEn
    fun dialog(lang: Language) = if (lang == Language.TR) dialogTr else dialogEn
}

data class ZoneSpawnDef(val mobId: String, val x: Float, val y: Float, val count: Int, val radius: Float)
data class ZoneNodeDef(val id: String, val kind: String, val x: Float, val y: Float, val itemId: String)
data class ZonePortalDef(val id: String, val targetZone: String, val labelTr: String, val labelEn: String, val x: Float, val y: Float) {
    fun label(lang: Language) = if (lang == Language.TR) labelTr else labelEn
}

data class ZoneDefinition(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val levelRange: String,
    val faction: String,
    val isDungeon: Boolean,
    val flightAllowed: Boolean,
    val width: Float,
    val height: Float,
    val spawnX: Float,
    val spawnY: Float,
    val altarX: Float,
    val altarY: Float,
    val groundPrimary: Long,
    val groundSecondary: Long,
    val waterColor: Long,
    val ambientTint: Long,
    val npcs: List<ZoneNpcDef>,
    val spawns: List<ZoneSpawnDef>,
    val nodes: List<ZoneNodeDef>,
    val portals: List<ZonePortalDef>
) {
    fun displayName(lang: Language) = if (lang == Language.TR) nameTr else nameEn
}

data class GameCatalog(
    val items: Map<String, ItemDefinition>,
    val sets: Map<String, ItemSetDefinition>,
    val skills: Map<String, SkillDefinition>,
    val skillsByClass: Map<HeroClass, List<SkillDefinition>>,
    val mobs: Map<String, MobDefinition>,
    val quests: List<QuestDefinition>,
    val pets: Map<String, PetDefinition>,
    val mounts: Map<String, MountDefinition>,
    val recipes: List<CraftRecipe>,
    val zones: Map<String, ZoneDefinition>
)
