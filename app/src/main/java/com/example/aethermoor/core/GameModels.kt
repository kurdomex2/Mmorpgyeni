package com.example.aethermoor.core

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare
import com.example.ui.theme.RarityUncommon

enum class Language { TR, EN }

enum class Faction(val nameTr: String, val nameEn: String, val capitalTr: String, val capitalEn: String) {
    SOLARI("Güneş Birliği", "Solari Union", "Aurelis", "Aurelis"),
    LUNARI("Ay Sözleşmesi", "Lunari Pact", "Noctwyn", "Noctwyn")
}

enum class Race(
    val nameTr: String,
    val nameEn: String,
    val bonusTr: String,
    val bonusEn: String,
    val xpBonus: Float = 0f,
    val speedBonus: Float = 0f,
    val critBonus: Float = 0f,
    val hpBonus: Float = 0f,
    val blockBonus: Float = 0f
) {
    ALDREN("Aldren", "Aldren", "+%3 XP Kazancı", "+3% XP Gain", xpBonus = 0.03f),
    FENN("Fenn", "Fenn", "+%2 Hız, +%2 Kritik", "+2% Speed, +2% Crit", speedBonus = 0.02f, critBonus = 0.02f),
    GORRIM("Gorrim", "Gorrim", "+%4 Maks Can, +%1 Blok", "+4% Max HP, +1% Block", hpBonus = 0.04f, blockBonus = 0.01f)
}

enum class ResourceType(val nameTr: String, val nameEn: String) {
    FURY("Öfke", "Fury"),
    BASTION("Kale", "Bastion"),
    FOCUS("Odak", "Focus"),
    COMBO("Kombo", "Combo"),
    MANA("Mana", "Mana")
}

enum class HeroClass(
    val nameTr: String,
    val nameEn: String,
    val roleTr: String,
    val roleEn: String,
    val loreTr: String,
    val loreEn: String,
    val weaponTr: String,
    val weaponEn: String,
    val resourceType: ResourceType,
    val isRanged: Boolean,
    val isMagic: Boolean,
    val baseAttackRange: Float,
    val strPerLv: Int,
    val agiPerLv: Int,
    val intPerLv: Int,
    val vitPerLv: Int,
    val spiPerLv: Int,
    val classBlockBonus: Float = 0f,
    val starterWeaponId: String
) {
    VANGUARD(
        "Vanguard", "Vanguard", "Hasar / Tank", "Bruiser / Tank",
        "Öfkesini kılıcına aktaran korkusuz ön saflar savaşçısı. Çift el kesikleriyle düşman saflarını yarar.",
        "Fearless frontline warrior who channels Fury into devastating blade strikes and war cries.",
        "Büyük Kılıç", "Greatsword",
        ResourceType.FURY, false, false, 3.2f, 3, 1, 0, 2, 0, 0.03f, "wpn_vanguard_t1"
    ),
    WARDEN(
        "Warden", "Warden", "Tank / Koruyucu", "Tank / Protector",
        "Aurelis kalelerinin sarsılmaz kalkanı. Yüksek Blok şansı ve Kale puanlarıyla ağır darbeleri durdurur.",
        "Unbreakable shield of the citadel. Commands high Block chance and Bastion barriers.",
        "Kılıç + Kule Kalkanı", "Sword & Tower Shield",
        ResourceType.BASTION, false, false, 3.0f, 2, 0, 0, 3, 1, 0.15f, "wpn_vanguard_t1"
    ),
    RANGER(
        "Ranger", "Ranger", "Menzilli Hasar", "Ranged DPS",
        "Uzak mesafeden ölümcül oklar ve buz kapanları kullanan çevik avcı. Odak gücüyle keskin nişan alır.",
        "Agile marksman wielding longbows, frost traps, and Focus-powered piercing shots.",
        "Uzun Yay", "Longbow",
        ResourceType.FOCUS, true, false, 10.5f, 1, 3, 0, 1, 1, 0.0f, "wpn_ranger_t1"
    ),
    SHADE(
        "Shade", "Shade", "Suikastçı", "Assassin",
        "Gölgelerden fırlayıp Kombo Noktaları biriktiren seri hançer ustası. Yüksek kritik ve patlama hasarı.",
        "Swift twin-dagger assassin who weaves Combo Points into lethal bursts from the shadows.",
        "Çift Hançer", "Twin Daggers",
        ResourceType.COMBO, false, false, 2.9f, 1, 4, 0, 1, 0, 0.0f, "wpn_shade_t1"
    ),
    ARCANIST(
        "Arcanist", "Arcanist", "Alan Büyücüsü", "AoE Mage",
        "Aether enerjisini alev, buzul ve yıldırım zincirlerine dönüştüren yıkıcı büyü ustası.",
        "Master of raw Aether who chains flame, frost, and lightning across entire battlefields.",
        "Aether Asası", "Aether Staff",
        ResourceType.MANA, true, true, 10.0f, 0, 1, 4, 0, 2, 0.0f, "wpn_arcanist_t1"
    ),
    CLERIC(
        "Cleric", "Cleric", "Şifacı / Destek", "Healer / Support",
        "Şafak ışığıyla yaraları saran, kutsal kalkanlar kuran ve karanlığı yargılayan Aether rahibi.",
        "Radiant keeper of dawn light who mends wounds, raises holy barriers, and smites darkness.",
        "Tılsım Asası", "Holy Scepter",
        ResourceType.MANA, true, true, 9.0f, 0, 0, 2, 1, 4, 0.02f, "wpn_cleric_t1"
    )
}

enum class Rarity(val nameTr: String, val nameEn: String, val extraStatCount: Int, val color: Color) {
    COMMON("Sıradan", "Common", 0, RarityCommon),
    UNCOMMON("Yaygın", "Uncommon", 1, RarityUncommon),
    RARE("Nadir", "Rare", 2, RarityRare),
    EPIC("Epik", "Epic", 3, RarityEpic),
    LEGENDARY("Efsanevi", "Legendary", 4, RarityLegendary)
}

enum class ItemType { WEAPON, ARMOR, ACCESSORY, CONSUMABLE, MATERIAL, GEM }

enum class ItemSlot(val nameTr: String, val nameEn: String) {
    MAIN_HAND("Silah", "Weapon"),
    OFF_HAND("Yan El", "Off-Hand"),
    HEAD("Kask", "Helm"),
    CHEST("Zırh", "Chest"),
    HANDS("Eldiven", "Gloves"),
    FEET("Çizme", "Boots"),
    NECK("Kolye", "Necklace"),
    RING1("Yüzük 1", "Ring 1"),
    RING2("Yüzük 2", "Ring 2"),
    CLOAK("Pelerin", "Cloak"),
    NONE("Yok", "None")
}

enum class BindType { FREE, BOE, BOP }

enum class StatusEffectType(val nameTr: String, val nameEn: String, val isBuff: Boolean, val isCc: Boolean) {
    NONE("", "", true, false),
    STUN("Sersem", "Stun", false, true),
    SLOW("Yavaş", "Slow", false, true),
    POISON("Zehir", "Poison", false, false),
    BURN("Yanma", "Burn", false, false),
    BLEED("Kanama", "Bleed", false, false),
    SHIELD("Kalkan", "Shield", true, false),
    REGEN("Yenilenme", "Regen", true, false),
    ATK_UP("Saldırı+", "ATK+", true, false)
}

enum class LifeSkillType(val nameTr: String, val nameEn: String) {
    FISHING("Balıkçılık", "Fishing"),
    MINING("Madencilik", "Mining"),
    HERBALISM("Bitki Toplama", "Herbalism"),
    BLACKSMITHING("Demircilik", "Blacksmithing"),
    ALCHEMY("Simya", "Alchemy"),
    TAILORING("Terzilik", "Tailoring")
}

enum class DungeonDifficulty(val nameTr: String, val nameEn: String, val hpMult: Float, val atkMult: Float, val lootMult: Float) {
    NORMAL("Normal", "Normal", 1.0f, 1.0f, 1.0f),
    HARD("Zor", "Hard", 1.55f, 1.35f, 1.45f),
    NIGHTMARE("Kabus", "Nightmare", 2.25f, 1.75f, 2.0f)
}

enum class GraphicsQuality(val nameTr: String, val nameEn: String) {
    LOW("Düşük", "Low"),
    MEDIUM("Orta", "Medium"),
    HIGH("Yüksek", "High")
}

data class Stats(
    val str: Int = 0,
    val agi: Int = 0,
    val intStat: Int = 0,
    val vit: Int = 0,
    val spi: Int = 0
)

data class DerivedStats(
    val maxHp: Int,
    val maxMp: Int,
    val physAtk: Float,
    val magAtk: Float,
    val defense: Float,
    val magicResist: Float,
    val critChance: Float,
    val critDamage: Float,
    val blockChance: Float,
    val dodgeChance: Float,
    val moveSpeed: Float,
    val recoveryPerSec: Float,
    val xpBonus: Float,
    val goldBonus: Float,
    val cooldownReduction: Float,
    val gearScore: Int
)

data class GameSettings(
    val language: Language = Language.TR,
    val graphics: GraphicsQuality = GraphicsQuality.MEDIUM,
    val targetFps: Int = 60,
    val batterySaver: Boolean = false,
    val soundEnabled: Boolean = true,
    val showFps: Boolean = true
)
