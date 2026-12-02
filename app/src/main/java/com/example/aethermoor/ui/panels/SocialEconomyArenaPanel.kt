package com.example.aethermoor.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.aethermoor.social.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * 4-Tab MMORPG Hub Modal:
 * 0: PvP Colosseum Arena (1v1 ELO, GDD 13.1 Balance Multipliers, Arena Shop)
 * 1: Guild (Lonca Lv.1-10, Daily Donations, Passive Perks <=10%, Guild Shop)
 * 2: Auction House (Müzayede — 2% listing fee, 5% sales tax, BoP blocked)
 * 3: Mailbox (Posta — Welcome gifts, World Boss rewards, Auction proceeds)
 */
@Composable
fun SocialEconomyArenaPanel(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    initialTab: Int = 0,
    onEnterArena: () -> Unit,
    onBuyArenaItem: (String, Int) -> Unit,
    onCreateOrJoinGuild: (String) -> Unit,
    onDonateGuild: (Long) -> Unit,
    onBuyGuildItem: (String, Int) -> Unit,
    onBuyAuctionListing: (String) -> Unit,
    onListAuctionItem: (String, Long) -> Unit,
    onInstantSellListing: (String) -> Unit,
    onClaimMail: (String) -> Unit,
    onClaimAllMail: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val unclaimedCount = profile.social.mail.count { !it.claimed }

    ModalPanelFrame(
        title = Strings.tr(lang, "Arena • Lonca • Müzayede • Posta", "Arena • Guild • Auction • Mail"),
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    Triple(0, Icons.Default.EmojiEvents, Strings.tr(lang, "PvP Arena", "PvP Arena")),
                    Triple(1, Icons.Default.Groups, Strings.tr(lang, "Lonca", "Guild")),
                    Triple(2, Icons.Default.Storefront, Strings.tr(lang, "Müzayede", "Auction")),
                    Triple(
                        3,
                        Icons.Default.Mail,
                        Strings.tr(lang, "Posta", "Mail") + if (unclaimedCount > 0) " ($unclaimedCount)" else ""
                    )
                )
                tabs.forEach { (idx, icon, label) ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) DeepBronze else ObsidianCard,
                        border = BorderStroke(1.2.dp, if (active) BurnishedGold else ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("social_tab_$idx")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(icon, contentDescription = label, tint = if (active) WarmGoldBright else TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) WarmGoldBright else TextPrimary, maxLines = 1)
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    0 -> PvpArenaTab(profile, catalog, lang, onEnterArena, onBuyArenaItem)
                    1 -> GuildTab(profile, catalog, lang, onCreateOrJoinGuild, onDonateGuild, onBuyGuildItem)
                    2 -> AuctionHouseTab(profile, catalog, lang, onBuyAuctionListing, onListAuctionItem, onInstantSellListing)
                    else -> MailboxTab(profile, catalog, lang, onClaimMail, onClaimAllMail)
                }
            }
        }
    }
}

@Composable
private fun PvpArenaTab(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onEnterArena: () -> Unit,
    onBuyArenaItem: (String, Int) -> Unit
) {
    val arena = profile.social.arena
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: ELO Rank Card + Enter 1v1 CTA
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp).fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = WarmGoldBright, modifier = Modifier.size(28.dp))
                        Column {
                            Text(Strings.tr(lang, "Kolezyum 1v1 Arenası", "Colosseum 1v1 Arena"), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                            Text(arena.tierName(lang), style = MaterialTheme.typography.labelMedium, color = AetherCyan)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatBadge("ELO", "${arena.elo}", WarmGoldBright)
                        StatBadge(Strings.tr(lang, "Zafer / Mağlubiyet", "W / L"), "${arena.wins} / ${arena.losses}", HpGreen)
                        StatBadge(Strings.tr(lang, "Arena Puanı", "Arena Pts"), "${arena.arenaPoints} AP", RarityEpic)
                    }
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(Strings.tr(lang, "PvP Denge Kuralları (GDD 13.1)", "PvP Balance Rules (GDD 13.1)"), style = MaterialTheme.typography.labelMedium, color = AetherCyan)
                            Text(
                                Strings.tr(
                                    lang,
                                    "• Hasar x0.60  • Şifa x0.70  • CC Süresi x0.50\n• PvP ölümünde ekipman dayanıklılığı & XP kaybı YOK.\n• Galibiyet: +22~28 ELO ve +80 Arena Puanı",
                                    "• Damage x0.60  • Heal x0.70  • CC Duration x0.50\n• ZERO durability or XP loss on PvP death.\n• Victory: +22~28 ELO and +80 Arena Points"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
                Button(
                    onClick = onEnterArena,
                    colors = ButtonDefaults.buttonColors(containerColor = HpCrimson, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("enter_pvp_arena_button")
                ) {
                    Icon(Icons.Default.SportsKabaddi, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.tr(lang, "1v1 KOLEZYUM ARENASINA GİR", "ENTER 1v1 COLOSSEUM ARENA"), fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Right: Arena Points Shop
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            val shopOffers = listOf(
                "mat_protect_talisman" to 120,
                "gem_atk_t2" to 160,
                "mat_enhance_stone" to 60,
                "wpn_vaelor_relic" to 380
            )
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Strings.tr(lang, "Arena Puanı Dükkanı (${arena.arenaPoints} AP)", "Arena Points Shop (${arena.arenaPoints} AP)"), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(shopOffers) { (itemId, cost) ->
                        val def = catalog.items[itemId] ?: return@items
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianBg.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(def.displayName(lang), style = MaterialTheme.typography.labelLarge, color = def.rarity.color)
                                Text(itemShortInfo(def, lang), style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onBuyArenaItem(itemId, cost) },
                                enabled = arena.arenaPoints >= cost,
                                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text("$cost AP", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuildTab(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onCreateOrJoinGuild: (String) -> Unit,
    onDonateGuild: (Long) -> Unit,
    onBuyGuildItem: (String, Int) -> Unit
) {
    val guild = profile.social.guild
    if (!guild.joined) {
        var guildNameInput by remember { mutableStateOf("AetherMuhafizlari") }
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = WarmGoldBright, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(8.dp))
                Text(Strings.tr(lang, "Lonca Kur veya Katıl", "Create or Join a Guild"), style = MaterialTheme.typography.titleLarge, color = WarmGoldBright)
                Text(
                    Strings.tr(lang, "Lonca pasif bonusları: Seviye 1-10 arası +%10'a kadar XP/Altın ve +%8 Saldırı!", "Guild passive perks: Up to +10% XP/Gold and +8% ATK across Lv.1-10!"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    OutlinedTextField(
                        value = guildNameInput,
                        onValueChange = { if (it.length <= 14) guildNameInput = it },
                        singleLine = true,
                        label = { Text(Strings.tr(lang, "Lonca Adı (3-14)", "Guild Name (3-14)")) },
                        modifier = Modifier.weight(1f).testTag("guild_name_input")
                    )
                    Button(
                        onClick = { onCreateOrJoinGuild(guildNameInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                        modifier = Modifier.height(52.dp).testTag("guild_join_button")
                    ) {
                        Text(Strings.tr(lang, "KATIL / KUR", "JOIN / CREATE"), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        return
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: Guild Level, Perks & Daily Donations
        Surface(
            modifier = Modifier.weight(1.1f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("<${guild.name}>", style = MaterialTheme.typography.titleLarge, color = WarmGoldBright)
                    Surface(color = DeepBronze, shape = RoundedCornerShape(50)) {
                        Text("Lv.${guild.level} / 10", style = MaterialTheme.typography.labelMedium, color = WarmGoldBright, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
                val xpNeed = guild.level * 250
                LinearProgressIndicator(
                    progress = { (guild.exp.toFloat() / xpNeed.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = HpGreen,
                    trackColor = ObsidianBg
                )
                Text(
                    if (lang == Language.TR) guild.noticeTr else guild.noticeEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge(Strings.tr(lang, "XP / Altın", "XP / Gold"), "+${(guild.xpAndGoldBonusPct * 100).roundToInt()}%", HpGreen)
                    StatBadge(Strings.tr(lang, "Saldırı", "ATK Perk"), "+${String.format("%.1f", guild.atkBonusPct * 100f)}%", WarmGoldBright)
                    StatBadge("GP", "${guild.guildPoints}", AetherCyan)
                }
                Spacer(Modifier.weight(1f))
                Text(Strings.tr(lang, "Günlük Lonca Bağışı (Seviye & GP Kazan)", "Daily Guild Donation (Earn Guild XP & GP)"), style = MaterialTheme.typography.labelMedium, color = AetherCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onDonateGuild(200L) },
                        enabled = profile.gold >= 200L,
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("guild_donate_200")
                    ) {
                        Text("200 G (+40 GP)", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Button(
                        onClick = { onDonateGuild(1000L) },
                        enabled = profile.gold >= 1000L,
                        colors = ButtonDefaults.buttonColors(containerColor = HpGreen, contentColor = ObsidianBg),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("guild_donate_1000")
                    ) {
                        Text("1000 G (+200 GP)", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }

        // Right: Guild Shop
        Surface(
            modifier = Modifier.weight(0.9f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            val guildOffers = listOf(
                "potion_hp_medium" to 30,
                "mat_pet_food" to 40,
                "mat_enhance_stone" to 70,
                "mat_protect_talisman" to 150
            )
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Strings.tr(lang, "Lonca Dükkanı (${guild.guildPoints} GP)", "Guild Shop (${guild.guildPoints} GP)"), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(guildOffers) { (itemId, cost) ->
                        val def = catalog.items[itemId] ?: return@items
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianBg.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(def.displayName(lang), style = MaterialTheme.typography.labelLarge, color = def.rarity.color)
                                Text(itemShortInfo(def, lang), style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onBuyGuildItem(itemId, cost) },
                                enabled = guild.guildPoints >= cost,
                                colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianBg),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("$cost GP", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuctionHouseTab(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onBuyAuctionListing: (String) -> Unit,
    onListAuctionItem: (String, Long) -> Unit,
    onInstantSellListing: (String) -> Unit
) {
    val tradeableBag = remember(profile.inventory) {
        profile.inventory.filter { inst ->
            val def = catalog.items[inst.defId]
            def != null && AuctionHouseRules.canListItem(def, inst)
        }
    }
    var priceMultiplier by remember { mutableIntStateOf(2) }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: Active Market Listings
        Surface(
            modifier = Modifier.weight(1.15f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    Strings.tr(lang, "Aktif İlanlar (Listeleme %2 • Satış Vergisi %5)", "Market Listings (2% Fee • 5% Sales Tax)"),
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmGoldBright
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(profile.social.auctionListings, key = { it.id }) { listing ->
                        val def = catalog.items[listing.item.defId] ?: return@items
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianBg.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val enh = if (listing.item.enhanceLevel > 0) " +${listing.item.enhanceLevel}" else ""
                                Text("${def.displayName(lang)}$enh x${listing.item.quantity}", style = MaterialTheme.typography.labelLarge, color = def.rarity.color)
                                Text(
                                    "${Strings.tr(lang, "Satıcı", "Seller")}: ${listing.sellerName} • ${listing.priceGold} G",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (listing.isPlayerListing) {
                                    Button(
                                        onClick = { onInstantSellListing(listing.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = HpGreen, contentColor = ObsidianBg),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(Strings.tr(lang, "Sat (-%5)", "Sell (-5%)"), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onBuyAuctionListing(listing.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(Strings.tr(lang, "İptal", "Cancel"), fontSize = 10.sp)
                                    }
                                } else {
                                    Button(
                                        onClick = { onBuyAuctionListing(listing.id) },
                                        enabled = profile.gold >= listing.priceGold,
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text("${listing.priceGold} G", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: List Your Bag Items (Non-BoP Only)
        Surface(
            modifier = Modifier.weight(0.85f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(Strings.tr(lang, "Çantadan Listele", "List From Bag"), style = MaterialTheme.typography.titleSmall, color = AetherCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(2, 3, 5).forEach { mult ->
                            FilterChip(
                                selected = priceMultiplier == mult,
                                onClick = { priceMultiplier = mult },
                                label = { Text("x$mult", fontSize = 10.sp) },
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }
                }
                if (tradeableBag.isEmpty()) {
                    Text(
                        Strings.tr(lang, "Takas edilebilir (BoP olmayan) eşya yok.", "No tradeable (non-BoP) items in bag."),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(tradeableBag, key = { it.uid }) { inst ->
                            val def = catalog.items[inst.defId] ?: return@items
                            val suggestedPrice = (def.sellPrice.coerceAtLeast(35) * inst.quantity * priceMultiplier).toLong()
                            val fee = AuctionHouseRules.listingFee(suggestedPrice)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ObsidianBg.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${def.displayName(lang)} x${inst.quantity}", style = MaterialTheme.typography.labelMedium, color = def.rarity.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${suggestedPrice}G (${Strings.tr(lang, "Ücret", "Fee")}: ${fee}G)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Button(
                                    onClick = { onListAuctionItem(inst.uid, suggestedPrice) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianBg),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(Strings.tr(lang, "Listele", "List"), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MailboxTab(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onClaimMail: (String) -> Unit,
    onClaimAllMail: () -> Unit
) {
    val mails = profile.social.mail
    val hasUnclaimed = mails.any { !it.claimed }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(Strings.tr(lang, "Posta Kutusu (Ödüller & Müzayede Gelirleri)", "Mailbox (Rewards & Auction Proceeds)"), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                Button(
                    onClick = onClaimAllMail,
                    enabled = hasUnclaimed,
                    colors = ButtonDefaults.buttonColors(containerColor = HpGreen, contentColor = ObsidianBg),
                    modifier = Modifier.height(40.dp).testTag("mail_claim_all_button")
                ) {
                    Text(Strings.tr(lang, "Tümünü Al", "Claim All"), fontWeight = FontWeight.Bold)
                }
            }

            if (mails.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(Strings.tr(lang, "Posta kutun boş.", "Your mailbox is empty."), color = TextMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(mails, key = { it.id }) { m ->
                        val itemDef = m.attachedItemId?.let { catalog.items[it] }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg.copy(alpha = if (m.claimed) 0.45f else 0.85f),
                            border = BorderStroke(1.dp, if (m.claimed) ObsidianBorder else BurnishedGold.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        "${m.fromName} — ${if (lang == Language.TR) m.subjectTr else m.subjectEn}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (m.claimed) TextMuted else WarmGoldBright
                                    )
                                    Text(
                                        if (lang == Language.TR) m.bodyTr else m.bodyEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    val attachments = buildList {
                                        if (m.attachedGold > 0) add("+${m.attachedGold} G")
                                        if (m.attachedDiamonds > 0) add("+${m.attachedDiamonds} ◆")
                                        if (itemDef != null) add(itemDef.displayName(lang))
                                    }.joinToString("  •  ")
                                    if (attachments.isNotEmpty()) {
                                        Text(attachments, style = MaterialTheme.typography.labelMedium, color = AetherCyan)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = { onClaimMail(m.id) },
                                    enabled = !m.claimed,
                                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text(
                                        if (m.claimed) Strings.tr(lang, "Alındı", "Claimed") else Strings.tr(lang, "Al", "Claim"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, valueColor: Color) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 9.sp, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.ExtraBold)
        }
    }
}

private fun itemShortInfo(def: ItemDefinition, lang: Language): String {
    val parts = buildList {
        add(if (lang == Language.TR) def.rarity.nameTr else def.rarity.nameEn)
        if (def.weaponDamage > 0f) add("ATK +${def.weaponDamage.toInt()}")
        if (def.defense > 0f) add("DEF +${def.defense.toInt()}")
        if (def.healHp > 0) add("HP +${def.healHp}")
        if (def.petExp > 0) add("Pet XP +${def.petExp}")
        if (def.levelReq > 1) add("Lv.${def.levelReq}")
    }
    return parts.joinToString(" • ")
}
