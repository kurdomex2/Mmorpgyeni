package com.example.aethermoor.world

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.example.aethermoor.core.*
import com.example.aethermoor.data.CharacterProfile
import com.example.aethermoor.data.GameCatalog
import com.example.aethermoor.engine.WorldRenderSnapshot
import com.example.aethermoor.entity.*
import com.example.aethermoor.quests.NpcQuestMarker
import com.example.aethermoor.quests.QuestEngine
import com.example.aethermoor.social.CameraState
import kotlin.math.*

@Composable
fun WorldCanvasRenderer(
    snapshot: WorldRenderSnapshot,
    profile: CharacterProfile,
    catalog: GameCatalog,
    language: Language,
    highLod: Boolean,
    onTapWorld: (Float, Float) -> Unit,
    cameraState: CameraState = CameraState(),
    onPinchZoom: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }
    val dmgPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(snapshot.playerX, snapshot.playerY, snapshot.mountFlight.altitudeMeters, cameraState.clampedZoom, cameraState.preset) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var isPinch = false
                    var movedFar = false
                    val downPos = down.position
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            if (abs(zoomChange - 1f) > 0.008f) {
                                isPinch = true
                                onPinchZoom(zoomChange)
                                event.changes.forEach { it.consume() }
                            }
                        } else if (pressedCount == 1) {
                            val curPos = event.changes.first().position
                            if ((curPos - downPos).getDistance() > 28f) {
                                movedFar = true
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (!isPinch && !movedFar) {
                        val ppm = computePixelsPerMeter(size.width.toFloat(), snapshot.mountFlight.altitudeMeters, cameraState.clampedZoom)
                        val yScale = cameraState.preset.yScale
                        val wx = snapshot.playerX + (downPos.x - size.width * 0.5f) / ppm
                        val wy = snapshot.playerY + (downPos.y - size.height * 0.52f) / (ppm * yScale)
                        onTapWorld(wx, wy)
                    }
                }
            }
    ) {
        val zone = snapshot.zone ?: return@Canvas
        val zoomFactor = cameraState.clampedZoom
        val ppm = computePixelsPerMeter(size.width, snapshot.mountFlight.altitudeMeters, zoomFactor)
        val yScale = cameraState.preset.yScale
        val shakeMag = snapshot.screenShake * 11f
        val shakeX = if (shakeMag > 0.2f) sin(snapshot.frameTick * 1.9f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0.2f) cos(snapshot.frameTick * 2.3f) * shakeMag else 0f
        val cx = size.width * 0.5f + shakeX
        val cy = size.height * 0.52f + shakeY
        val camX = snapshot.playerX
        val camY = snapshot.playerY
        val timeSec = snapshot.frameTick * 0.018f
        val actorZoomScale = (0.72f + zoomFactor * 0.28f).coerceIn(0.84f, 1.32f)

        fun toScreen(wx: Float, wy: Float): Offset =
            Offset(cx + (wx - camX) * ppm, cy + (wy - camY) * ppm * yScale)

        // 1. Biome Ground Backdrop
        val primaryCol = Color(zone.groundPrimary)
        val secondaryCol = Color(zone.groundSecondary)
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    secondaryCol.copy(alpha = 0.92f),
                    primaryCol,
                    primaryCol.copy(red = primaryCol.red * 0.78f, green = primaryCol.green * 0.78f, blue = primaryCol.blue * 0.85f)
                )
            )
        )

        // Special Biome Ground Features (Colosseum Ring & Crimson Canyon Lava Fissures)
        if (zone.id == "colosseum_arena") {
            val center = toScreen(zone.width * 0.5f, zone.height * 0.5f)
            val rx = 18f * ppm
            val ry = 18f * ppm * yScale
            drawOval(Color(0xFF9E7B48).copy(alpha = 0.55f), Offset(center.x - rx, center.y - ry), Size(rx * 2f, ry * 2f))
            drawOval(Color(0xFFD8B06A), Offset(center.x - rx, center.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(8f))
            drawOval(Color(0xFFFFD882).copy(alpha = 0.45f), Offset(center.x - rx * 0.55f, center.y - ry * 0.55f), Size(rx * 1.1f, ry * 1.1f), style = Stroke(3f))
            drawLine(Color(0x44FFD882), Offset(center.x - rx, center.y), Offset(center.x + rx, center.y), 2.5f)
            drawLine(Color(0x44FFD882), Offset(center.x, center.y - ry), Offset(center.x, center.y + ry), 2.5f)
        } else if (zone.id == "crimson_canyon") {
            val bossPit = toScreen(105f, 70f)
            val rx = 16f * ppm
            val ry = 16f * ppm * yScale
            val glow = 0.28f + 0.14f * sin(timeSec * 3.5f)
            drawOval(Color(0xFFFF4500).copy(alpha = glow), Offset(bossPit.x - rx, bossPit.y - ry), Size(rx * 2f, ry * 2f))
            drawOval(Color(0xFFFF9800).copy(alpha = 0.65f), Offset(bossPit.x - rx * 0.7f, bossPit.y - ry * 0.7f), Size(rx * 1.4f, ry * 1.4f), style = Stroke(4f))
        }

        // 2. Subtle Terrain Patches & Grass Grid (Chunk-aligned for sense of motion)
        val tileStep = 4f
        val startTileX = floor((camX - (size.width / ppm) * 0.65f) / tileStep).toInt()
        val endTileX = ceil((camX + (size.width / ppm) * 0.65f) / tileStep).toInt()
        val startTileY = floor((camY - (size.height / (ppm * yScale)) * 0.65f) / tileStep).toInt()
        val endTileY = ceil((camY + (size.height / (ppm * yScale)) * 0.65f) / tileStep).toInt()

        for (tx in startTileX..endTileX) {
            for (ty in startTileY..endTileY) {
                val wx = tx * tileStep
                val wy = ty * tileStep
                val hash = (tx * 73856093 xor ty * 19349663) and 0xFF
                val scr = toScreen(wx, wy)
                if (hash < 95) {
                    drawOval(
                        color = secondaryCol.copy(alpha = 0.28f),
                        topLeft = Offset(scr.x - ppm * 1.4f, scr.y - ppm * 0.9f),
                        size = Size(ppm * 2.8f, ppm * 1.8f)
                    )
                } else if (highLod && hash in 190..215 && !zone.isDungeon) {
                    // Stylized swaying grass tuft
                    val sway = sin(timeSec * 2.4f + tx + ty) * 3f
                    drawLine(Color(0xFF8BD96C).copy(alpha = 0.6f), scr, Offset(scr.x - 4f + sway, scr.y - 10f), 2f)
                    drawLine(Color(0xFF72C257).copy(alpha = 0.6f), scr, Offset(scr.x + 3f + sway, scr.y - 11f), 2f)
                }
            }
        }

        // 3. Water Pools & Altar Stone Plaza (Ground Layer)
        snapshot.sceneryProps.filter { it.kind == "WATER_POOL" }.forEach { pool ->
            val p = toScreen(pool.x, pool.y)
            val rx = pool.radius * ppm
            val ry = pool.radius * ppm * yScale
            drawOval(Color(0xFF194B63).copy(alpha = 0.7f), Offset(p.x - rx - 6f, p.y - ry - 4f), Size((rx + 6f) * 2, (ry + 4f) * 2))
            drawOval(Color(zone.waterColor), Offset(p.x - rx, p.y - ry), Size(rx * 2, ry * 2))
            val rip = ((timeSec * 0.8f) % 1f)
            drawOval(
                Color.White.copy(alpha = (1f - rip) * 0.35f),
                Offset(p.x - rx * rip * 0.7f, p.y - ry * rip * 0.7f),
                Size(rx * rip * 1.4f, ry * rip * 1.4f),
                style = Stroke(2f)
            )
        }

        // Cobblestone Aether Altar Plaza
        val altarPos = toScreen(zone.altarX, zone.altarY)
        drawOval(
            color = Color(0xFF8D99AE).copy(alpha = 0.42f),
            topLeft = Offset(altarPos.x - ppm * 5.2f, altarPos.y - ppm * 3.8f),
            size = Size(ppm * 10.4f, ppm * 7.6f)
        )
        drawOval(
            color = Color(0xFF3CE5E0).copy(alpha = 0.25f + 0.1f * sin(timeSec * 3f)),
            topLeft = Offset(altarPos.x - ppm * 3.0f, altarPos.y - ppm * 2.1f),
            size = Size(ppm * 6.0f, ppm * 4.2f),
            style = Stroke(3f)
        )

        // 4. Auto-Walk Trail (Gold Dotted Guide — Auto-Walk YES, Auto-Combat NO)
        snapshot.autoWalk?.let { aw ->
            val targetScr = toScreen(aw.x, aw.y)
            val playerScr = toScreen(snapshot.playerX, snapshot.playerY)
            drawLine(
                color = Color(0xFFFFD882).copy(alpha = 0.65f),
                start = playerScr,
                end = targetScr,
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -timeSec * 40f)
            )
            drawCircle(Color(0xFFFFD882), radius = 8f, center = targetScr, style = Stroke(3f))
        }

        // 5. Ground Red Telegraph Zones (Boss/Elite AoE warning per GDD 6.5)
        snapshot.telegraphs.forEach { tg ->
            val pos = toScreen(tg.x, tg.y)
            val rx = tg.radius * ppm
            val ry = tg.radius * ppm * yScale
            val prog = (tg.elapsed / tg.duration).coerceIn(0f, 1f)
            drawOval(Color(0x44FF2E4C), Offset(pos.x - rx, pos.y - ry), Size(rx * 2f, ry * 2f))
            drawOval(Color(0x88FF2E4C), Offset(pos.x - rx * prog, pos.y - ry * prog), Size(rx * 2f * prog, ry * 2f * prog))
            drawOval(Color(0xFFFF4D6D), Offset(pos.x - rx, pos.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(3.5f))
        }

        // 6. Portals (Glowing Magic Rings)
        zone.portals.forEach { pt ->
            val p = toScreen(pt.x, pt.y)
            val pulse = 1f + 0.1f * sin(timeSec * 4f)
            drawOval(Color(0x553CE5E0), Offset(p.x - ppm * 2.1f * pulse, p.y - ppm * 1.4f * pulse), Size(ppm * 4.2f * pulse, ppm * 2.8f * pulse))
            drawOval(Color(0xFF3CE5E0), Offset(p.x - ppm * 1.5f, p.y - ppm * 1.0f), Size(ppm * 3.0f, ppm * 2.0f), style = Stroke(4f))
            drawContext.canvas.nativeCanvas.apply {
                labelPaint.textSize = 24f
                labelPaint.color = android.graphics.Color.parseColor("#80F5FF")
                drawText(pt.label(language), p.x, p.y - ppm * 1.4f, labelPaint)
            }
        }

        // 7. Resource Nodes (Fish Ripples, Ore Veins, Herbs, Sky Chests)
        snapshot.resourceNodes.filter { it.depletedTimer <= 0f }.forEach { nd ->
            val p = toScreen(nd.x, nd.y)
            when (nd.kind) {
                "FISH" -> {
                    val r = 16f + sin(timeSec * 3.5f) * 4f
                    drawCircle(Color(0xAA80DEEA), r, p, style = Stroke(3f))
                    drawCircle(Color(0xFFFFD882), 5f, Offset(p.x + sin(timeSec * 2f) * 6f, p.y))
                }
                "ORE" -> {
                    drawOval(Color(0x55000000), Offset(p.x - 20f, p.y - 6f), Size(40f, 16f))
                    drawCircle(Color(0xFF5D6D7E), 17f, Offset(p.x, p.y - 8f))
                    drawCircle(Color(0xFF3CE5E0), 6f, Offset(p.x - 6f, p.y - 12f))
                    drawCircle(Color(0xFFFFD882), 5f, Offset(p.x + 7f, p.y - 7f))
                }
                "HERB" -> {
                    drawCircle(Color(0xFF2ECC71), 11f, Offset(p.x, p.y - 4f))
                    drawCircle(Color(0xFFFFEB3B), 5f, Offset(p.x - 4f, p.y - 9f))
                    drawCircle(Color(0xFFFFEB3B), 5f, Offset(p.x + 5f, p.y - 6f))
                }
                "SKY_CHEST" -> {
                    val floatY = -36f - sin(timeSec * 2.5f) * 7f
                    drawOval(Color(0x44000000), Offset(p.x - 16f, p.y - 4f), Size(32f, 12f))
                    drawRoundRect(Color(0xFFD48806), Offset(p.x - 16f, p.y + floatY - 14f), Size(32f, 24f), CornerRadius(6f))
                    drawRoundRect(Color(0xFFFFD882), Offset(p.x - 16f, p.y + floatY - 14f), Size(32f, 24f), CornerRadius(6f), style = Stroke(2.5f))
                    drawCircle(Color(0xFF3CE5E0), 4.5f, Offset(p.x, p.y + floatY - 2f))
                }
            }
        }

        // 8. Loot Drops
        snapshot.lootDrops.forEach { drop ->
            val p = toScreen(drop.x, drop.y)
            val bob = sin(timeSec * 5f + drop.x) * 4f
            drawOval(Color(0x55000000), Offset(p.x - 10f, p.y - 4f), Size(20f, 8f))
            drawCircle(Color(drop.colorHex), 8.5f, Offset(p.x, p.y - 10f + bob))
            drawCircle(Color.White.copy(alpha = 0.8f), 3.5f, Offset(p.x - 2f, p.y - 12f + bob))
        }

        // 9. Depth-Sorted Y-Buffer Entities (Props, Altar Obelisk, NPCs, Mobs, Pet, Player)
        data class DrawableActor(val sortY: Float, val draw: DrawScope.() -> Unit)
        val actors = ArrayList<DrawableActor>(96)

        // Altar Crystal Obelisk
        actors.add(DrawableActor(zone.altarY) {
            val p = toScreen(zone.altarX, zone.altarY)
            val bob = sin(timeSec * 2.5f) * 6f
            drawOval(Color(0x66000000), Offset(p.x - 22f, p.y - 6f), Size(44f, 16f))
            val path = Path().apply {
                moveTo(p.x, p.y - 68f + bob)
                lineTo(p.x + 17f, p.y - 34f + bob)
                lineTo(p.x, p.y - 10f + bob)
                lineTo(p.x - 17f, p.y - 34f + bob)
                close()
            }
            drawPath(path, Brush.verticalGradient(listOf(Color(0xFF9EFFFF), Color(0xFF2B8ED6))))
            drawPath(path, Color.White.copy(alpha = 0.7f), style = Stroke(2f))
        })

        // Scenery Props
        snapshot.sceneryProps.filter { it.kind != "WATER_POOL" }.forEach { prop ->
            actors.add(DrawableActor(prop.y) {
                val p = toScreen(prop.x, prop.y)
                val sc = prop.radius * (ppm / 26f)
                when (prop.kind) {
                    "TREE" -> {
                        drawOval(Color(0x44000000), Offset(p.x - 24f * sc, p.y - 6f * sc), Size(48f * sc, 18f * sc))
                        drawRoundRect(Color(0xFF6E472B), Offset(p.x - 6f * sc, p.y - 36f * sc), Size(12f * sc, 36f * sc), CornerRadius(4f))
                        drawCircle(Color(0xFF2D6A3E), 26f * sc, Offset(p.x, p.y - 46f * sc))
                        drawCircle(Color(0xFF47944D), 21f * sc, Offset(p.x - 7f * sc, p.y - 52f * sc))
                        drawCircle(Color(0xFF66BB6A), 14f * sc, Offset(p.x + 7f * sc, p.y - 56f * sc))
                    }
                    "PINE" -> {
                        drawOval(Color(0x44000000), Offset(p.x - 20f * sc, p.y - 5f * sc), Size(40f * sc, 15f * sc))
                        drawRect(Color(0xFF4A3728), Offset(p.x - 5f * sc, p.y - 26f * sc), Size(10f * sc, 26f * sc))
                        val pine = Path().apply {
                            moveTo(p.x, p.y - 72f * sc)
                            lineTo(p.x + 24f * sc, p.y - 20f * sc)
                            lineTo(p.x - 24f * sc, p.y - 20f * sc)
                            close()
                        }
                        drawPath(pine, Color(0xFF265C52))
                        drawPath(pine, Color(0xFF4EBAAA).copy(alpha = 0.35f), style = Stroke(2f))
                    }
                    "CRYSTAL" -> {
                        drawOval(Color(0x44000000), Offset(p.x - 16f * sc, p.y - 5f * sc), Size(32f * sc, 12f * sc))
                        val cPath = Path().apply {
                            moveTo(p.x, p.y - 48f * sc)
                            lineTo(p.x + 14f * sc, p.y - 8f * sc)
                            lineTo(p.x - 14f * sc, p.y - 8f * sc)
                            close()
                        }
                        drawPath(cPath, Brush.verticalGradient(listOf(Color(0xFF80F5FF), Color(0xFF6C3CE9))))
                    }
                    "RUIN" -> {
                        drawRoundRect(Color(0xFF7D8597), Offset(p.x - 12f * sc, p.y - 40f * sc), Size(24f * sc, 40f * sc), CornerRadius(3f))
                        drawRect(Color(0xFFB5BAC7), Offset(p.x - 15f * sc, p.y - 44f * sc), Size(30f * sc, 7f * sc))
                    }
                    "SKY_ISLAND" -> {
                        val fy = -18f + sin(timeSec * 1.4f + prop.seed) * 6f
                        drawOval(Color(0xFF3E687A), Offset(p.x - 38f * sc, p.y + fy - 8f), Size(76f * sc, 24f * sc))
                        drawOval(Color(0xFF6AD5B6), Offset(p.x - 35f * sc, p.y + fy - 14f), Size(70f * sc, 18f * sc))
                    }
                    "ROCK" -> {
                        drawOval(Color(0x44000000), Offset(p.x - 18f * sc, p.y - 4f), Size(36f * sc, 13f * sc))
                        drawOval(Color(0xFF6B7685), Offset(p.x - 17f * sc, p.y - 18f * sc), Size(34f * sc, 22f * sc))
                    }
                    "FLOWER" -> {
                        drawCircle(Color(0xFFFFE082), 4.5f, Offset(p.x, p.y - 4f))
                        drawCircle(Color(0xFFFF8A65), 2.5f, Offset(p.x + 5f, p.y - 2f))
                    }
                }
            })
        }

        // NPCs with ! / ? Quest Markers
        zone.npcs.forEach { npc ->
            actors.add(DrawableActor(npc.y) {
                val p = toScreen(npc.x, npc.y)
                drawOval(Color(0x55000000), Offset(p.x - 18f, p.y - 6f), Size(36f, 14f))
                // Cloak/Body
                val robeCol = when (npc.role) {
                    "SHOP_CRAFT" -> Color(0xFFD9822B)
                    "MOUNT" -> Color(0xFF2E86AB)
                    else -> Color(0xFF3F51B5)
                }
                drawRoundRect(robeCol, Offset(p.x - 12f, p.y - 34f), Size(24f, 28f), CornerRadius(9f))
                drawCircle(Color(0xFFFFDEC2), 11f, Offset(p.x, p.y - 44f))
                drawArc(Color(0xFFFFD882), 180f, 180f, true, Offset(p.x - 12f, p.y - 56f), Size(24f, 18f))

                val marker = QuestEngine.markerForNpc(npc.id, profile.level, profile.quests, catalog)
                drawContext.canvas.nativeCanvas.apply {
                    labelPaint.textSize = 24f
                    labelPaint.color = android.graphics.Color.parseColor("#FFE082")
                    drawText(npc.displayName(language), p.x, p.y - 60f, labelPaint)
                    if (marker != NpcQuestMarker.NONE) {
                        val bounce = sin(timeSec * 6f) * 5f
                        labelPaint.textSize = 42f
                        labelPaint.color = android.graphics.Color.parseColor("#FFD600")
                        drawText(if (marker == NpcQuestMarker.TURN_IN) "?" else "!", p.x, p.y - 84f + bounce, labelPaint)
                    }
                }
            })
        }

        // Mobs & Bosses
        snapshot.mobs.filter { it.state != MobAiState.DEAD }.forEach { mob ->
            actors.add(DrawableActor(mob.y) {
                val p = toScreen(mob.x, mob.y)
                val isTarget = mob.uid == snapshot.targetMobUid
                val sizeScale = when {
                    mob.shape == "VAELOR" -> 2.15f
                    mob.isBoss -> 1.65f
                    mob.isElite -> 1.32f
                    else -> 1.0f
                }

                // Target lock halo
                if (isTarget) {
                    val pulse = 1f + 0.08f * sin(timeSec * 7f)
                    drawOval(
                        Color(0xFFFF3B5C),
                        Offset(p.x - 28f * sizeScale * pulse, p.y - 10f * sizeScale * pulse),
                        Size(56f * sizeScale * pulse, 20f * sizeScale * pulse),
                        style = Stroke(3.5f)
                    )
                }

                // Shadow
                drawOval(Color(0x55000000), Offset(p.x - 20f * sizeScale, p.y - 6f * sizeScale), Size(40f * sizeScale, 14f * sizeScale))

                // Boss Crystal Shield Aura
                if (mob.bossShieldHp > 0) {
                    drawCircle(Color(0x4400E5FF), 42f * sizeScale, Offset(p.x, p.y - 30f * sizeScale))
                    drawCircle(Color(0xFF00E5FF), 42f * sizeScale, Offset(p.x, p.y - 30f * sizeScale), style = Stroke(3.5f))
                }

                val baseCol = if (mob.hitFlashTimer > 0f) Color.White else Color(mob.colorHex)
                drawStylizedMonster(p, mob.shape, baseCol, sizeScale, timeSec)

                // HP bar & nameplate
                val barW = 54f * sizeScale.coerceAtMost(1.7f)
                val barY = p.y - 48f * sizeScale - 14f
                val hpPct = (mob.hp.toFloat() / mob.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                drawRoundRect(Color(0xCC10141F), Offset(p.x - barW / 2f, barY), Size(barW, 7f), CornerRadius(3f))
                drawRoundRect(
                    if (mob.isBoss) Color(0xFFB968FF) else if (mob.isElite) Color(0xFFFF9838) else Color(0xFFE53935),
                    Offset(p.x - barW / 2f, barY),
                    Size(barW * hpPct, 7f),
                    CornerRadius(3f)
                )
                drawContext.canvas.nativeCanvas.apply {
                    labelPaint.textSize = if (mob.isBoss) 26f else 22f
                    labelPaint.color = when {
                        mob.isBoss -> android.graphics.Color.parseColor("#E0B0FF")
                        mob.isElite -> android.graphics.Color.parseColor("#FFB74D")
                        mob.aggressive -> android.graphics.Color.parseColor("#FF8A80")
                        else -> android.graphics.Color.WHITE
                    }
                    val mobName = if (language == Language.TR) mob.nameTr else mob.nameEn
                    drawText("Lv.${mob.level} $mobName", p.x, barY - 6f, labelPaint)
                }
            })
        }

        // Active Pet Companion (always follows player!)
        val activePet = profile.ownedPets.firstOrNull { it.active }
        val activePetDef = activePet?.let { catalog.pets[it.petId] }
        if (activePetDef != null) {
            actors.add(DrawableActor(snapshot.petY) {
                val p = toScreen(snapshot.petX, snapshot.petY)
                val hop = abs(sin(timeSec * 6f)) * 5f
                drawOval(Color(0x44000000), Offset(p.x - 11f, p.y - 3f), Size(22f, 8f))
                drawCircle(Color(activePetDef.colorHex), 10f, Offset(p.x, p.y - 10f - hop))
                // Cute animal ears
                drawCircle(Color(activePetDef.colorHex), 4.5f, Offset(p.x - 7f, p.y - 18f - hop))
                drawCircle(Color(activePetDef.colorHex), 4.5f, Offset(p.x + 7f, p.y - 18f - hop))
                // Eyes
                drawCircle(Color(0xFF1A1A2E), 2f, Offset(p.x - 3.5f, p.y - 10f - hop))
                drawCircle(Color(0xFF1A1A2E), 2f, Offset(p.x + 3.5f, p.y - 10f - hop))
                if (activePet.evolutionStage >= 2) {
                    drawCircle(Color(0x883CE5E0), 14f, Offset(p.x, p.y - 10f - hop), style = Stroke(2f))
                }
            })
        }

        // Player Hero (+ Mount / Flight elevation + Attack Lunge + Emote Bubble!)
        actors.add(DrawableActor(snapshot.playerY) {
            val groundP = toScreen(snapshot.playerX + snapshot.lungeX, snapshot.playerY + snapshot.lungeY)
            val altPx = snapshot.mountFlight.altitudeMeters * 1.15f
            val shadowScale = (1f - (snapshot.mountFlight.altitudeMeters / 220f)).coerceIn(0.35f, 1f) * actorZoomScale
            val bob = if (snapshot.isMoving && !snapshot.mountFlight.isFlying) abs(sin(snapshot.walkPhase)) * 5f else sin(timeSec * 3f) * 2f
            val heroP = Offset(groundP.x, groundP.y - altPx - bob)

            // Ground shadow (shrinks with flight altitude)
            drawOval(
                Color(0x66000000),
                Offset(groundP.x - 22f * shadowScale, groundP.y - 7f * shadowScale),
                Size(44f * shadowScale, 14f * shadowScale)
            )

            // Summoning Mount cast ring
            if (snapshot.mountFlight.isSummoning) {
                val prog = (snapshot.mountFlight.summonProgress / 1.5f).coerceIn(0f, 1f)
                drawArc(
                    color = Color(0xFF3CE5E0),
                    startAngle = -90f,
                    sweepAngle = 360f * prog,
                    useCenter = false,
                    topLeft = Offset(groundP.x - 28f, groundP.y - 16f),
                    size = Size(56f, 28f),
                    style = Stroke(4f)
                )
            }

            // Shield Aura
            if (snapshot.playerEffects.any { it.type == StatusEffectType.SHIELD }) {
                drawCircle(Color(0x443CE5E0), 34f * actorZoomScale, Offset(heroP.x, heroP.y - 26f * actorZoomScale))
                drawCircle(Color(0xFF3CE5E0), 34f * actorZoomScale, Offset(heroP.x, heroP.y - 26f * actorZoomScale), style = Stroke(3f))
            }

            // Mount beneath hero
            if (snapshot.mountFlight.isMounted) {
                val mountDef = profile.selectedMountId?.let { catalog.mounts[it] }
                val mCol = Color(mountDef?.colorHex ?: 0xFFE6A832L)
                drawMountSprite(heroP, mCol, mountDef?.canFly == true, snapshot.mountFlight.isFlying, snapshot.facingX, timeSec)
            }

            // Hero chibi sprite with multi-phase combo/skill weapon swing
            val riderOffset = if (snapshot.mountFlight.isMounted) Offset(heroP.x, heroP.y - 14f) else heroP
            drawHeroChibiSprite(
                pos = riderOffset,
                heroClass = profile.heroClass,
                faction = profile.faction,
                race = profile.race,
                hairColor = Color(profile.hairColorHex),
                skinToneIndex = profile.skinToneIndex,
                facingX = snapshot.facingX,
                attackSwing = snapshot.attackAnimTimer > 0f,
                scale = actorZoomScale,
                attackProgress = snapshot.attackProgress,
                comboStep = snapshot.comboStep,
                attackColor = Color(snapshot.lastSkillColorHex)
            )

            // Player Nameplate (+ Guild Tag if joined)
            val guildTag = if (profile.social.guild.joined && profile.social.guild.name.isNotBlank()) "<${profile.social.guild.name}> " else ""
            drawContext.canvas.nativeCanvas.apply {
                labelPaint.textSize = 24f * actorZoomScale.coerceIn(0.9f, 1.15f)
                labelPaint.color = if (profile.faction == Faction.SOLARI) android.graphics.Color.parseColor("#FFE082") else android.graphics.Color.parseColor("#D1C4E9")
                drawText("$guildTag${profile.name}", heroP.x, riderOffset.y - 62f * actorZoomScale, labelPaint)
            }

            // Floating Hero Emote Speech Bubble
            snapshot.activeEmote?.let { em ->
                val bubbleY = riderOffset.y - 98f * actorZoomScale - sin(timeSec * 6f) * 3f
                drawRoundRect(
                    Color(0xEE141D32),
                    Offset(heroP.x - 46f, bubbleY - 22f),
                    Size(92f, 30f),
                    CornerRadius(14f)
                )
                drawRoundRect(
                    Color(0xFFFFD882),
                    Offset(heroP.x - 46f, bubbleY - 22f),
                    Size(92f, 30f),
                    CornerRadius(14f),
                    style = Stroke(2f)
                )
                drawContext.canvas.nativeCanvas.apply {
                    labelPaint.textSize = 22f
                    labelPaint.color = android.graphics.Color.WHITE
                    val emTxt = "${em.icon} ${if (language == Language.TR) em.labelTr else em.labelEn}"
                    drawText(emTxt, heroP.x, bubbleY, labelPaint)
                }
            }
        })

        // Sort & Draw Actors Back-to-Front
        actors.sortBy { it.sortY }
        for (i in actors.indices) {
            actors[i].draw(this)
        }

        // 10. Projectiles & Visual Effects (Slash arcs, AoE rings, Heal bursts)
        snapshot.projectiles.forEach { pr ->
            val p = toScreen(pr.x, pr.y)
            drawCircle(Color(pr.colorHex), 9f, Offset(p.x, p.y - 20f))
            drawCircle(Color.White, 4f, Offset(p.x, p.y - 20f))
        }

        snapshot.vfx.forEach { fx ->
            val p = toScreen(fx.x, fx.y)
            val t = (fx.elapsed / fx.duration).coerceIn(0f, 1f)
            val alpha = (1f - t).coerceIn(0f, 1f)
            val col = Color(fx.colorHex).copy(alpha = alpha)
            when (fx.kind) {
                "SLASH" -> {
                    val deg = Math.toDegrees(fx.angleRad.toDouble()).toFloat()
                    val r = fx.radius * ppm * 0.85f
                    drawArc(
                        color = col,
                        startAngle = deg - 55f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(p.x - r, p.y - 22f - r * 0.7f),
                        size = Size(r * 2f, r * 1.4f),
                        style = Stroke(width = 9f * alpha + 2f, cap = StrokeCap.Round)
                    )
                }
                "AOE_RING" -> {
                    val rx = fx.radius * ppm * (0.35f + 0.65f * t)
                    val ry = rx * yScale
                    drawOval(col.copy(alpha = alpha * 0.3f), Offset(p.x - rx, p.y - ry), Size(rx * 2f, ry * 2f))
                    drawOval(col, Offset(p.x - rx, p.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(5f))
                }
                "HEAL", "LEVEL_UP" -> {
                    val rx = fx.radius * ppm * (0.4f + 0.6f * t)
                    drawOval(col, Offset(p.x - rx, p.y - rx * 0.6f), Size(rx * 2f, rx * 1.2f), style = Stroke(4f))
                    drawLine(col, Offset(p.x, p.y), Offset(p.x, p.y - 120f * t), 6f)
                }
                "DODGE_TRAIL" -> {
                    drawCircle(col, 22f * (1f - t * 0.5f), Offset(p.x, p.y - 18f), style = Stroke(4f))
                }
            }
        }

        // 10b. Pooled Combat & Footstep Particles
        snapshot.particles.forEach { pt ->
            val p = toScreen(pt.x, pt.y)
            val life = (1f - pt.elapsed / pt.duration).coerceIn(0f, 1f)
            val col = Color(pt.colorHex).copy(alpha = life)
            drawCircle(col, radius = pt.size * life * actorZoomScale, center = Offset(p.x, p.y - pt.z * 16f))
        }

        // 10c. Ambient Biome Fireflies / Floating Embers / Spores
        if (highLod) {
            val moteCol = when (zone.id) {
                "crimson_canyon" -> Color(0xFFFF7043)
                "lunareach", "crystal_lakes" -> Color(0xFF80F5FF)
                "colosseum_arena" -> Color(0xFFFFD882)
                else -> Color(0xFFFFF59D)
            }
            for (i in 0..11) {
                val mx = ((i * 173f + timeSec * (14f + (i % 4) * 5f)) % size.width)
                val my = ((i * 119f + sin(timeSec * 1.4f + i) * 35f + size.height) % size.height)
                val ma = 0.25f + 0.35f * abs(sin(timeSec * 2.2f + i * 1.3f))
                drawCircle(moteCol.copy(alpha = ma), radius = 2.6f + (i % 2), center = Offset(mx, my))
            }
        }

        // 11. Floating High-Altitude Clouds when Flying!
        if (snapshot.mountFlight.isFlying && snapshot.mountFlight.altitudeMeters > 15f) {
            val cloudAlpha = ((snapshot.mountFlight.altitudeMeters - 15f) / 100f).coerceIn(0f, 0.35f)
            for (i in 0..5) {
                val cxCloud = ((i * 290f + timeSec * 25f) % (size.width + 200f)) - 100f
                val cyCloud = 90f + (i % 3) * 180f
                drawOval(Color.White.copy(alpha = cloudAlpha), Offset(cxCloud, cyCloud), Size(180f, 60f))
            }
        }

        // 11b. Subtle Atmospheric Day/Night Lighting Tint (Open-world zones)
        if (!zone.isDungeon) {
            val cyclePhase = (snapshot.dayTimeSec / 240f) // 0..1
            val tint = when {
                cyclePhase < 0.20f -> Color(0xFFFFB74D).copy(alpha = 0.08f) // Golden Dawn
                cyclePhase < 0.55f -> Color.Transparent // Crisp Day
                cyclePhase < 0.72f -> Color(0xFFFF7043).copy(alpha = 0.11f) // Warm Sunset
                else -> Color(0xFF1A237E).copy(alpha = 0.20f) // Moonlit Night
            }
            if (tint != Color.Transparent) {
                drawRect(tint)
            }
        }

        // 12. Floating Combat Numbers (CRIT, BLOCK, DODGE, Damage, XP)
        snapshot.floatingTexts.forEach { ft ->
            val p = toScreen(ft.x, ft.y)
            val alpha = ((1f - ft.elapsed / ft.duration) * 255).toInt().coerceIn(0, 255)
            drawContext.canvas.nativeCanvas.apply {
                dmgPaint.textSize = 30f * ft.scale
                dmgPaint.color = (ft.colorHex and 0x00FFFFFFL).toInt() or (alpha shl 24)
                drawText(ft.text, p.x, p.y - 36f, dmgPaint)
            }
        }
    }
}

private fun computePixelsPerMeter(canvasWidth: Float, altitudeMeters: Float, userZoom: Float = 1.0f): Float {
    val base = (canvasWidth / 34f).coerceIn(24f, 44f)
    val zoomOut = 1f - (altitudeMeters / 380f).coerceIn(0f, 0.30f)
    return base * zoomOut * userZoom.coerceIn(0.62f, 1.85f)
}

private fun DrawScope.drawMountSprite(
    pos: Offset,
    color: Color,
    canFly: Boolean,
    isFlying: Boolean,
    facingX: Float,
    timeSec: Float
) {
    val dir = if (facingX >= 0f) 1f else -1f
    if (canFly) {
        val wingFlap = sin(timeSec * (if (isFlying) 13f else 4f)) * (if (isFlying) 24f else 8f)
        val leftWing = Path().apply {
            moveTo(pos.x, pos.y - 16f)
            lineTo(pos.x - 42f, pos.y - 26f - wingFlap)
            lineTo(pos.x - 24f, pos.y - 4f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(pos.x, pos.y - 16f)
            lineTo(pos.x + 42f, pos.y - 26f - wingFlap)
            lineTo(pos.x + 24f, pos.y - 4f)
            close()
        }
        drawPath(leftWing, color.copy(alpha = 0.88f))
        drawPath(rightWing, color.copy(alpha = 0.88f))
    }
    drawOval(color, Offset(pos.x - 24f, pos.y - 22f), Size(48f, 22f))
    drawCircle(color, 11f, Offset(pos.x + dir * 20f, pos.y - 24f))
    drawCircle(Color(0xFFFFF176), 2.5f, Offset(pos.x + dir * 24f, pos.y - 26f))
}

fun DrawScope.drawHeroChibiSprite(
    pos: Offset,
    heroClass: HeroClass,
    faction: Faction,
    race: Race,
    hairColor: Color,
    skinToneIndex: Int,
    facingX: Float,
    attackSwing: Boolean,
    scale: Float = 1.0f,
    attackProgress: Float = 0f,
    comboStep: Int = 0,
    attackColor: Color = Color(0xFFFFD882)
) {
    val s = scale * (if (race == Race.GORRIM) 1.12f else 1.0f)
    val dir = if (facingX >= 0f) 1f else -1f
    val skinColor = when (skinToneIndex % 4) {
        0 -> Color(0xFFFFE0C8)
        1 -> Color(0xFFF3C6A5)
        2 -> Color(0xFFD59B72)
        else -> Color(0xFF9E6B4B)
    }
    val armorPrimary = when (heroClass) {
        HeroClass.VANGUARD -> Color(0xFFB73A3A)
        HeroClass.WARDEN -> Color(0xFF2B6CB0)
        HeroClass.RANGER -> Color(0xFF2F855A)
        HeroClass.SHADE -> Color(0xFF553C9A)
        HeroClass.ARCANIST -> Color(0xFF00838F)
        HeroClass.CLERIC -> Color(0xFFD69E2E)
    }
    val capeCol = if (faction == Faction.SOLARI) Color(0xFFE5A124) else Color(0xFF7B61FF)

    // Subtle body lean during combat swings
    val leanDeg = if (attackSwing) dir * sin(attackProgress * PI.toFloat()) * 11f else 0f

    withTransform({ rotate(leanDeg, pivot = Offset(pos.x, pos.y - 14f * s)) }) {
        // Cape behind body
        drawRoundRect(capeCol, Offset(pos.x - 13f * s, pos.y - 34f * s), Size(26f * s, 26f * s), CornerRadius(8f * s))
        // Boots
        drawRoundRect(Color(0xFF2D3448), Offset(pos.x - 9f * s, pos.y - 10f * s), Size(7f * s, 10f * s), CornerRadius(3f * s))
        drawRoundRect(Color(0xFF2D3448), Offset(pos.x + 2f * s, pos.y - 10f * s), Size(7f * s, 10f * s), CornerRadius(3f * s))
        // Armor torso
        drawRoundRect(armorPrimary, Offset(pos.x - 11f * s, pos.y - 32f * s), Size(22f * s, 23f * s), CornerRadius(7f * s))
        // Gold breastplate trim
        drawRoundRect(Color(0xFFFFD882), Offset(pos.x - 11f * s, pos.y - 32f * s), Size(22f * s, 23f * s), CornerRadius(7f * s), style = Stroke(2f * s))
        // Pauldrons
        drawCircle(Color(0xFFDDE3F0), 6.5f * s, Offset(pos.x - 13f * s, pos.y - 28f * s))
        drawCircle(Color(0xFFDDE3F0), 6.5f * s, Offset(pos.x + 13f * s, pos.y - 28f * s))

        // Chibi Head
        val headCenter = Offset(pos.x, pos.y - 44f * s)
        if (race == Race.FENN) {
            val lEar = Path().apply {
                moveTo(headCenter.x - 11f * s, headCenter.y - 8f * s)
                lineTo(headCenter.x - 14f * s, headCenter.y - 22f * s)
                lineTo(headCenter.x - 3f * s, headCenter.y - 12f * s)
                close()
            }
            val rEar = Path().apply {
                moveTo(headCenter.x + 11f * s, headCenter.y - 8f * s)
                lineTo(headCenter.x + 14f * s, headCenter.y - 22f * s)
                lineTo(headCenter.x + 3f * s, headCenter.y - 12f * s)
                close()
            }
            drawPath(lEar, hairColor)
            drawPath(rEar, hairColor)
        }
        drawCircle(skinColor, 13.5f * s, headCenter)
        drawArc(hairColor, 175f, 190f, true, Offset(headCenter.x - 14.5f * s, headCenter.y - 15.5f * s), Size(29f * s, 22f * s))
        drawCircle(Color(0xFF1A1E2E), 2.6f * s, Offset(headCenter.x - 4.5f * s + dir * 1.5f * s, headCenter.y + 1f * s))
        drawCircle(Color(0xFF1A1E2E), 2.6f * s, Offset(headCenter.x + 4.5f * s + dir * 1.5f * s, headCenter.y + 1f * s))
        drawCircle(Color.White, 1.0f * s, Offset(headCenter.x - 5.2f * s + dir * 1.5f * s, headCenter.y))
        drawCircle(Color.White, 1.0f * s, Offset(headCenter.x + 3.8f * s + dir * 1.5f * s, headCenter.y))

        // Multi-Phase Class Signature Weapon Animation!
        val prog = attackProgress.coerceIn(0f, 1f)
        val swingAngle = if (!attackSwing) {
            0f
        } else {
            when (comboStep) {
                1 -> dir * (-42f + prog * 150f)      // Overhead cleave
                2 -> dir * (95f - prog * 145f)       // Reverse backhand slash
                else -> dir * (-35f + prog * 360f)   // 3rd-hit / Skill spinning finisher!
            }
        }
        val trailAlpha = if (attackSwing) (1f - prog).coerceIn(0f, 1f) * 0.78f else 0f

        // Class-specific motion trail & casting circle
        if (attackSwing && trailAlpha > 0.05f) {
            when (heroClass) {
                HeroClass.VANGUARD, HeroClass.WARDEN -> {
                    val arcR = (if (comboStep == 3) 44f else 34f) * s
                    drawArc(
                        color = attackColor.copy(alpha = trailAlpha),
                        startAngle = if (dir > 0) -80f else 100f,
                        sweepAngle = if (comboStep == 3) 300f * prog else 155f * prog,
                        useCenter = false,
                        topLeft = Offset(pos.x - arcR, pos.y - 26f * s - arcR * 0.75f),
                        size = Size(arcR * 2f, arcR * 1.5f),
                        style = Stroke(width = 8f * s * trailAlpha + 2f, cap = StrokeCap.Round)
                    )
                }
                HeroClass.SHADE -> {
                    // X-shaped twin shadow slash!
                    val len = 30f * s * (0.4f + 0.6f * prog)
                    val cxS = pos.x + dir * 20f * s
                    val cyS = pos.y - 24f * s
                    drawLine(attackColor.copy(alpha = trailAlpha), Offset(cxS - len * 0.6f, cyS - len * 0.5f), Offset(cxS + len * 0.6f, cyS + len * 0.5f), 4.5f * s, StrokeCap.Round)
                    drawLine(Color(0xFFE040FB).copy(alpha = trailAlpha), Offset(cxS + len * 0.6f, cyS - len * 0.5f), Offset(cxS - len * 0.6f, cyS + len * 0.5f), 4.5f * s, StrokeCap.Round)
                }
                HeroClass.ARCANIST, HeroClass.CLERIC -> {
                    // Spinning Aether / Sun Rune Ring around hero!
                    val r = 30f * s * (0.65f + 0.45f * prog)
                    drawCircle(attackColor.copy(alpha = trailAlpha), r, Offset(pos.x, pos.y - 26f * s), style = Stroke(3.5f * s))
                    drawCircle(attackColor.copy(alpha = trailAlpha * 0.25f), r * 0.75f, Offset(pos.x, pos.y - 26f * s))
                }
                HeroClass.RANGER -> {
                    // Glowing bowstring flash & arrow streak
                    drawLine(
                        attackColor.copy(alpha = trailAlpha),
                        Offset(pos.x + dir * 10f * s, pos.y - 26f * s),
                        Offset(pos.x + dir * (22f + 34f * prog) * s, pos.y - 26f * s),
                        4f * s,
                        StrokeCap.Round
                    )
                }
            }
        }

        withTransform({ rotate(if (heroClass == HeroClass.RANGER) 0f else swingAngle, pivot = Offset(pos.x + dir * 13f * s, pos.y - 24f * s)) }) {
            when (heroClass) {
                HeroClass.VANGUARD -> {
                    drawLine(Color(0xFFE2E8F0), Offset(pos.x + dir * 13f * s, pos.y - 22f * s), Offset(pos.x + dir * 25f * s, pos.y - 56f * s), 6.5f * s, StrokeCap.Round)
                    if (attackSwing) {
                        drawLine(attackColor.copy(alpha = 0.85f), Offset(pos.x + dir * 14f * s, pos.y - 24f * s), Offset(pos.x + dir * 25f * s, pos.y - 56f * s), 3f * s, StrokeCap.Round)
                    }
                    drawLine(Color(0xFFFFD882), Offset(pos.x + dir * 9f * s, pos.y - 26f * s), Offset(pos.x + dir * 19f * s, pos.y - 22f * s), 4f * s)
                }
                HeroClass.WARDEN -> {
                    val bashPush = if (attackSwing) dir * sin(prog * PI.toFloat()) * 8f * s else 0f
                    drawRoundRect(Color(0xFF1E4E8C), Offset(pos.x - dir * 22f * s + bashPush, pos.y - 34f * s), Size(14f * s, 24f * s), CornerRadius(5f * s))
                    drawRoundRect(Color(0xFFFFD882), Offset(pos.x - dir * 22f * s + bashPush, pos.y - 34f * s), Size(14f * s, 24f * s), CornerRadius(5f * s), style = Stroke(2f * s))
                    drawLine(Color(0xFFE2E8F0), Offset(pos.x + dir * 13f * s, pos.y - 22f * s), Offset(pos.x + dir * 22f * s, pos.y - 46f * s), 4.5f * s, StrokeCap.Round)
                }
                HeroClass.RANGER -> {
                    val pull = if (attackSwing) sin(prog * PI.toFloat()) * 7f * s else 0f
                    drawArc(Color(0xFFC68642), if (dir > 0) -70f else 110f, 140f, false, Offset(pos.x + dir * 4f * s, pos.y - 42f * s), Size(22f * s, 32f * s), style = Stroke(3.5f * s))
                    // Bowstring pulled back
                    val bowX = pos.x + dir * 14f * s
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(bowX, pos.y - 40f * s), Offset(bowX - dir * pull, pos.y - 26f * s), 1.5f * s)
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(bowX, pos.y - 12f * s), Offset(bowX - dir * pull, pos.y - 26f * s), 1.5f * s)
                }
                HeroClass.SHADE -> {
                    drawLine(Color(0xFFCE93D8), Offset(pos.x + dir * 13f * s, pos.y - 22f * s), Offset(pos.x + dir * 27f * s, pos.y - 34f * s), 4.5f * s, StrokeCap.Round)
                    drawLine(Color(0xFFCE93D8), Offset(pos.x - dir * 13f * s, pos.y - 22f * s), Offset(pos.x - dir * 25f * s, pos.y - 32f * s), 4.5f * s, StrokeCap.Round)
                }
                HeroClass.ARCANIST -> {
                    drawLine(Color(0xFF795548), Offset(pos.x + dir * 15f * s, pos.y - 8f * s), Offset(pos.x + dir * 19f * s, pos.y - 52f * s), 4f * s, StrokeCap.Round)
                    val orbR = (if (attackSwing) 9.5f else 6.5f) * s
                    drawCircle(Color(0xFF3CE5E0), orbR, Offset(pos.x + dir * 19f * s, pos.y - 54f * s))
                    if (attackSwing) {
                        drawCircle(Color.White, 4.5f * s, Offset(pos.x + dir * 19f * s, pos.y - 54f * s))
                    }
                }
                HeroClass.CLERIC -> {
                    drawLine(Color(0xFFD69E2E), Offset(pos.x + dir * 15f * s, pos.y - 10f * s), Offset(pos.x + dir * 18f * s, pos.y - 48f * s), 4f * s, StrokeCap.Round)
                    val orbR = (if (attackSwing) 10f else 7f) * s
                    drawCircle(Color(0xFFFFF176), orbR, Offset(pos.x + dir * 18f * s, pos.y - 50f * s))
                }
            }
        }
    }
}

private fun DrawScope.drawStylizedMonster(pos: Offset, shape: String, color: Color, s: Float, timeSec: Float) {
    val bob = sin(timeSec * 4.5f + pos.x) * 3f
    when (shape) {
        "CHAMPION" -> {
            // Armored PvP Rival Gladiator Champion
            drawRoundRect(Color(0xFF8E1B3A), Offset(pos.x - 14f * s, pos.y - 38f * s + bob), Size(28f * s, 28f * s), CornerRadius(8f * s))
            drawRoundRect(color, Offset(pos.x - 12f * s, pos.y - 34f * s + bob), Size(24f * s, 24f * s), CornerRadius(7f * s))
            drawRoundRect(Color(0xFFFFD882), Offset(pos.x - 12f * s, pos.y - 34f * s + bob), Size(24f * s, 24f * s), CornerRadius(7f * s), style = Stroke(2.2f * s))
            // Horned Gladiator Helm
            drawCircle(Color(0xFF2B2D42), 13f * s, Offset(pos.x, pos.y - 46f * s + bob))
            drawLine(Color(0xFFFFD882), Offset(pos.x - 10f * s, pos.y - 52f * s + bob), Offset(pos.x - 18f * s, pos.y - 64f * s + bob), 3.5f * s, StrokeCap.Round)
            drawLine(Color(0xFFFFD882), Offset(pos.x + 10f * s, pos.y - 52f * s + bob), Offset(pos.x + 18f * s, pos.y - 64f * s + bob), 3.5f * s, StrokeCap.Round)
            // Visor glowing crimson eyes
            drawCircle(Color(0xFFFF3D57), 2.8f * s, Offset(pos.x - 4.5f * s, pos.y - 45f * s + bob))
            drawCircle(Color(0xFFFF3D57), 2.8f * s, Offset(pos.x + 4.5f * s, pos.y - 45f * s + bob))
            // Rival Greatsword
            drawLine(Color(0xFFFF8A80), Offset(pos.x + 14f * s, pos.y - 20f * s + bob), Offset(pos.x + 28f * s, pos.y - 54f * s + bob), 5.5f * s, StrokeCap.Round)
        }
        "TURTLE" -> {
            drawOval(Color(0xFF1F4E4A), Offset(pos.x - 24f * s, pos.y - 28f * s + bob), Size(48f * s, 26f * s))
            drawOval(color, Offset(pos.x - 20f * s, pos.y - 26f * s + bob), Size(40f * s, 20f * s))
            drawCircle(Color(0xFF4DB6AC), 9f * s, Offset(pos.x + 22f * s, pos.y - 18f * s + bob))
            drawCircle(Color.Yellow, 2.2f * s, Offset(pos.x + 25f * s, pos.y - 20f * s + bob))
        }
        "BAT", "WYVERN" -> {
            val flap = sin(timeSec * 12f) * 14f * s
            val wL = Path().apply { moveTo(pos.x, pos.y - 26f * s); lineTo(pos.x - 32f * s, pos.y - 34f * s - flap); lineTo(pos.x - 16f * s, pos.y - 16f * s); close() }
            val wR = Path().apply { moveTo(pos.x, pos.y - 26f * s); lineTo(pos.x + 32f * s, pos.y - 34f * s - flap); lineTo(pos.x + 16f * s, pos.y - 16f * s); close() }
            drawPath(wL, color.copy(alpha = 0.85f))
            drawPath(wR, color.copy(alpha = 0.85f))
            drawCircle(color, 13f * s, Offset(pos.x, pos.y - 26f * s))
            drawCircle(Color(0xFFFF5252), 2.5f * s, Offset(pos.x - 4f * s, pos.y - 28f * s))
            drawCircle(Color(0xFFFF5252), 2.5f * s, Offset(pos.x + 4f * s, pos.y - 28f * s))
        }
        "VAELOR", "GOLEM" -> {
            drawRoundRect(Color(0xFF28204B), Offset(pos.x - 22f * s, pos.y - 44f * s + bob), Size(44f * s, 40f * s), CornerRadius(12f * s))
            drawRoundRect(color, Offset(pos.x - 22f * s, pos.y - 44f * s + bob), Size(44f * s, 40f * s), CornerRadius(12f * s), style = Stroke(3.5f * s))
            drawCircle(Color(0xFF00E5FF), 8f * s, Offset(pos.x, pos.y - 26f * s + bob))
            val crown = Path().apply {
                moveTo(pos.x - 14f * s, pos.y - 44f * s + bob)
                lineTo(pos.x, pos.y - 64f * s + bob)
                lineTo(pos.x + 14f * s, pos.y - 44f * s + bob)
                close()
            }
            drawPath(crown, color)
            drawCircle(Color(0xFFFFD600), 3.5f * s, Offset(pos.x - 7f * s, pos.y - 36f * s + bob))
            drawCircle(Color(0xFFFFD600), 3.5f * s, Offset(pos.x + 7f * s, pos.y - 36f * s + bob))
        }
        else -> {
            drawOval(color, Offset(pos.x - 18f * s, pos.y - 24f * s + bob), Size(36f * s, 20f * s))
            drawCircle(color, 11f * s, Offset(pos.x + 12f * s, pos.y - 26f * s + bob))
            drawCircle(Color(0xFFFFEB3B), 2.4f * s, Offset(pos.x + 16f * s, pos.y - 28f * s + bob))
        }
    }
}
