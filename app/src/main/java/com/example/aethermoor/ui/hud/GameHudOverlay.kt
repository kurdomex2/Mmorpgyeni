package com.example.aethermoor.ui.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.aethermoor.combat.CombatFormulas
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.aethermoor.engine.*
import com.example.aethermoor.entity.MobAiState
import com.example.aethermoor.entity.MobEntity
import com.example.aethermoor.social.*
import com.example.ui.theme.*
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameHudOverlay(
    state: GameUiState,
    catalog: GameCatalog,
    onJoystick: (Float, Float) -> Unit,
    onBasicAttack: () -> Unit,
    onSkillCast: (Int) -> Unit,
    onDodge: () -> Unit,
    onCycleTarget: () -> Unit,
    onToggleMount: () -> Unit,
    onFlightControl: (ascend: Boolean?, descend: Boolean?, boost: Boolean?) -> Unit,
    onQuickPotion: () -> Unit,
    onInteract: () -> Unit,
    onAutoWalkQuest: (String) -> Unit,
    onStopAutoWalk: () -> Unit,
    onToggleQuestTracker: () -> Unit,
    onOpenModal: (HudModal) -> Unit,
    onOpenSocialTab: (Int) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onCycleCameraAngle: () -> Unit,
    onQuickTravelWorldBoss: () -> Unit,
    onLeaveArena: () -> Unit,
    onToggleChat: () -> Unit,
    onSendChat: (ChatChannel, String) -> Unit,
    onTriggerEmote: (HeroEmote) -> Unit,
    onAcceptQuest: (String) -> Unit,
    onTurnInQuest: (String) -> Unit,
    onCloseDialogue: () -> Unit,
    onHookFish: () -> Unit,
    onCancelFish: () -> Unit,
    onRespawnAltar: () -> Unit,
    onRespawnCharm: () -> Unit
) {
    val profile = state.activeProfile ?: return
    val stats = state.derivedStats ?: return
    val world = state.world
    val lang = state.settings.language
    val targetMob = world.mobs.find { it.uid == world.targetMobUid && it.state != MobAiState.DEAD }
    val classSkills = catalog.skillsByClass[profile.heroClass].orEmpty()
    val potionCount = profile.inventory.filter { it.defId == "potion_hp_small" || it.defId == "potion_hp_medium" }.sumOf { it.quantity }
    val selectedMount = profile.selectedMountId?.let { catalog.mounts[it] }
    val unreadMailCount = profile.social.mail.count { !it.claimed }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // --- TOP-LEFT: Hero Portrait + HP/Resource + Collapsible Quest Tracker ---
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeroUnitFrame(
                profile = profile,
                stats = stats,
                world = world,
                lang = lang,
                onClickPortrait = { onOpenModal(HudModal.CHARACTER_BAG) }
            )
            QuestTrackerBox(
                profile = profile,
                catalog = catalog,
                lang = lang,
                expanded = state.questTrackerExpanded,
                autoWalkActive = world.autoWalk != null,
                onToggle = onToggleQuestTracker,
                onTapQuest = onAutoWalkQuest,
                onStopAutoWalk = onStopAutoWalk,
                onOpenQuestLog = { onOpenModal(HudModal.QUESTS) }
            )
        }

        // --- TOP-CENTER: Target Frame, Arena/World Boss Banner & Toast Notification ---
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (targetMob != null) {
                TargetUnitFrame(
                    mob = targetMob,
                    distanceM = hypot(targetMob.x - world.playerX, targetMob.y - world.playerY),
                    lang = lang
                )
            } else if (world.isPvpArena) {
                Surface(
                    color = ObsidianPanel,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, HpCrimson)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (lang == Language.TR) {
                                world.arenaResultTr ?: "1v1 KOLEZYUM • ELO ${profile.social.arena.elo}"
                            } else {
                                world.arenaResultEn ?: "1v1 COLOSSEUM • ELO ${profile.social.arena.elo}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Strings.tr(lang, "Çık", "Exit"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(BurnishedGold)
                                .clickable { onLeaveArena() }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("leave_arena_button")
                        )
                    }
                }
            } else if (world.worldBossAlive && world.zone?.id != "crimson_canyon" && world.zone?.isDungeon != true) {
                Surface(
                    onClick = onQuickTravelWorldBoss,
                    color = Color(0xCC2A1216),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFFFF7043)),
                    modifier = Modifier.testTag("world_boss_alert_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.Whatshot, contentDescription = null, tint = Color(0xFFFF8A65), modifier = Modifier.size(14.dp))
                        Text(
                            Strings.tr(lang, "Dünya Bossu: Ignisrex Aktif! (Işınlan)", "World Boss: Ignisrex Live! (Travel)"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFCCBC)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = state.toast != null) {
                state.toast?.let { toast ->
                    Surface(
                        color = ObsidianPanel,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Text(
                            text = if (lang == Language.TR) toast.textTr else toast.textEn,
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmGoldBright,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // --- TOP-RIGHT: Circular Minimap + Camera Zoom/Angle Pill + Quick Action Menu + FPS ---
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Quick Icon Rows beside Minimap
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniHudIcon(Icons.Default.Backpack, Strings.bag(lang), "hud_bag_button") { onOpenModal(HudModal.CHARACTER_BAG) }
                    MiniHudIcon(Icons.Default.AutoFixHigh, Strings.skills(lang), "hud_skills_button") { onOpenModal(HudModal.SKILLS) }
                    MiniHudIcon(Icons.Default.Build, Strings.craftEnhance(lang), "hud_craft_button") { onOpenModal(HudModal.ENHANCE_CRAFT_SHOP) }
                    MiniHudIcon(Icons.Default.Pets, Strings.petsMounts(lang), "hud_pets_button") { onOpenModal(HudModal.PETS_MOUNTS) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniHudIcon(Icons.Default.EmojiEvents, Strings.tr(lang, "PvP Arena", "PvP Arena"), "hud_arena_button") { onOpenSocialTab(0) }
                    MiniHudIcon(Icons.Default.Groups, Strings.tr(lang, "Lonca", "Guild"), "hud_guild_button") { onOpenSocialTab(1) }
                    MiniHudIcon(Icons.Default.Storefront, Strings.tr(lang, "Müzayede", "Auction"), "hud_auction_button") { onOpenSocialTab(2) }
                    MiniHudIcon(Icons.Default.Mail, Strings.tr(lang, "Posta", "Mail"), "hud_mail_button", badgeCount = unreadMailCount) { onOpenSocialTab(3) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.settings.showFps) {
                        Surface(color = ObsidianPanel, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "${world.fps} FPS • ${if (world.mountFlight.isFlying) "ALT ${world.mountFlight.altitudeMeters.toInt()}m" else "GS ${stats.gearScore}"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    MiniHudIcon(Icons.Default.Castle, Strings.dungeon(lang), "hud_dungeon_button") { onOpenModal(HudModal.DUNGEON_MAP) }
                    MiniHudIcon(Icons.Default.Settings, Strings.settings(lang), "hud_settings_button") { onOpenModal(HudModal.ACHIEVEMENTS_SETTINGS) }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CircularMinimap(
                    world = world,
                    lang = lang,
                    onClickMap = { onOpenModal(HudModal.DUNGEON_MAP) }
                )
                CameraControlPill(
                    camera = state.camera,
                    lang = lang,
                    onZoomOut = onZoomOut,
                    onCycleAngle = onCycleCameraAngle,
                    onZoomIn = onZoomIn
                )
            }
        }

        // --- BOTTOM-LEFT: Virtual Joystick + XP Bar & Currency ---
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VirtualJoystick(
                onMove = onJoystick,
                modifier = Modifier.padding(start = 8.dp)
            )
            // Bottom XP & Gold Strip
            val needXp = CombatFormulas.xpForNextLevel(profile.level).coerceAtLeast(1L)
            val xpPct = ((profile.xp.toFloat() / needXp) * 100f).coerceIn(0f, 99.9f)
            Surface(
                color = ObsidianPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("XP ${String.format("%.1f", xpPct)}%", style = MaterialTheme.typography.labelSmall, color = XpGold)
                    Text("${profile.gold} G", style = MaterialTheme.typography.labelSmall, color = WarmGoldBright)
                    Text("${profile.diamonds} ◆", style = MaterialTheme.typography.labelSmall, color = AetherCyan)
                }
            }
        }

        // --- BOTTOM-CENTER: Context Interaction Prompt, Flight Stamina & Collapsible Chat/Emotes ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (world.mountFlight.isMounted && selectedMount?.canFly == true) {
                FlightStaminaBar(
                    stamina = world.mountFlight.flightStamina,
                    maxStamina = world.mountFlight.maxFlightStamina,
                    altitude = world.mountFlight.altitudeMeters,
                    lang = lang
                )
            }
            world.nearbyInteraction?.let { near ->
                Button(
                    onClick = onInteract,
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp).testTag("interact_button")
                ) {
                    val icon = when (near.kind) {
                        "FISH" -> Icons.Default.Phishing
                        "ORE" -> Icons.Default.Hardware
                        "HERB" -> Icons.Default.Eco
                        "PORTAL" -> Icons.Default.Explore
                        "SKY_CHEST" -> Icons.Default.Inventory2
                        else -> Icons.Default.Chat
                    }
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (lang == Language.TR) near.labelTr else near.labelEn, fontWeight = FontWeight.Bold)
                }
            }
            ChatAndEmoteHudStrip(
                messages = state.chatMessages,
                expanded = state.chatExpanded,
                lang = lang,
                onToggleExpand = onToggleChat,
                onSend = onSendChat,
                onEmote = onTriggerEmote
            )
        }

        // --- BOTTOM-RIGHT: Manual Combat Radial Cluster OR Flight Controls ---
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(258.dp, 224.dp)
        ) {
            // Utility row top of combat cluster: Target, Potion, Mount
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RoundActionButton(
                    size = 44.dp,
                    borderColor = AetherCyan,
                    bgColor = ObsidianPanel,
                    onClick = onCycleTarget,
                    tag = "target_cycle_button"
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Target", tint = AetherCyan, modifier = Modifier.size(20.dp))
                }
                RoundActionButton(
                    size = 44.dp,
                    borderColor = HpCrimson,
                    bgColor = ObsidianPanel,
                    onClick = onQuickPotion,
                    tag = "quick_potion_button"
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.LocalDrink, contentDescription = "Potion", tint = HpCrimson, modifier = Modifier.size(16.dp))
                        Text("$potionCount", fontSize = 9.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                RoundActionButton(
                    size = 44.dp,
                    borderColor = if (world.mountFlight.isMounted) StaminaMint else BurnishedGold,
                    bgColor = if (world.mountFlight.isMounted) DeepBronze else ObsidianPanel,
                    onClick = onToggleMount,
                    tag = "mount_toggle_button"
                ) {
                    Icon(
                        if (selectedMount?.canFly == true) Icons.Default.FlightTakeoff else Icons.Default.DirectionsRun,
                        contentDescription = Strings.mount(lang),
                        tint = if (world.mountFlight.isMounted) StaminaMint else WarmGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (world.mountFlight.isMounted && selectedMount?.canFly == true && world.zone?.flightAllowed == true) {
                // Flight Control Cluster: Ascend, Descend, Boost
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 8.dp, end = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldControlButton(
                            label = Strings.ascend(lang),
                            icon = Icons.Default.KeyboardArrowUp,
                            color = AetherCyan,
                            tag = "flight_ascend_button",
                            onPressChange = { onFlightControl(it, null, null) }
                        )
                        HoldControlButton(
                            label = Strings.descend(lang),
                            icon = Icons.Default.KeyboardArrowDown,
                            color = LunariViolet,
                            tag = "flight_descend_button",
                            onPressChange = { onFlightControl(null, it, null) }
                        )
                    }
                    HoldControlButton(
                        label = Strings.boost(lang),
                        icon = Icons.Default.Bolt,
                        color = BurnishedGold,
                        tag = "flight_boost_button",
                        onPressChange = { onFlightControl(null, null, it) }
                    )
                }
            } else {
                // Radial Manual Combat Cluster (Big Basic Attack + 6 Skills + Ultimate + Dodge)
                // Big Central Basic Attack Button
                RoundActionButton(
                    size = 74.dp,
                    borderColor = BurnishedGold,
                    bgColor = DeepBronze.copy(alpha = 0.85f),
                    onClick = onBasicAttack,
                    tag = "basic_attack_button",
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-10).dp, y = (-10).dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Gavel, contentDescription = "Attack", tint = WarmGoldBright, modifier = Modifier.size(26.dp))
                        Text(
                            if (world.comboStep > 0) "x${world.comboStep}" else "ATK",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WarmGoldBright
                        )
                    }
                }

                // Dodge Roll Button (bottom-left of cluster)
                val dodgeCd = world.dodgeCooldown
                RoundActionButton(
                    size = 48.dp,
                    borderColor = if (dodgeCd <= 0f) AetherCyan else ObsidianBorder,
                    bgColor = ObsidianPanel,
                    onClick = onDodge,
                    tag = "dodge_button",
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-98).dp, y = (-8).dp)
                ) {
                    if (dodgeCd > 0f) {
                        Text(String.format("%.1f", dodgeCd), fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.DoubleArrow, contentDescription = Strings.dodge(lang), tint = AetherCyan, modifier = Modifier.size(22.dp))
                    }
                }

                // Arc of 6 Skills + Ultimate
                val skillPositions = listOf(
                    Offset(-154f, -12f),  // Slot 0
                    Offset(-144f, -68f),  // Slot 1
                    Offset(-108f, -114f), // Slot 2
                    Offset(-54f, -132f),  // Slot 3
                    Offset(-4f, -104f),   // Slot 4
                    Offset(-92f, -64f),   // Slot 5
                    Offset(-196f, -68f)   // Slot 6 (Ultimate)
                )
                classSkills.take(7).forEachIndexed { idx, sk ->
                    val pos = skillPositions[idx]
                    val unlocked = profile.level >= sk.unlockLevel
                    val cd = world.skillCooldowns[sk.id] ?: 0f
                    val isUlt = idx == 6
                    SkillRadialButton(
                        skill = sk,
                        unlocked = unlocked,
                        cooldownRemaining = cd,
                        isUlt = isUlt,
                        onClick = { onSkillCast(sk.slotIndex) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = pos.x.dp, y = pos.y.dp)
                            .testTag("skill_slot_$idx")
                    )
                }
            }
        }

        // --- FISHING MINI-GAME OVERLAY ---
        if (world.fishingState.active) {
            FishingMiniGameOverlay(
                cursorPos = world.fishingState.cursorPos,
                targetCenter = world.fishingState.targetCenter,
                targetHalf = world.fishingState.targetHalfWidth,
                lang = lang,
                onHook = onHookFish,
                onCancel = onCancelFish,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // --- NPC DIALOGUE OVERLAY ---
        state.activeDialogue?.let { dlg ->
            NpcDialogueOverlay(
                dialogue = dlg,
                lang = lang,
                onAccept = onAcceptQuest,
                onTurnIn = onTurnInQuest,
                onOpenShop = { onCloseDialogue(); onOpenModal(HudModal.ENHANCE_CRAFT_SHOP) },
                onOpenMounts = { onCloseDialogue(); onOpenModal(HudModal.PETS_MOUNTS) },
                onClose = onCloseDialogue,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // --- DEATH RESPAWN OVERLAY ---
        if (world.isDead) {
            DeathRespawnOverlay(
                lang = lang,
                hasCharm = profile.inventory.any { it.defId == "item_revive_charm" },
                onAltar = onRespawnAltar,
                onCharm = onRespawnCharm,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun HeroUnitFrame(
    profile: CharacterProfile,
    stats: DerivedStats,
    world: WorldRenderSnapshot,
    lang: Language,
    onClickPortrait: () -> Unit
) {
    Surface(
        onClick = onClickPortrait,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianPanel,
        border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.8f)),
        modifier = Modifier.testTag("hero_unit_frame")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(46.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_avatar_hero),
                    contentDescription = "Hero portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(2.dp, BurnishedGold, CircleShape)
                )
                Surface(
                    color = ObsidianBg,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, WarmGoldBright),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        "${profile.level}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmGoldBright,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Column(modifier = Modifier.width(152.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(profile.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(profile.heroClass.nameEn, style = MaterialTheme.typography.labelSmall, color = AetherCyan)
                }
                // HP Bar
                HudProgressBar(
                    current = world.hp.toFloat(),
                    max = world.maxHp.toFloat(),
                    barColor = HpCrimson,
                    label = "${world.hp} / ${world.maxHp}"
                )
                // Resource Bar
                val resColor = when (profile.heroClass.resourceType) {
                    ResourceType.FURY -> FuryAmber
                    ResourceType.BASTION -> AetherBlue
                    ResourceType.FOCUS -> HpGreen
                    ResourceType.COMBO -> LunariViolet
                    ResourceType.MANA -> MpAzure
                }
                HudProgressBar(
                    current = world.resource,
                    max = world.maxResource,
                    barColor = resColor,
                    label = "${if (lang == Language.TR) profile.heroClass.resourceType.nameTr else profile.heroClass.resourceType.nameEn} ${world.resource.toInt()}"
                )
            }
        }
    }
}

@Composable
private fun HudProgressBar(current: Float, max: Float, barColor: Color, label: String) {
    val pct = (current / max.coerceAtLeast(1f)).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(13.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0A0E17))
            .border(0.8.dp, ObsidianBorder, RoundedCornerShape(4.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(pct)
                .background(Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.85f), barColor)))
        )
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun QuestTrackerBox(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    expanded: Boolean,
    autoWalkActive: Boolean,
    onToggle: () -> Unit,
    onTapQuest: (String) -> Unit,
    onStopAutoWalk: () -> Unit,
    onOpenQuestLog: () -> Unit
) {
    val tracked = profile.quests.values
        .filter { it.state == "ACTIVE" || it.state == "READY_TURN_IN" }
        .take(3)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianPanel.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.width(208.dp)
    ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onOpenQuestLog() }
                ) {
                    Icon(Icons.Default.Assignment, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.quests(lang), style = MaterialTheme.typography.labelSmall, color = WarmGoldBright)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (autoWalkActive) {
                        Text(
                            Strings.stopWalk(lang),
                            fontSize = 9.sp,
                            color = HpCrimson,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(HpCrimson.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .clickable { onStopAutoWalk() }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle tracker",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp).clickable { onToggle() }
                    )
                }
            }
            if (expanded) {
                if (tracked.isEmpty()) {
                    Text(
                        Strings.tr(lang, "NPC ile konuşarak yeni görev al", "Talk to NPCs for new quests"),
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                } else {
                    tracked.forEach { qp ->
                        val def = catalog.quests.find { it.id == qp.questId } ?: return@forEach
                        val isReady = qp.state == "READY_TURN_IN"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ObsidianCard.copy(alpha = 0.7f))
                                .clickable { onTapQuest(qp.questId) }
                                .padding(5.dp)
                        ) {
                            Text(
                                text = (if (isReady) "[?] " else "[!] ") + def.title(lang),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isReady) HpGreen else WarmGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isReady) Strings.tr(lang, "Teslim et (Dokun: Oto-Yürü)", "Turn in (Tap: Auto-Walk)")
                                else "${qp.progress}/${def.requiredCount} • ${Strings.autoWalk(lang)}",
                                fontSize = 9.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetUnitFrame(mob: MobEntity, distanceM: Float, lang: Language) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianPanel,
        border = BorderStroke(1.5.dp, if (mob.isBoss) RarityEpic else if (mob.isElite) RarityLegendary else HpCrimson),
        modifier = Modifier.width(236.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Lv.${mob.level} ${if (lang == Language.TR) mob.nameTr else mob.nameEn}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (mob.isBoss) RarityEpic else WarmGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text("${distanceM.roundToInt()}m", style = MaterialTheme.typography.labelSmall, color = AetherCyan)
            }
            HudProgressBar(
                current = mob.hp.toFloat(),
                max = mob.maxHp.toFloat(),
                barColor = if (mob.isBoss) RarityEpic else HpCrimson,
                label = "${mob.hp} / ${mob.maxHp}" + if (mob.bossShieldHp > 0) " (+${mob.bossShieldHp})" else ""
            )
            if (mob.statusEffects.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    mob.statusEffects.take(4).forEach { ef ->
                        Surface(color = ObsidianCard, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                "${if (lang == Language.TR) ef.type.nameTr else ef.type.nameEn} ${ef.remainingSec.toInt()}s",
                                fontSize = 8.sp,
                                color = AetherCyan,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularMinimap(
    world: WorldRenderSnapshot,
    lang: Language,
    onClickMap: () -> Unit
) {
    val zone = world.zone
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Color(0xDD131B2E))
                .border(2.dp, BurnishedGold, CircleShape)
                .clickable { onClickMap() }
                .testTag("minimap_button")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (zone == null) return@Canvas
                val cx = size.width / 2f
                val cy = size.height / 2f
                val scale = size.width / 80f

                // Portals (Cyan)
                zone.portals.forEach { pt ->
                    val px = cx + (pt.x - world.playerX) * scale
                    val py = cy + (pt.y - world.playerY) * scale
                    if (hypot(px - cx, py - cy) < size.width * 0.45f) {
                        drawCircle(AetherCyan, 4f, Offset(px, py))
                    }
                }
                // NPCs (Gold)
                zone.npcs.forEach { npc ->
                    val px = cx + (npc.x - world.playerX) * scale
                    val py = cy + (npc.y - world.playerY) * scale
                    if (hypot(px - cx, py - cy) < size.width * 0.45f) {
                        drawCircle(WarmGoldBright, 3.5f, Offset(px, py))
                    }
                }
                // Mobs (Red/Purple)
                world.mobs.filter { it.state != MobAiState.DEAD }.forEach { mob ->
                    val px = cx + (mob.x - world.playerX) * scale
                    val py = cy + (mob.y - world.playerY) * scale
                    if (hypot(px - cx, py - cy) < size.width * 0.45f) {
                        drawCircle(if (mob.isBoss) RarityEpic else HpCrimson, if (mob.isBoss) 4.5f else 2.6f, Offset(px, py))
                    }
                }
                // Player Center Dot (Green)
                drawCircle(HpGreen, 4.5f, Offset(cx, cy))
                drawCircle(Color.White, 4.5f, Offset(cx, cy), style = Stroke(1.5f))
            }
        }
        if (zone != null) {
            Text(
                text = "${zone.displayName(lang).take(16)} (${world.playerX.toInt()},${world.playerY.toInt()})",
                fontSize = 9.sp,
                color = WarmGoldBright,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 46f

    Box(
        modifier = modifier
            .size(116.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadius) Offset(raw.x / dist * maxRadius, raw.y / dist * maxRadius) else raw
                        knobOffset = clamped
                        onMove(clamped.x / maxRadius, clamped.y / maxRadius)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color(0x55121A2C), radius = 52f, center = center)
            drawCircle(BurnishedGold.copy(alpha = 0.55f), radius = 52f, center = center, style = Stroke(2.5f))
            drawCircle(
                brush = Brush.radialGradient(listOf(WarmGoldBright.copy(alpha = 0.8f), DeepBronze.copy(alpha = 0.9f))),
                radius = 23f,
                center = center + knobOffset
            )
        }
    }
}

@Composable
private fun SkillRadialButton(
    skill: SkillDefinition,
    unlocked: Boolean,
    cooldownRemaining: Float,
    isUlt: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val size = if (isUlt) 52.dp else 48.dp
    val col = Color(skill.colorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (unlocked) ObsidianPanel else Color(0xCC0D111A))
            .border(if (isUlt) 2.2.dp else 1.6.dp, if (unlocked && cooldownRemaining <= 0f) col else ObsidianBorder, CircleShape)
            .clickable(enabled = unlocked) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (!unlocked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TextMuted, modifier = Modifier.size(14.dp))
                Text("Lv.${skill.unlockLevel}", fontSize = 8.sp, color = TextMuted)
            }
        } else {
            // Color accent fill
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(col.copy(alpha = if (cooldownRemaining > 0f) 0.12f else 0.30f))
            )
            if (cooldownRemaining > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pct = (cooldownRemaining / skill.cooldown.coerceAtLeast(0.5f)).coerceIn(0f, 1f)
                    drawArc(
                        color = Color(0xBB000000),
                        startAngle = -90f,
                        sweepAngle = 360f * pct,
                        useCenter = true,
                        size = Size(this.size.width, this.size.height)
                    )
                }
                Text(
                    String.format("%.1f", cooldownRemaining),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        skill.nameEn.take(4).uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    if (skill.cost > 0f) {
                        Text("${skill.cost.toInt()}", fontSize = 8.sp, color = WarmGoldBright)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundActionButton(
    size: Dp,
    borderColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(2.dp, borderColor, CircleShape)
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun HoldControlButton(
    label: String,
    icon: ImageVector,
    color: Color,
    tag: String,
    onPressChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianPanel,
        border = BorderStroke(2.dp, color),
        modifier = Modifier
            .height(50.dp)
            .widthIn(min = 90.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressChange(true)
                        tryAwaitRelease()
                        onPressChange(false)
                    }
                )
            }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun MiniHudIcon(
    icon: ImageVector,
    desc: String,
    tag: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Box {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            color = ObsidianPanel,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
            modifier = Modifier.size(38.dp).testTag(tag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = desc, tint = WarmGoldBright, modifier = Modifier.size(19.dp))
            }
        }
        if (badgeCount > 0) {
            Surface(
                color = HpCrimson,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopEnd).size(15.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("$badgeCount", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun CameraControlPill(
    camera: CameraState,
    lang: Language,
    onZoomOut: () -> Unit,
    onCycleAngle: () -> Unit,
    onZoomIn: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ObsidianPanel.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onZoomOut() }
                    .testTag("camera_zoom_out_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ZoomOut, contentDescription = Strings.tr(lang, "Uzaklaştır", "Zoom Out"), tint = AetherCyan, modifier = Modifier.size(16.dp))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianCard)
                    .clickable { onCycleAngle() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("camera_angle_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${(camera.clampedZoom * 100).roundToInt()}%",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmGoldBright
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onZoomIn() }
                    .testTag("camera_zoom_in_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ZoomIn, contentDescription = Strings.tr(lang, "Yakınlaştır", "Zoom In"), tint = AetherCyan, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ChatAndEmoteHudStrip(
    messages: List<ChatMessage>,
    expanded: Boolean,
    lang: Language,
    onToggleExpand: () -> Unit,
    onSend: (ChatChannel, String) -> Unit,
    onEmote: (HeroEmote) -> Unit
) {
    var selectedChannel by remember { mutableStateOf(ChatChannel.WORLD) }
    var draft by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianPanel.copy(alpha = if (expanded) 0.94f else 0.76f),
        border = BorderStroke(1.dp, if (expanded) BurnishedGold else ObsidianBorder),
        modifier = Modifier.width(if (expanded) 340.dp else 258.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Header row: Emote shortcuts + Expand/Collapse toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeroEmote.entries.forEach { emote ->
                        Text(
                            text = emote.icon,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianCard)
                                .clickable { onEmote(emote) }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("emote_${emote.name.lowercase()}")
                        )
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ExpandMore else Icons.Default.Chat,
                    contentDescription = "Chat",
                    tint = WarmGoldBright,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onToggleExpand() }
                        .testTag("chat_toggle_button")
                )
            }

            if (expanded) {
                // Channel filter pills
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(ChatChannel.WORLD, ChatChannel.ZONE, ChatChannel.GUILD).forEach { ch ->
                        val active = selectedChannel == ch
                        Text(
                            text = if (lang == Language.TR) ch.nameTr else ch.nameEn,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) ObsidianBg else Color(ch.colorHex),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) Color(ch.colorHex) else ObsidianCard)
                                .clickable { selectedChannel = ch }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                // Message feed (last 4)
                messages.takeLast(4).forEach { m ->
                    Text(
                        text = "[${if (lang == Language.TR) m.channel.nameTr else m.channel.nameEn}] ${m.sender}: ${m.text(lang)}",
                        fontSize = 10.sp,
                        color = Color(m.channel.colorHex),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Input row
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 60) draft = it },
                        singleLine = true,
                        placeholder = { Text(Strings.tr(lang, "Mesaj yaz...", "Type message..."), fontSize = 10.sp) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("chat_input_field")
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSend(selectedChannel, draft)
                                draft = ""
                            }
                        },
                        modifier = Modifier.size(36.dp).testTag("chat_send_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = WarmGoldBright, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                // Collapsed 1-line chat ticker
                val latest = messages.lastOrNull()
                if (latest != null) {
                    Text(
                        text = "[${if (lang == Language.TR) latest.channel.nameTr else latest.channel.nameEn}] ${latest.sender}: ${latest.text(lang)}",
                        fontSize = 9.sp,
                        color = Color(latest.channel.colorHex),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onToggleExpand() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FlightStaminaBar(stamina: Float, maxStamina: Float, altitude: Float, lang: Language) {
    Surface(
        color = ObsidianPanel,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AetherCyan)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.width(120.dp)) {
                HudProgressBar(stamina, maxStamina, StaminaMint, "${Strings.tr(lang, "Uçuş", "Flight")} ${stamina.toInt()}s")
            }
            Text("${altitude.toInt()}m / 150m", style = MaterialTheme.typography.labelSmall, color = WarmGoldBright)
        }
    }
}

@Composable
private fun FishingMiniGameOverlay(
    cursorPos: Float,
    targetCenter: Float,
    targetHalf: Float,
    lang: Language,
    onHook: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(320.dp),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianPanel,
        border = BorderStroke(2.dp, AetherCyan)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(Strings.tr(lang, "BALIKÇILIK MİNİ OYUNU", "FISHING MINI-GAME"), style = MaterialTheme.typography.titleMedium, color = AetherCyan)
            Text(Strings.tr(lang, "İşaretçi yeşil alandayken ÇEK butonuna bas!", "Tap HOOK while the marker is inside the green zone!"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                drawRoundRect(Color(0xFF0A0E17), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f))
                val zoneLeft = (targetCenter - targetHalf).coerceIn(0f, 1f) * size.width
                val zoneWidth = (targetHalf * 2f) * size.width
                drawRoundRect(
                    HpGreen.copy(alpha = 0.65f),
                    topLeft = Offset(zoneLeft, 2f),
                    size = Size(zoneWidth, size.height - 4f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)
                )
                val cx = cursorPos * size.width
                drawLine(WarmGoldBright, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 7f)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text(Strings.tr(lang, "İptal", "Cancel"))
                }
                Button(
                    onClick = onHook,
                    modifier = Modifier.weight(1.4f).height(48.dp).testTag("fishing_hook_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = HpGreen, contentColor = ObsidianBg)
                ) {
                    Text(Strings.tr(lang, "OLTAYI ÇEK!", "HOOK!"), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun NpcDialogueOverlay(
    dialogue: ActiveDialogue,
    lang: Language,
    onAccept: (String) -> Unit,
    onTurnIn: (String) -> Unit,
    onOpenShop: () -> Unit,
    onOpenMounts: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth(0.76f)
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianPanel,
        border = BorderStroke(1.5.dp, BurnishedGold)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(dialogue.npc.displayName(lang), style = MaterialTheme.typography.titleLarge, color = WarmGoldBright)
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }
            Text(dialogue.npc.dialog(lang), style = MaterialTheme.typography.bodyLarge, color = TextPrimary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                dialogue.turnInQuests.forEach { q ->
                    Button(
                        onClick = { onTurnIn(q.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = HpGreen, contentColor = ObsidianBg),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("[?] ${q.title(lang)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                dialogue.availableQuests.forEach { q ->
                    Button(
                        onClick = { onAccept(q.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("[!] ${q.title(lang)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                if (dialogue.npc.role == "SHOP_CRAFT") {
                    OutlinedButton(onClick = onOpenShop, modifier = Modifier.height(44.dp)) {
                        Text(Strings.craftEnhance(lang), color = AetherCyan)
                    }
                }
                if (dialogue.npc.role == "MOUNT") {
                    OutlinedButton(onClick = onOpenMounts, modifier = Modifier.height(44.dp)) {
                        Text(Strings.petsMounts(lang), color = AetherCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeathRespawnOverlay(
    lang: Language,
    hasCharm: Boolean,
    onAltar: () -> Unit,
    onCharm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(340.dp),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianPanel,
        border = BorderStroke(2.dp, HpCrimson)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(Strings.youDied(lang), style = MaterialTheme.typography.headlineMedium, color = HpCrimson)
            Text(
                Strings.tr(lang, "Aether Sunağında dirilmek ekipman dayanıklılığını %5 azaltır. XP kaybı yoktur.", "Respawning at the Aether Altar reduces durability by 5%. Zero XP loss."),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Button(
                onClick = onAltar,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg)
            ) {
                Text(Strings.respawnAltar(lang), fontWeight = FontWeight.Bold)
            }
            if (hasCharm) {
                OutlinedButton(onClick = onCharm, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(Strings.respawnHere(lang), color = AetherCyan)
                }
            }
        }
    }
}
