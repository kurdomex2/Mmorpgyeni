package com.example.aethermoor.ui.panels

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.aethermoor.items.ItemSystem
import com.example.aethermoor.world.drawHeroChibiSprite
import com.example.ui.theme.*

@Composable
fun ModalPanelFrame(
    title: String,
    gold: Long,
    diamonds: Int,
    onClose: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA070A12))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(16.dp),
            color = ObsidianPanel,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.85f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianCard)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = WarmGoldBright)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("$gold G", style = MaterialTheme.typography.titleMedium, color = XpGold)
                        Text("$diamonds ◆", style = MaterialTheme.typography.titleMedium, color = AetherCyan)
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(36.dp).testTag("modal_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = WarmGoldBright)
                        }
                    }
                }
                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.4f))
                Box(modifier = Modifier.fillMaxSize().padding(12.dp), content = content)
            }
        }
    }
}

/**
 * Directly inspired by Screenshot 11: 3-column Landscape MMORPG Character Equipment + Full Stat Sheet + Tabbed Bag.
 */
@Composable
fun CharacterAndBagPanel(
    profile: CharacterProfile,
    stats: DerivedStats,
    catalog: GameCatalog,
    lang: Language,
    onEquipOrUse: (String) -> Unit,
    onUnequip: (ItemSlot) -> Unit,
    onSellItem: (String) -> Unit,
    onSortBag: () -> Unit,
    onRepairAll: () -> Unit,
    onClose: () -> Unit
) {
    var bagTab by remember { mutableStateOf(0) } // 0: All/Equip, 1: Useable, 2: Material
    var selectedItem by remember { mutableStateOf<ItemInstance?>(null) }
    val repairCost = ItemSystem.calculateRepairCost(profile.equipment, catalog)

    ModalPanelFrame(
        title = "${profile.name} • Lv.${profile.level} ${profile.heroClass.nameEn}",
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // LEFT COLUMN: 10 Equipment Slots & Hero Preview + GearScore
            Surface(
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("GearScore: ${stats.gearScore}", style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                        OutlinedButton(
                            onClick = onRepairAll,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("${Strings.repairAll(lang)} (${repairCost}G)", fontSize = 10.sp, color = AetherCyan)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(ItemSlot.HEAD, ItemSlot.CHEST, ItemSlot.HANDS, ItemSlot.FEET, ItemSlot.CLOAK).forEach { slot ->
                                EquipSlotCell(slot, profile.equipment[slot], catalog, lang) { onUnequip(slot) }
                            }
                        }
                        Canvas(modifier = Modifier.size(84.dp, 120.dp)) {
                            drawHeroChibiSprite(
                                pos = Offset(size.width / 2f, size.height * 0.85f),
                                heroClass = profile.heroClass,
                                faction = profile.faction,
                                race = profile.race,
                                hairColor = Color(profile.hairColorHex),
                                skinToneIndex = profile.skinToneIndex,
                                facingX = 1f,
                                attackSwing = false,
                                scale = 1.45f
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(ItemSlot.MAIN_HAND, ItemSlot.OFF_HAND, ItemSlot.NECK, ItemSlot.RING1, ItemSlot.RING2).forEach { slot ->
                                EquipSlotCell(slot, profile.equipment[slot], catalog, lang) { onUnequip(slot) }
                            }
                        }
                    }
                }
            }

            // CENTER COLUMN: Detailed Derived Stats
            Surface(
                modifier = Modifier.weight(0.9f).fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(Strings.tr(lang, "KARAKTER STATLARI", "CHARACTER STATS"), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(Strings.tr(lang, "Hasar", "Damage"), fontSize = 10.sp, color = TextMuted)
                            Text(
                                String.format("%.1f", if (profile.heroClass.isMagic) stats.magAtk else stats.physAtk),
                                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = HpGreen
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Strings.tr(lang, "Savunma", "Defense"), fontSize = 10.sp, color = TextMuted)
                            Text(
                                String.format("%.1f", stats.defense),
                                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = AetherCyan
                            )
                        }
                    }
                    HorizontalDivider(color = ObsidianBorder)
                    StatLine(Strings.tr(lang, "Maks Can (HP)", "Max HP"), "${stats.maxHp}")
                    StatLine(Strings.tr(lang, "Maks Mana (MP)", "Max MP"), "${stats.maxMp}")
                    StatLine(Strings.tr(lang, "Fiziksel Saldırı", "Physical ATK"), String.format("%.1f", stats.physAtk))
                    StatLine(Strings.tr(lang, "Büyü Saldırısı", "Magic ATK"), String.format("%.1f", stats.magAtk))
                    StatLine(Strings.tr(lang, "Kritik Şansı", "Crit Chance"), "${(stats.critChance * 100).toInt()}% (max 50%)")
                    StatLine(Strings.tr(lang, "Kritik Hasar", "Crit Damage"), "+${(stats.critDamage * 100).toInt()}%")
                    StatLine(Strings.tr(lang, "Blok Şansı", "Block Chance"), "${(stats.blockChance * 100).toInt()}% (-40% Dmg)")
                    StatLine(Strings.tr(lang, "Kaçınma (Dodge)", "Dodge"), "${(stats.dodgeChance * 100).toInt()}%")
                    StatLine(Strings.tr(lang, "Hareket Hızı", "Move Speed"), String.format("%.1f m/s", stats.moveSpeed))
                    StatLine(Strings.tr(lang, "Can Yenileme", "Recovery"), String.format("%.1f /s", stats.recoveryPerSec))
                    StatLine(Strings.tr(lang, "XP / Altın Bonusu", "XP / Gold Bonus"), "+${(stats.xpBonus * 100).toInt()}% / +${(stats.goldBonus * 100).toInt()}%")
                    StatLine(Strings.tr(lang, "Dinlenme XP Havuzu", "Rest XP Pool"), "${profile.restXpPool} XP")
                }
            }

            // RIGHT COLUMN: Tabbed Bag (Equip / Useable / Material) + Action Bar
            Surface(
                modifier = Modifier.weight(1.15f).fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Strings.tr(lang, "Ekipman", "Equip"),
                            Strings.tr(lang, "Tüketim", "Useable"),
                            Strings.tr(lang, "Malzeme", "Material")
                        ).forEachIndexed { idx, label ->
                            FilterChip(
                                selected = bagTab == idx,
                                onClick = { bagTab = idx; selectedItem = null },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val filtered = profile.inventory.filter { inst ->
                        val def = catalog.items[inst.defId]
                        when (bagTab) {
                            0 -> def?.type == ItemType.WEAPON || def?.type == ItemType.ARMOR || def?.type == ItemType.ACCESSORY
                            1 -> def?.type == ItemType.CONSUMABLE
                            else -> def?.type == ItemType.MATERIAL || def?.type == ItemType.GEM
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.uid }) { inst ->
                            val def = catalog.items[inst.defId]
                            val isSel = selectedItem?.uid == inst.uid
                            Surface(
                                onClick = { selectedItem = inst },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) DeepBronze.copy(alpha = 0.6f) else ObsidianBg,
                                border = BorderStroke(1.5.dp, def?.rarity?.color ?: ObsidianBorder),
                                modifier = Modifier.height(58.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                    Text(
                                        text = def?.displayName(lang)?.take(10) ?: inst.defId,
                                        fontSize = 9.sp,
                                        color = def?.rarity?.color ?: TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.TopStart)
                                    )
                                    if (inst.enhanceLevel > 0) {
                                        Text("+${inst.enhanceLevel}", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = WarmGoldBright, modifier = Modifier.align(Alignment.BottomStart))
                                    }
                                    if (inst.quantity > 1) {
                                        Text("x${inst.quantity}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.align(Alignment.BottomEnd))
                                    }
                                }
                            }
                        }
                    }

                    // Selected item inspect & quick actions
                    selectedItem?.let { inst ->
                        val def = catalog.items[inst.defId]
                        if (def != null) {
                            Surface(color = ObsidianBg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, def.rarity.color)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            def.displayName(lang) + if (inst.enhanceLevel > 0) " +${inst.enhanceLevel}" else "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = def.rarity.color
                                        )
                                        Text("Lv.${def.levelReq} • ${def.sellPrice}G", fontSize = 10.sp, color = TextMuted)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (def.slot != ItemSlot.NONE || def.type == ItemType.CONSUMABLE) {
                                            Button(
                                                onClick = { onEquipOrUse(inst.uid); selectedItem = null },
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                modifier = Modifier.height(36.dp)
                                            ) {
                                                Text(if (def.type == ItemType.CONSUMABLE) Strings.tr(lang, "Kullan", "Use") else Strings.tr(lang, "Kuşan", "Equip"), fontSize = 11.sp)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onSellItem(inst.uid); selectedItem = null },
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Text(Strings.tr(lang, "Sat", "Sell"), fontSize = 11.sp, color = XpGold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${profile.inventory.size} / 40", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        TextButton(onClick = onSortBag) {
                            Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Strings.tr(lang, "Sırala", "Sort"), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipSlotCell(
    slot: ItemSlot,
    item: ItemInstance?,
    catalog: GameCatalog,
    lang: Language,
    onUnequip: () -> Unit
) {
    val def = item?.let { catalog.items[it.defId] }
    Surface(
        onClick = { if (item != null) onUnequip() },
        shape = RoundedCornerShape(8.dp),
        color = ObsidianBg,
        border = BorderStroke(1.2.dp, def?.rarity?.color ?: ObsidianBorder),
        modifier = Modifier.size(72.dp, 42.dp)
    ) {
        Column(
            modifier = Modifier.padding(3.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (def != null) "${def.displayName(lang).take(8)}${if (item.enhanceLevel > 0) " +${item.enhanceLevel}" else ""}"
                else if (lang == Language.TR) slot.nameTr else slot.nameEn,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = def?.rarity?.color ?: TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item != null && (def?.maxDurability ?: 0) > 0) {
                Text("${item.durability}%", fontSize = 8.sp, color = if (item.durability < 30) HpCrimson else HpGreen)
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}
