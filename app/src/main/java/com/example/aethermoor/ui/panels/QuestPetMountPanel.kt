package com.example.aethermoor.ui.panels

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.ui.theme.*

@Composable
fun QuestsPanel(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onAcceptQuest: (String) -> Unit,
    onTurnInQuest: (String) -> Unit,
    onAutoWalkQuest: (String) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableStateOf(0) } // 0: Active, 1: Available, 2: Completed
    ModalPanelFrame(
        title = Strings.tr(lang, "Görev Günlüğü (25 Görev)", "Quest Journal (25 Quests)"),
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Strings.tr(lang, "Aktif", "Active"),
                    Strings.tr(lang, "Alınabilir", "Available"),
                    Strings.tr(lang, "Tamamlanan", "Completed")
                ).forEachIndexed { i, lbl ->
                    FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(lbl) })
                }
            }

            val list = when (tab) {
                0 -> catalog.quests.filter { profile.quests[it.id]?.state in listOf("ACTIVE", "READY_TURN_IN") }
                1 -> catalog.quests.filter { profile.quests[it.id] == null && profile.level >= it.levelReq }
                else -> catalog.quests.filter { profile.quests[it.id]?.state == "COMPLETED" }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list, key = { it.id }) { q ->
                    val qp = profile.quests[q.id]
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, if (qp?.state == "READY_TURN_IN") HpGreen else ObsidianBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("[${q.type}] ${q.title(lang)}", color = WarmGoldBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(q.desc(lang), color = TextPrimary, fontSize = 12.sp)
                                Text(
                                    "Lv.${q.levelReq} • +${q.xp} XP • +${q.gold} G" + if (q.diamonds > 0) " • +${q.diamonds} ◆" else "",
                                    color = AetherCyan,
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            when {
                                qp == null -> Button(
                                    onClick = { onAcceptQuest(q.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                    modifier = Modifier.height(42.dp)
                                ) { Text(Strings.tr(lang, "Kabul Et", "Accept"), fontWeight = FontWeight.Bold) }

                                qp.state == "READY_TURN_IN" -> Button(
                                    onClick = { onTurnInQuest(q.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = HpGreen, contentColor = ObsidianBg),
                                    modifier = Modifier.height(42.dp)
                                ) { Text(Strings.tr(lang, "Ödülü Al", "Claim"), fontWeight = FontWeight.Bold) }

                                qp.state == "ACTIVE" -> OutlinedButton(
                                    onClick = { onAutoWalkQuest(q.id) },
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Text("${qp.progress}/${q.requiredCount} • ${Strings.autoWalk(lang)}", color = WarmGoldBright, fontSize = 11.sp)
                                }

                                else -> Text("✓", color = HpGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PetsMountsPanel(
    profile: CharacterProfile,
    catalog: GameCatalog,
    lang: Language,
    onTogglePet: (String) -> Unit,
    onFeedPet: (String) -> Unit,
    onBuyPet: (String) -> Unit,
    onSelectOrBuyMount: (String) -> Unit,
    onClose: () -> Unit
) {
    ModalPanelFrame(
        title = Strings.petsMounts(lang),
        gold = profile.gold,
        diamonds = profile.diamonds,
        onClose = onClose
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // LEFT: PETS (Always Active Bonus + Auto-Loot)
            Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = HpGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, HpGreen)) {
                    Text(
                        Strings.petAlwaysActive(lang),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = HpGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(catalog.pets.values.toList(), key = { it.id }) { pDef ->
                        val owned = profile.ownedPets.find { it.petId == pDef.id }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.2.dp, if (owned?.active == true) HpGreen else pDef.rarity.color.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(pDef.colorHex)))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            pDef.displayName(lang) + if (owned != null) " Lv.${owned.level} (Ev.${owned.evolutionStage})" else "",
                                            color = pDef.rarity.color,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            "Rec +${pDef.recoveryBonus.toInt()}/s • ATK +${pDef.atkBonus.toInt()} • Gold +${(pDef.goldBonus * 100).toInt()}%",
                                            fontSize = 10.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                if (owned != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(
                                            onClick = { onFeedPet(pDef.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) { Text(Strings.tr(lang, "Besle", "Feed"), fontSize = 10.sp) }
                                        Button(
                                            onClick = { onTogglePet(pDef.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (owned.active) HpGreen else BurnishedGold,
                                                contentColor = ObsidianBg
                                            ),
                                            modifier = Modifier.height(36.dp)
                                        ) { Text(if (owned.active) Strings.tr(lang, "Aktif", "Active") else Strings.tr(lang, "Seç", "Equip"), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                    }
                                } else {
                                    Button(
                                        onClick = { onBuyPet(pDef.id) },
                                        enabled = profile.gold >= pDef.buyPrice,
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                                        modifier = Modifier.height(36.dp)
                                    ) { Text("${pDef.buyPrice}G", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }

            // RIGHT: MOUNTS (Bonus ONLY while mounted + Flight)
            Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = AetherCyan.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, AetherCyan)) {
                    Text(
                        Strings.mountOnlyActive(lang),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AetherCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(catalog.mounts.values.toList(), key = { it.id }) { mDef ->
                        val owned = mDef.id in profile.ownedMountIds
                        val selected = profile.selectedMountId == mDef.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.2.dp, if (selected) AetherCyan else mDef.rarity.color.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(mDef.colorHex)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (mDef.canFly) Icons.Default.FlightTakeoff else Icons.Default.DirectionsRun,
                                            contentDescription = null,
                                            tint = ObsidianBg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(mDef.displayName(lang), color = mDef.rarity.color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(
                                            Strings.tr(
                                                lang,
                                                "Hız +%${(mDef.speedBonus * 100).toInt()}" + if (mDef.canFly) " • Uçuş ${mDef.flightStamina.toInt()}s" else " • Kara",
                                                "Speed +${(mDef.speedBonus * 100).toInt()}%" + if (mDef.canFly) " • Flight ${mDef.flightStamina.toInt()}s" else " • Ground"
                                            ),
                                            fontSize = 10.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onSelectOrBuyMount(mDef.id) },
                                    enabled = owned || profile.gold >= mDef.buyPrice,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) AetherCyan else BurnishedGold,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Text(
                                        when {
                                            selected -> Strings.tr(lang, "Seçili", "Active")
                                            owned -> Strings.tr(lang, "Seç", "Select")
                                            else -> "${mDef.buyPrice}G"
                                        },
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
    }
}
