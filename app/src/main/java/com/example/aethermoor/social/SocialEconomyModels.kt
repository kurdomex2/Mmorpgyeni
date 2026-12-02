package com.example.aethermoor.social

import com.example.aethermoor.core.BindType
import com.example.aethermoor.core.Language
import com.example.aethermoor.data.ItemDefinition
import com.example.aethermoor.data.ItemInstance
import java.util.UUID
import kotlin.math.roundToInt

enum class CameraAnglePreset(
    val nameTr: String,
    val nameEn: String,
    val yScale: Float,
    val defaultZoom: Float,
    val defaultPitchDeg: Float
) {
    CLOSE_ACTION("Yakın 3D", "Close 3D", 0.62f, 1.40f, 18f),
    BALANCED("Dengeli 3D", "Balanced 3D", 0.78f, 1.02f, 27f),
    TACTICAL("Geniş 3D", "Wide 3D", 0.94f, 0.74f, 44f)
}

data class CameraState(
    val zoom: Float = 1.02f, // 0.62f (far) .. 1.85f (close)
    val preset: CameraAnglePreset = CameraAnglePreset.BALANCED,
    val yawDeg: Float = 0f, // 0..360 free 3D orbit around hero
    val pitchDeg: Float = 27f // 14..56 vertical 3D camera angle
) {
    val clampedZoom: Float get() = zoom.coerceIn(0.62f, 1.85f)
    val clampedPitch: Float get() = pitchDeg.coerceIn(14f, 56f)
    val distanceMeters: Float get() = (15.5f / clampedZoom).coerceIn(7.8f, 25.5f)
}

enum class CombatStance {
    OFFENSIVE,
    DEFENSIVE;

    fun label(heroClass: com.example.aethermoor.core.HeroClass, lang: Language): String = when (heroClass) {
        com.example.aethermoor.core.HeroClass.VANGUARD ->
            if (this == OFFENSIVE) (if (lang == Language.TR) "Berserker" else "Berserker")
            else (if (lang == Language.TR) "Savunma" else "Defense")
        com.example.aethermoor.core.HeroClass.WARDEN ->
            if (this == OFFENSIVE) (if (lang == Language.TR) "Haçlı" else "Crusader")
            else (if (lang == Language.TR) "Siper" else "Bastion")
        com.example.aethermoor.core.HeroClass.RANGER ->
            if (this == OFFENSIVE) (if (lang == Language.TR) "Keskin Nişancı" else "Sniper")
            else (if (lang == Language.TR) "Çevik Avcı" else "Strider")
        com.example.aethermoor.core.HeroClass.SHADE ->
            if (this == OFFENSIVE) (if (lang == Language.TR) "Biçici" else "Reaper")
            else (if (lang == Language.TR) "Gölge" else "Phantom")
        com.example.aethermoor.core.HeroClass.ARCANIST ->
            if (this == OFFENSIVE) (if (lang == Language.TR) "Kıvılcım" else "Pyromancy")
            else (if (lang == Language.TR) "Buz Kalkan" else "Frostward")
        com.example.aethermoor.core.HeroClass.CLERIC ->
            if (this == OFFENSIVE) (if (lang == Language.TR) "Yargı" else "Judgment")
            else (if (lang == Language.TR) "Kurtuluş" else "Salvation")
    }
}

enum class ChatChannel(val nameTr: String, val nameEn: String, val colorHex: Long) {
    WORLD("Dünya", "World", 0xFFFFD882L),
    ZONE("Bölge", "Zone", 0xFF80F5FFL),
    GUILD("Lonca", "Guild", 0xFF69F0AEL),
    SYSTEM("Sistem", "System", 0xFFFF8A80L)
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val channel: ChatChannel,
    val sender: String,
    val textTr: String,
    val textEn: String,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun text(lang: Language) = if (lang == Language.TR) textTr else textEn
}

enum class HeroEmote(val icon: String, val labelTr: String, val labelEn: String) {
    WAVE("👋", "Selam", "Wave"),
    CHEER("🎉", "Zafer", "Cheer"),
    CHALLENGE("⚔️", "Düello", "Duel"),
    FIRE("🔥", "Hazırım!", "Ready!"),
    SHIELD("🛡️", "Koruma", "Guard")
}

data class GuildState(
    val joined: Boolean = false,
    val name: String = "",
    val level: Int = 1,
    val exp: Int = 0,
    val noticeTr: String = "Aethermoor Loncasına hoş geldin! Günlük bağış yaparak pasif bonusları yükselt.",
    val noticeEn: String = "Welcome to the Guild! Donate daily to level up passive guild perks.",
    val contribution: Int = 0,
    val guildPoints: Int = 0
) {
    /** GDD 14: Passive guild bonus capped at 10% total */
    val xpAndGoldBonusPct: Float get() = if (!joined) 0f else (level * 0.01f).coerceAtMost(0.10f)
    val atkBonusPct: Float get() = if (!joined) 0f else (level * 0.008f).coerceAtMost(0.08f)
}

data class AuctionListing(
    val id: String,
    val sellerName: String,
    val isPlayerListing: Boolean,
    val item: ItemInstance,
    val priceGold: Long,
    val durationHours: Int = 24
)

data class MailMessage(
    val id: String,
    val fromName: String,
    val subjectTr: String,
    val subjectEn: String,
    val bodyTr: String,
    val bodyEn: String,
    val attachedGold: Long = 0L,
    val attachedDiamonds: Int = 0,
    val attachedItemId: String? = null,
    val claimed: Boolean = false
)

data class ArenaState(
    val elo: Int = 1000,
    val wins: Int = 0,
    val losses: Int = 0,
    val arenaPoints: Int = 150
) {
    fun tierName(lang: Language): String = when {
        elo >= 1600 -> if (lang == Language.TR) "Aether Efsanesi" else "Aether Legend"
        elo >= 1400 -> if (lang == Language.TR) "Platin Gladyatör" else "Platinum Gladiator"
        elo >= 1200 -> if (lang == Language.TR) "Altın Şampiyon" else "Gold Champion"
        elo >= 1050 -> if (lang == Language.TR) "Gümüş Savaşçı" else "Silver Fighter"
        else -> if (lang == Language.TR) "Bronz Aday" else "Bronze Challenger"
    }
}

data class SocialEconomyProfile(
    val guild: GuildState = GuildState(),
    val arena: ArenaState = ArenaState(),
    val mail: List<MailMessage> = defaultStarterMail(),
    val auctionListings: List<AuctionListing> = defaultMarketListings()
)

object AuctionHouseRules {
    const val LISTING_FEE_RATE = 0.02f // GDD 16.2: 2% listing fee
    const val SALES_TAX_RATE = 0.05f   // GDD 16.2: 5% sales tax

    fun canListItem(def: ItemDefinition, inst: ItemInstance): Boolean {
        if (def.bind == BindType.BOP || inst.bound) return false
        return true
    }

    fun listingFee(priceGold: Long): Long = (priceGold * LISTING_FEE_RATE).roundToInt().coerceAtLeast(1).toLong()
    fun netProceedsAfterTax(priceGold: Long): Long = (priceGold * (1f - SALES_TAX_RATE)).roundToInt().coerceAtLeast(1).toLong()
}

/** GDD 13.1 PvP Balance Multipliers */
object PvPBalanceRules {
    const val DAMAGE_MULTIPLIER = 0.60f
    const val HEAL_MULTIPLIER = 0.70f
    const val CC_DURATION_MULTIPLIER = 0.50f

    fun calculateEloDelta(won: Boolean, currentElo: Int): Int {
        return if (won) {
            if (currentElo < 1200) 28 else 22
        } else {
            -(if (currentElo > 1000) 16 else 8)
        }
    }
}

fun defaultStarterMail(): List<MailMessage> = listOf(
    MailMessage(
        id = "mail_welcome_velmora",
        fromName = "Velmora Konseyi",
        subjectTr = "Velmora'ya Hoş Geldin Hediyesi!",
        subjectEn = "Welcome to Velmora Gift!",
        bodyTr = "Aether Çekirdeğini korumaya başladığın için teşekkürler. Başlangıç desteğini ekte bulabilirsin.",
        bodyEn = "Thank you for defending the Aether Core. Claim your starter supplies below.",
        attachedGold = 350L,
        attachedDiamonds = 25,
        attachedItemId = "mat_enhance_stone",
        claimed = false
    )
)

fun defaultMarketListings(): List<AuctionListing> = listOf(
    AuctionListing(
        id = "ah_seed_1",
        sellerName = "LyraForge",
        isPlayerListing = false,
        item = ItemInstance("ah_item_1", "wpn_crystal_blade_t2", 1, enhanceLevel = 3, durability = 100),
        priceGold = 980L
    ),
    AuctionListing(
        id = "ah_seed_2",
        sellerName = "MoonWeaver",
        isPlayerListing = false,
        item = ItemInstance("ah_item_2", "arm_cloak_crystal", 1, enhanceLevel = 2, durability = 100),
        priceGold = 1450L
    ),
    AuctionListing(
        id = "ah_seed_3",
        sellerName = "GemHunter",
        isPlayerListing = false,
        item = ItemInstance("ah_item_3", "gem_atk_t2", 1, enhanceLevel = 0, durability = 0),
        priceGold = 640L
    ),
    AuctionListing(
        id = "ah_seed_4",
        sellerName = "SolariTrader",
        isPlayerListing = false,
        item = ItemInstance("ah_item_4", "mat_protect_talisman", 2, enhanceLevel = 0, durability = 0),
        priceGold = 920L
    )
)
