package com.example.aethermoor.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.aethermoor.core.*
import com.example.aethermoor.data.CharacterProfile
import com.example.aethermoor.net.ServerShardInfo
import com.example.aethermoor.world.drawHeroChibiSprite
import com.example.ui.theme.*

@Composable
fun TitleServerScreen(
    servers: List<ServerShardInfo>,
    selectedServerId: String,
    language: Language,
    onSelectServer: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onEnter: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_title_backdrop),
            contentDescription = "Velmora open world vista",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xD90B101D), Color(0x660B101D), Color(0xCC0B101D))
                    )
                )
        )

        // Language switch top-right
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onToggleLanguage,
                label = { Text(if (language == Language.TR) "TR / EN" else "EN / TR", fontWeight = FontWeight.Bold) },
                leadingIcon = { Icon(Icons.Default.Language, contentDescription = "Language", tint = BurnishedGold) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = ObsidianPanel,
                    labelColor = TextPrimary
                ),
                modifier = Modifier.testTag("language_toggle_button")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Title Branding
            Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = DeepBronze.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Text(
                        text = Strings.manualCombatBadge(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "AETHERMOOR",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                    color = WarmGoldBright
                )
                Text(
                    text = Strings.tr(
                        language,
                        "Velmora'nın açık dünyasına adım at. Otomatik savaş yok — kılıç, büyü, uçan binek ve yetenekle güçlen.",
                        "Enter the seamless world of Velmora. No auto-battle — master manual combat, pets, flying mounts, and dungeons."
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary.copy(alpha = 0.9f),
                    modifier = Modifier.widthIn(max = 420.dp)
                )
            }

            // Right Server Picker Card
            Surface(
                modifier = Modifier
                    .weight(0.9f)
                    .widthIn(max = 360.dp),
                shape = RoundedCornerShape(16.dp),
                color = ObsidianPanel,
                border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.75f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = Strings.selectServer(language),
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmGoldBright
                    )
                    servers.forEach { srv ->
                        val selected = srv.id == selectedServerId
                        Surface(
                            onClick = { onSelectServer(srv.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) DeepBronze.copy(alpha = 0.55f) else ObsidianCard,
                            border = BorderStroke(1.5.dp, if (selected) BurnishedGold else ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("server_card_${srv.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(srv.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        if (language == Language.TR) srv.statusTr else srv.statusEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HpGreen
                                    )
                                }
                                Text("${srv.pingMs} ms", style = MaterialTheme.typography.labelMedium, color = AetherCyan)
                            }
                        }
                    }

                    Button(
                        onClick = onEnter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("enter_velmora_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(Strings.play(language), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterSelectScreen(
    characters: List<CharacterProfile>,
    serverId: String,
    language: Language,
    onBack: () -> Unit,
    onPlayCharacter: (CharacterProfile) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onCreateNew: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_char_create_bg),
            contentDescription = "Character select stage",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(modifier = Modifier.fillMaxSize().background(Color(0xB30D1220)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .background(ObsidianPanel, CircleShape)
                        .border(1.dp, BurnishedGold, CircleShape)
                        .testTag("char_select_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WarmGoldBright)
                }
                Column {
                    Text(Strings.characterSelect(language), style = MaterialTheme.typography.headlineMedium, color = WarmGoldBright)
                    Text(serverId.uppercase(), style = MaterialTheme.typography.labelMedium, color = AetherCyan)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (slot in 0 until 3) {
                    val profile = characters.getOrNull(slot)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianPanel,
                        border = BorderStroke(1.5.dp, if (profile != null) BurnishedGold.copy(alpha = 0.8f) else ObsidianBorder)
                    ) {
                        if (profile == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { onCreateNew() }
                                    .padding(16.dp)
                                    .testTag("create_slot_$slot"),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = "Create", tint = BurnishedGold, modifier = Modifier.size(48.dp))
                                Spacer(Modifier.height(10.dp))
                                Text(Strings.createCharacter(language), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                                Text("Slot ${slot + 1} / 3", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (profile.faction == Faction.SOLARI) SolariGold.copy(alpha = 0.25f) else LunariViolet.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            if (language == Language.TR) profile.faction.nameTr else profile.faction.nameEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (profile.faction == Faction.SOLARI) SolariGold else LunariViolet,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text("Lv.${profile.level}", style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                                }

                                // Live Chibi Preview
                                Canvas(modifier = Modifier.size(96.dp)) {
                                    drawHeroChibiSprite(
                                        pos = Offset(size.width / 2f, size.height * 0.85f),
                                        heroClass = profile.heroClass,
                                        faction = profile.faction,
                                        race = profile.race,
                                        hairColor = Color(profile.hairColorHex),
                                        skinToneIndex = profile.skinToneIndex,
                                        facingX = 1f,
                                        attackSwing = false,
                                        scale = 1.35f
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(profile.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(
                                        "${profile.race.nameTr} • ${profile.heroClass.nameTr}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AetherCyan
                                    )
                                    Text(
                                        "${profile.gold} G",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = XpGold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onPlayCharacter(profile) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("play_character_$slot"),
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(Strings.play(language), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = { onDeleteCharacter(profile.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(HpCrimson.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = Strings.delete(language), tint = HpCrimson)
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

@Composable
fun CharacterCreateScreen(
    language: Language,
    onBack: () -> Unit,
    onCreate: (String, Faction, Race, HeroClass, Long, Int) -> Unit
) {
    var faction by remember { mutableStateOf(Faction.SOLARI) }
    var race by remember { mutableStateOf(Race.FENN) }
    var heroClass by remember { mutableStateOf(HeroClass.VANGUARD) }
    var heroName by remember { mutableStateOf("") }
    val hairPalette = listOf(0xFFF3D08AL, 0xFF3A2D28L, 0xFFD94F38L, 0xFF5C6BC0L, 0xFF3CE5E0L, 0xFFECEFF1L)
    var hairColorHex by remember { mutableStateOf(hairPalette[0]) }
    var skinToneIndex by remember { mutableStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_char_create_bg),
            contentDescription = "Character creation backdrop",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(modifier = Modifier.fillMaxSize().background(Color(0x550C1220)))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT PANEL: Faction, Race, Class (World-of-Prandis-inspired dark slate + gold trim)
            Surface(
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianPanel,
                border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WarmGoldBright)
                        }
                        Text(Strings.faction(language), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Faction.entries.forEach { f ->
                            val sel = f == faction
                            Surface(
                                onClick = { faction = f },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("faction_${f.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) (if (f == Faction.SOLARI) SolariGold.copy(alpha = 0.3f) else LunariViolet.copy(alpha = 0.3f)) else ObsidianCard,
                                border = BorderStroke(1.5.dp, if (sel) BurnishedGold else ObsidianBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                    Text(
                                        if (language == Language.TR) f.nameTr else f.nameEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (sel) WarmGoldBright else TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Text(Strings.race(language), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Race.entries.forEach { r ->
                            val sel = r == race
                            Surface(
                                onClick = { race = r },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("race_${r.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) DeepBronze.copy(alpha = 0.6f) else ObsidianCard,
                                border = BorderStroke(1.5.dp, if (sel) BurnishedGold else ObsidianBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(r.nameTr, style = MaterialTheme.typography.labelMedium, color = if (sel) WarmGoldBright else TextSecondary)
                                }
                            }
                        }
                    }

                    Text(Strings.heroClass(language), style = MaterialTheme.typography.titleMedium, color = WarmGoldBright)
                    val classes = HeroClass.entries
                    for (row in 0 until 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 3) {
                                val hc = classes[row * 3 + col]
                                val sel = hc == heroClass
                                Surface(
                                    onClick = { heroClass = hc },
                                    modifier = Modifier.weight(1f).height(56.dp).testTag("class_${hc.name.lowercase()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) DeepBronze.copy(alpha = 0.7f) else ObsidianCard,
                                    border = BorderStroke(1.5.dp, if (sel) BurnishedGold else ObsidianBorder)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(4.dp)
                                    ) {
                                        Icon(classIcon(hc), contentDescription = hc.nameEn, tint = if (sel) WarmGoldBright else TextSecondary, modifier = Modifier.size(20.dp))
                                        Text(hc.nameEn, style = MaterialTheme.typography.labelSmall, color = if (sel) WarmGoldBright else TextSecondary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CENTER STAGE: Hero Pedestal Preview + Appearance + Name Input + Create CTA
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = ObsidianPanel,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (faction == Faction.SOLARI) SolariGold else LunariViolet)
                ) {
                    Text(
                        text = "${if (language == Language.TR) faction.nameTr else faction.nameEn} • ${race.nameTr} ${heroClass.nameEn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmGoldBright,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                // Live animated hero preview standing in the sunlit meadow
                Canvas(modifier = Modifier.size(160.dp)) {
                    drawHeroChibiSprite(
                        pos = Offset(size.width / 2f, size.height * 0.86f),
                        heroClass = heroClass,
                        faction = faction,
                        race = race,
                        hairColor = Color(hairColorHex),
                        skinToneIndex = skinToneIndex,
                        facingX = 1f,
                        attackSwing = false,
                        scale = 2.0f
                    )
                }

                // Hair & Skin Swatches + Name + Create
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.widthIn(max = 260.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        hairPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (hairColorHex == hex) 2.5.dp else 1.dp, if (hairColorHex == hex) WarmGoldBright else Color.White.copy(alpha = 0.4f), CircleShape)
                                    .clickable { hairColorHex = hex }
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = { skinToneIndex = (skinToneIndex + 1) % 4 },
                            modifier = Modifier.size(28.dp).background(ObsidianPanel, CircleShape)
                        ) {
                            Icon(Icons.Default.Face, contentDescription = "Skin tone", tint = WarmGoldBright, modifier = Modifier.size(16.dp))
                        }
                    }

                    OutlinedTextField(
                        value = heroName,
                        onValueChange = { if (it.length <= 12) heroName = it },
                        placeholder = { Text(Strings.enterName(language), color = TextMuted, fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("hero_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianPanel,
                            unfocusedContainerColor = ObsidianPanel,
                            focusedBorderColor = BurnishedGold,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            val finalName = heroName.trim().ifEmpty { "AetherHero" }
                            onCreate(finalName, faction, race, heroClass, hairColorHex, skinToneIndex)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_hero_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(Strings.createCharacter(language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // RIGHT PANEL: Class Lore, Resource System, Bonuses
            Surface(
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianPanel,
                border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(heroClass.nameEn, style = MaterialTheme.typography.headlineMedium, color = WarmGoldBright)
                    Text(
                        if (language == Language.TR) heroClass.roleTr else heroClass.roleEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = AetherCyan
                    )
                    Text(
                        if (language == Language.TR) heroClass.loreTr else heroClass.loreEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    HorizontalDivider(color = ObsidianBorder)
                    InfoBonusRow(
                        Strings.tr(language, "Kaynak Sistemi", "Resource"),
                        if (language == Language.TR) heroClass.resourceType.nameTr else heroClass.resourceType.nameEn,
                        FuryAmber
                    )
                    InfoBonusRow(
                        Strings.tr(language, "Silah", "Weapon"),
                        if (language == Language.TR) heroClass.weaponTr else heroClass.weaponEn,
                        TextPrimary
                    )
                    InfoBonusRow(
                        Strings.tr(language, "Başlangıç Peti", "Starter Pet"),
                        if (faction == Faction.SOLARI) Strings.tr(language, "Kum Fennek (Her Zaman Aktif)", "Sand Fennec (Always Active)")
                        else Strings.tr(language, "Gölge Yavrusu (Her Zaman Aktif)", "Shadow Cub (Always Active)"),
                        HpGreen
                    )
                    InfoBonusRow(
                        Strings.tr(language, "Irk Bonusu", "Racial Bonus"),
                        if (language == Language.TR) race.bonusTr else race.bonusEn,
                        WarmGoldBright
                    )
                    InfoBonusRow(
                        Strings.tr(language, "Blok Statı", "Block Stat"),
                        "+${((0.05f + heroClass.classBlockBonus + race.blockBonus) * 100).toInt()}% (-%40 Hasar)",
                        AetherCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBonusRow(label: String, value: String, valueColor: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}

fun classIcon(hc: HeroClass): ImageVector = when (hc) {
    HeroClass.VANGUARD -> Icons.Default.FlashOn
    HeroClass.WARDEN -> Icons.Default.Shield
    HeroClass.RANGER -> Icons.Default.GpsFixed
    HeroClass.SHADE -> Icons.Default.Bolt
    HeroClass.ARCANIST -> Icons.Default.AutoAwesome
    HeroClass.CLERIC -> Icons.Default.Healing
}
