package com.example.aethermoor.ui.panels

import androidx.compose.foundation.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aethermoor.combat.CombatFormulas
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.ui.theme.*

@Composable
fun SkillsPanel(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onUpgradeSkill: (String) -> Unit,
    onClose: () -> Unit
) {
    val skills = catalog.skillsByClass[profile.heroClass].orEmpty()
    ModalPanelFrame(
        title = "${Strings.skills(lang)} • ${profile.heroClass.nameEn} (SP: ${profile.skillPoints})",
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(skills, key = { it.id }) { sk ->
                val curLv = profile.skillLevels[sk.id] ?: 1
                val unlocked = profile.level >= sk.unlockLevel
                val costGold = curLv * 120L
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.2.dp, if (unlocked) Color(sk.colorHex).copy(alpha = 0.7f) else ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(sk.displayName(lang), style = MaterialTheme.typography.titleMedium, color = Color(sk.colorHex))
                                Text("Lv.$curLv / 10", style = MaterialTheme.typography.labelMedium, color = WarmGoldBright)
                                if (!unlocked) {
                                    Text("(Lv.${sk.unlockLevel} ${Strings.tr(lang, "Kilitli", "Locked")})", fontSize = 10.sp, color = HpCrimson)
                                }
                            }
                            Text(sk.displayDesc(lang), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text(
                                "CD: ${sk.cooldown}s • ${Strings.tr(lang, "Maliyet", "Cost")}: ${sk.cost.toInt()} • ${Strings.tr(lang, "Menzil", "Range")}: ${sk.range}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onUpgradeSkill(sk.id) },
                            enabled = unlocked && curLv < 10 && profile.skillPoints > 0 && profile.gold >= costGold,
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                            modifier = Modifier.height(44.dp).testTag("upgrade_skill_${sk.id}")
                        ) {
                            Text(
                                if (curLv >= 10) "MAX" else "+1 (1 SP / ${costGold}G)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EnhanceCraftShopPanel(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onEnhance: (ItemSlot, Boolean) -> Unit,
    onSocketGem: (ItemSlot, String) -> Unit,
    onFuseGems: (String, String) -> Unit,
    onCraft: (String) -> Unit,
    onBuyItem: (String) -> Unit,
    onRepairAll: () -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableStateOf(0) } // 0: Enhance/Gems, 1: Craft, 2: NPC Shop
    var selectedSlot by remember { mutableStateOf(profile.equipment.keys.firstOrNull() ?: ItemSlot.MAIN_HAND) }
    var useProtection by remember { mutableStateOf(false) }

    ModalPanelFrame(
        title = Strings.tr(lang, "Güçlendirme • Üretim • NPC Mağaza", "Enhancement • Crafting • NPC Shop"),
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Strings.tr(lang, "Güçlendirme (+0..+10) & Mücevher", "Enhance (+0..+10) & Gems"),
                    Strings.tr(lang, "Üretim (Demirci/Simya/Terzi)", "Crafting (Smith/Alchemy/Tailor)"),
                    Strings.tr(lang, "NPC Mağaza & Tamir", "NPC Shop & Repair")
                ).forEachIndexed { idx, label ->
                    FilterChip(selected = tab == idx, onClick = { tab = idx }, label = { Text(label, fontSize = 12.sp) })
                }
            }

            when (tab) {
                0 -> {
                    val stones = profile.inventory.filter { it.defId == "mat_enhance_stone" }.sumOf { it.quantity }
                    val talismans = profile.inventory.filter { it.defId == "mat_protect_talisman" }.sumOf { it.quantity }
                    val gemsInBag = profile.inventory.filter { catalog.items[it.defId]?.type == ItemType.GEM }
                    val equipped = profile.equipment[selectedSlot]
                    val eqDef = equipped?.let { catalog.items[it.defId] }

                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Left: Equipped items list
                        LazyColumn(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(profile.equipment.entries.toList(), key = { it.key.name }) { (slot, inst) ->
                                val def = catalog.items[inst.defId]
                                val sel = slot == selectedSlot
                                Surface(
                                    onClick = { selectedSlot = slot },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) DeepBronze.copy(alpha = 0.55f) else ObsidianCard,
                                    border = BorderStroke(1.2.dp, if (sel) BurnishedGold else ObsidianBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            def?.displayName(lang) ?: inst.defId,
                                            color = def?.rarity?.color ?: TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text("+${inst.enhanceLevel}", color = WarmGoldBright, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }

                        // Right: Transparent Enhancement Table & Gems
                        Surface(
                            modifier = Modifier.weight(1.2f).fillMaxHeight(),
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (equipped != null && eqDef != null) {
                                    val targetLv = (equipped.enhanceLevel + 1).coerceAtMost(10)
                                    val chance = CombatFormulas.effectiveEnhanceChance(targetLv, profile.enhancePity)
                                    val goldCost = CombatFormulas.enhanceGoldCost(targetLv)
                                    Text("${eqDef.displayName(lang)}  +${equipped.enhanceLevel} → +$targetLv", style = MaterialTheme.typography.titleMedium, color = eqDef.rarity.color)
                                    Text(
                                        "${Strings.successChance(lang)}: ${(chance * 100).toInt()}%   •   ${Strings.pityBonus(lang)}: +${profile.enhancePity * 2}%",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = HpGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        Strings.tr(
                                            lang,
                                            "Taş: $stones • Altın: ${goldCost}G • Koruma Tılsımı: $talismans (+7 ve üstü düşmeyi önler)",
                                            "Stones: $stones • Gold: ${goldCost}G • Protection Talismans: $talismans (prevents -1 at +7..+10)"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    if (targetLv >= 7) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = useProtection, onCheckedChange = { useProtection = it })
                                            Text(Strings.useProtection(lang), style = MaterialTheme.typography.bodyMedium, color = WarmGoldBright)
                                        }
                                    }
                                    Button(
                                        onClick = { onEnhance(selectedSlot, useProtection) },
                                        enabled = equipped.enhanceLevel < 10 && stones > 0 && profile.gold >= goldCost,
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enhance_confirm_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg)
                                    ) {
                                        Text("${Strings.enhance(lang)} (+$targetLv)", fontWeight = FontWeight.ExtraBold)
                                    }

                                    HorizontalDivider(color = ObsidianBorder)
                                    Text(
                                        Strings.tr(lang, "Mücevher Soketleri (${equipped.socketedGemIds.size}/${eqDef.sockets})", "Gem Sockets (${equipped.socketedGemIds.size}/${eqDef.sockets})"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AetherCyan
                                    )
                                    if (eqDef.sockets > equipped.socketedGemIds.size && gemsInBag.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                            gemsInBag.forEach { g ->
                                                val gDef = catalog.items[g.defId] ?: return@forEach
                                                OutlinedButton(onClick = { onSocketGem(selectedSlot, g.defId) }, modifier = Modifier.height(36.dp)) {
                                                    Text("+ ${gDef.displayName(lang)}", fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onFuseGems("gem_atk_t1", "gem_atk_t2") },
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Text(Strings.tr(lang, "3x Yakut Taşı I → Yakut Taşı II Birleştir", "Fuse 3x Ruby Gem I → Ruby Gem II"), fontSize = 11.sp, color = WarmGoldBright)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(catalog.recipes, key = { it.id }) { rec ->
                            val outDef = catalog.items[rec.outputItemId] ?: return@items
                            val lifeLv = profile.lifeSkills[rec.skill]?.level ?: 1
                            val ingText = rec.ingredients.joinToString(" + ") { ing ->
                                val have = profile.inventory.filter { it.defId == ing.itemId }.sumOf { it.quantity }
                                val name = catalog.items[ing.itemId]?.displayName(lang) ?: ing.itemId
                                "$name ($have/${ing.qty})"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${outDef.displayName(lang)} x${rec.outputQty}  [${if (lang == Language.TR) rec.skill.nameTr else rec.skill.nameEn} Lv.$lifeLv]",
                                            color = outDef.rarity.color,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(ingText, fontSize = 11.sp, color = TextSecondary)
                                        Text(
                                            Strings.tr(lang, "Kalite: Normal %70 • İyi %25 • Mükemmel %5 • ${rec.goldCost}G", "Quality: Normal 70% • Good 25% • Masterwork 5% • ${rec.goldCost}G"),
                                            fontSize = 10.sp,
                                            color = TextMuted
                                        )
                                    }
                                    Button(
                                        onClick = { onCraft(rec.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Text(Strings.tr(lang, "Üret", "Craft"), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    val shopItems = catalog.items.values.filter { it.buyPrice > 0 }.sortedBy { it.buyPrice }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRepairAll,
                            colors = ButtonDefaults.buttonColors(containerColor = AetherBlue, contentColor = Color.White),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.Handyman, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(Strings.repairAll(lang), fontWeight = FontWeight.Bold)
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(shopItems, key = { it.id }) { item ->
                                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianCard, border = BorderStroke(1.dp, ObsidianBorder)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.displayName(lang), color = item.rarity.color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("Lv.${item.levelReq} • ${item.type.name}", fontSize = 10.sp, color = TextMuted)
                                        }
                                        Button(
                                            onClick = { onBuyItem(item.id) },
                                            enabled = profile.gold >= item.buyPrice,
                                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                            modifier = Modifier.height(42.dp)
                                        ) {
                                            Text("${item.buyPrice} G", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
