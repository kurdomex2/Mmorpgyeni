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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.aethermoor.social.AchievementCatalog
import com.example.ui.theme.*

@Composable
fun DungeonAndMapPanel(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onEnterZone: (String, DungeonDifficulty) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableStateOf(0) } // 0: Dungeon Instance (Screenshot 5 style!), 1: World Map
    var selectedDiff by remember { mutableStateOf(DungeonDifficulty.NORMAL) }

    ModalPanelFrame(
        title = Strings.tr(lang, "Zindanlar & Velmora Dünya Haritası", "Dungeons & Velmora World Map"),
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text(Strings.tr(lang, "Zindan: Kristal Mağara", "Dungeon: Crystal Cave")) })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text(Strings.tr(lang, "Açık Dünya Bölgeleri", "Open World Zones")) })
            }

            if (tab == 0) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Left: Difficulty + Rules
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(Strings.tr(lang, "Kristal Mağara (Lv.10-15)", "Crystal Cave (Lv.10-15)"), style = MaterialTheme.typography.titleLarge, color = RarityEpic)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DungeonDifficulty.entries.forEach { d ->
                                    FilterChip(
                                        selected = selectedDiff == d,
                                        onClick = { selectedDiff = d },
                                        label = { Text(if (lang == Language.TR) d.nameTr else d.nameEn, fontSize = 11.sp) }
                                    )
                                }
                            }
                            Text(
                                Strings.tr(
                                    lang,
                                    "• 3 Ara Boss (Kristal Bekçisi) + Final Boss: Kristal Hükümdar Vaelor\n• Faz 1 (%100-70): Ağır kristal darbeleri\n• Faz 2 (%70-40): Kırılabilir Kristal Kalkan\n• Faz 3 (%40-0): Kristal Fırtınası (kırmızı alanlardan kaç!)\n• Uçuş zindanda kapalıdır.\n• Günlük tam ödül hakkı: ${profile.dailyDungeonRuns} / 3",
                                    "• 3 Mini-Bosses (Crystal Sentinels) + Final Boss: Sovereign Vaelor\n• Phase 1 (100-70%): Heavy crystal slams\n• Phase 2 (70-40%): Breakable Crystal Shield\n• Phase 3 (40-0%): Crystal Tempest (dodge red telegraphs!)\n• Flight is disabled inside instances.\n• Daily full reward runs: ${profile.dailyDungeonRuns} / 3"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Button(
                                onClick = { onEnterZone("crystal_cave", selectedDiff) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enter_crystal_cave_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg)
                            ) {
                                Text(Strings.tr(lang, "ZİNDANA GİR", "ENTER DUNGEON"), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    // Right: Boss Art Card & Loot Preview
                    Surface(
                        modifier = Modifier.weight(0.95f).fillMaxHeight(),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.5.dp, RarityEpic.copy(alpha = 0.8f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_boss_vaelor),
                                contentDescription = "Crystal Sovereign Vaelor",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                Strings.tr(lang, "Kişisel Boss Ganimetleri:", "Personal Boss Drops:"),
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmGoldBright
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("wpn_vaelor_relic", "acc_ring_vaelor", "mat_protect_talisman").forEach { id ->
                                    val def = catalog.items[id] ?: return@forEach
                                    Surface(
                                        color = ObsidianBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, def.rarity.color),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            def.displayName(lang),
                                            fontSize = 9.sp,
                                            color = def.rarity.color,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val openZones = catalog.zones.values.filter { !it.isDungeon }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(openZones, key = { it.id }) { z ->
                        val isCurrent = profile.zoneId == z.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.2.dp, if (isCurrent) AetherCyan else ObsidianBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(z.displayName(lang), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                                    Text(
                                        "Lv.${z.levelRange} • ${z.faction} • " +
                                            if (z.flightAllowed) Strings.tr(lang, "Uçuş Açık", "Flight Allowed") else Strings.tr(lang, "Uçuş Kapalı", "No Flight"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                Button(
                                    onClick = { onEnterZone(z.id, DungeonDifficulty.NORMAL) },
                                    enabled = !isCurrent,
                                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text(
                                        if (isCurrent) Strings.tr(lang, "Buradasın", "Here") else Strings.tr(lang, "Işınlan", "Travel"),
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
fun AchievementsAndSettingsPanel(
    profile: CharacterProfile,
    settings: GameSettings,
    onEquipTitle: (String?) -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSaveNow: () -> Unit,
    onReturnCharSelect: () -> Unit,
    onClose: () -> Unit
) {
    val lang = settings.language
    var tab by remember { mutableStateOf(0) } // 0: Settings, 1: Achievements & Life Skills

    ModalPanelFrame(
        title = Strings.tr(lang, "Ayarlar • Başarımlar • Yaşam Becerileri", "Settings • Achievements • Life Skills"),
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text(Strings.settings(lang)) })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text(Strings.tr(lang, "Başarımlar & Ünvanlar", "Achievements & Titles")) })
            }

            if (tab == 0) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(12.dp), color = ObsidianCard) {
                        Column(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(Strings.tr(lang, "Dil & Performans", "Language & Performance"), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = settings.language == Language.TR, onClick = { onUpdateSettings { it.copy(language = Language.TR) } }, label = { Text("Türkçe") })
                                FilterChip(selected = settings.language == Language.EN, onClick = { onUpdateSettings { it.copy(language = Language.EN) } }, label = { Text("English") })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GraphicsQuality.entries.forEach { gq ->
                                    FilterChip(
                                        selected = settings.graphics == gq,
                                        onClick = { onUpdateSettings { it.copy(graphics = gq) } },
                                        label = { Text(if (lang == Language.TR) gq.nameTr else gq.nameEn, fontSize = 11.sp) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = settings.targetFps == 30, onClick = { onUpdateSettings { it.copy(targetFps = 30) } }, label = { Text("30 FPS") })
                                FilterChip(selected = settings.targetFps == 60, onClick = { onUpdateSettings { it.copy(targetFps = 60) } }, label = { Text("60 FPS") })
                            }
                        }
                    }

                    Surface(modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(12.dp), color = ObsidianCard) {
                        Column(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SwitchRow(Strings.tr(lang, "Pil Tasarrufu Modu (30 FPS)", "Battery Saver Mode (30 FPS)"), settings.batterySaver) { v ->
                                onUpdateSettings { it.copy(batterySaver = v) }
                            }
                            SwitchRow(Strings.tr(lang, "Ses Efektleri (SFX)", "Sound Effects (SFX)"), settings.soundEnabled) { v ->
                                onUpdateSettings { it.copy(soundEnabled = v) }
                            }
                            SwitchRow(Strings.tr(lang, "FPS Göstergesi", "Show FPS Counter"), settings.showFps) { v ->
                                onUpdateSettings { it.copy(showFps = v) }
                            }
                            HorizontalDivider(color = ObsidianBorder)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onSaveNow,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = HpGreen, contentColor = ObsidianBg)
                                ) { Text(Strings.tr(lang, "Kaydet", "Save Now"), fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = onReturnCharSelect,
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) { Text(Strings.tr(lang, "Karakter Değiştir", "Switch Hero"), color = WarmGoldBright) }
                            }
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyColumn(modifier = Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AchievementCatalog.all, key = { it.id }) { ach ->
                            val unlocked = ach.id in profile.unlockedAchievements
                            val active = profile.activeTitleId == ach.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, if (active) BurnishedGold else if (unlocked) HpGreen else ObsidianBorder)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ach.name(lang), color = if (unlocked) WarmGoldBright else TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(ach.desc(lang), color = TextSecondary, fontSize = 10.sp)
                                        Text("${Strings.tr(lang, "Ünvan", "Title")}: ${ach.title(lang)} (+${(ach.statBonusPct * 100).toInt()}%)", color = AetherCyan, fontSize = 10.sp)
                                    }
                                    if (unlocked) {
                                        Button(
                                            onClick = { onEquipTitle(if (active) null else ach.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = if (active) HpGreen else BurnishedGold, contentColor = ObsidianBg),
                                            modifier = Modifier.height(36.dp)
                                        ) { Text(if (active) Strings.tr(lang, "Takılı", "Active") else Strings.tr(lang, "Tak", "Equip"), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                        }
                    }

                    // Life skills 1-100 summary
                    Surface(modifier = Modifier.weight(0.8f).fillMaxHeight(), shape = RoundedCornerShape(12.dp), color = ObsidianCard) {
                        Column(modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(Strings.tr(lang, "Yaşam Becerileri (1-100)", "Life Skills (1-100)"), style = MaterialTheme.typography.titleMedium, color = AetherCyan)
                            LifeSkillType.entries.forEach { ls ->
                                val prog = profile.lifeSkills[ls] ?: LifeSkillProgress()
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (lang == Language.TR) ls.nameTr else ls.nameEn, color = TextPrimary, fontSize = 12.sp)
                                    Text("Lv.${prog.level} (${prog.xp} XP)", color = WarmGoldBright, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
