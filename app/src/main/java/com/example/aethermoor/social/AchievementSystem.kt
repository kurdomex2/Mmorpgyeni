package com.example.aethermoor.social

import com.example.aethermoor.core.Language

data class AchievementDef(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val descTr: String,
    val descEn: String,
    val titleTr: String,
    val titleEn: String,
    val statBonusPct: Float // GDD 7.5: capped at max 3% total
) {
    fun name(lang: Language) = if (lang == Language.TR) nameTr else nameEn
    fun desc(lang: Language) = if (lang == Language.TR) descTr else descEn
    fun title(lang: Language) = if (lang == Language.TR) titleTr else titleEn
}

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        AchievementDef(
            "ach_first_blood", "İlk Av", "First Hunt",
            "Velmora'da ilk canavarını manuel savaşla yen.", "Defeat your first monster in manual combat.",
            "Velmora Avcısı", "Hunter of Velmora", 0.01f
        ),
        AchievementDef(
            "ach_level_5", "Yükselen Kahraman", "Rising Hero",
            "Seviye 5'e ulaş.", "Reach Character Level 5.",
            "Aether Yolcusu", "Aether Strider", 0.015f
        ),
        AchievementDef(
            "ach_sky_rider", "Bulut Süvarisi", "Sky Rider",
            "Uçan bineğinle 40m yüksekliğe çık.", "Soar above 40m altitude on a flying mount.",
            "Gök Süvarisi", "Cloudrider", 0.02f
        ),
        AchievementDef(
            "ach_master_smith", "Demir ve Aether", "Steel & Aether",
            "Bir ekipmanı +4 veya üstüne güçlendir.", "Enhance any equipment to +4 or higher.",
            "Usta Demirci", "Master Forger", 0.02f
        ),
        AchievementDef(
            "ach_angler", "Gölün Sabrı", "Patience of the Lake",
            "Balıkçılık mini oyunuyla balık yakala.", "Catch a fish in the fishing mini-game.",
            "Göl Balıkçısı", "Lake Angler", 0.01f
        ),
        AchievementDef(
            "ach_vaelor_slayer", "Kristal Fatihi", "Crystal Vanquisher",
            "Kristal Mağara zindanında Vaelor'u yen.", "Defeat Sovereign Vaelor in Crystal Cave.",
            "Kristal Hükümdar Avcısı", "Vaelor's Bane", 0.03f
        )
    )

    fun activeTitleBonus(activeTitleId: String?): Float {
        if (activeTitleId == null) return 0f
        return (all.find { it.id == activeTitleId }?.statBonusPct ?: 0f).coerceAtMost(0.03f)
    }
}
