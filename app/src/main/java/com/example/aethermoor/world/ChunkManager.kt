package com.example.aethermoor.world

import com.example.aethermoor.data.ZoneDefinition
import com.example.aethermoor.entity.SceneryProp
import kotlin.math.floor
import kotlin.random.Random

/**
 * GDD 18.2 Chunk Streaming (64x64m chunks, 5x5 active grid) + deterministic biome prop generation + frustum culling.
 */
class ChunkManager {
    companion object {
        const val CHUNK_SIZE = 64f
    }

    private val loadedChunks = LinkedHashMap<Pair<Int, Int>, List<SceneryProp>>()
    private var activeZoneId: String = ""

    fun resetForZone(zoneId: String) {
        if (activeZoneId != zoneId) {
            loadedChunks.clear()
            activeZoneId = zoneId
        }
    }

    fun updateActiveChunks(zone: ZoneDefinition, playerX: Float, playerY: Float) {
        resetForZone(zone.id)
        val cx = floor(playerX / CHUNK_SIZE).toInt()
        val cy = floor(playerY / CHUNK_SIZE).toInt()

        val keep = HashSet<Pair<Int, Int>>(25)
        for (dx in -2..2) {
            for (dy in -2..2) {
                val key = (cx + dx) to (cy + dy)
                keep.add(key)
                if (!loadedChunks.containsKey(key)) {
                    loadedChunks[key] = generateChunkProps(zone, key.first, key.second)
                }
            }
        }
        val toRemove = loadedChunks.keys.filter { it !in keep }
        toRemove.forEach { loadedChunks.remove(it) }
    }

    fun visibleProps(camX: Float, camY: Float, viewHalfW: Float, viewHalfH: Float, highLod: Boolean): List<SceneryProp> {
        val minX = camX - viewHalfW - 6f
        val maxX = camX + viewHalfW + 6f
        val minY = camY - viewHalfH - 6f
        val maxY = camY + viewHalfH + 6f
        val out = ArrayList<SceneryProp>(64)
        loadedChunks.values.forEach { list ->
            for (i in list.indices) {
                val p = list[i]
                if (!highLod && p.kind == "FLOWER") continue
                if (p.x in minX..maxX && p.y in minY..maxY) {
                    out.add(p)
                }
            }
        }
        return out
    }

    private fun generateChunkProps(zone: ZoneDefinition, cx: Int, cy: Int): List<SceneryProp> {
        val originX = cx * CHUNK_SIZE
        val originY = cy * CHUNK_SIZE
        if (originX < -CHUNK_SIZE || originY < -CHUNK_SIZE || originX > zone.width + CHUNK_SIZE || originY > zone.height + CHUNK_SIZE) {
            return emptyList()
        }
        val seed = (zone.id.hashCode() * 73856093) xor (cx * 19349663) xor (cy * 83492791)
        val rng = Random(seed)
        val props = mutableListOf<SceneryProp>()

        // Add scenic water pool near fishing nodes in open-world zones
        if (!zone.isDungeon && cx == 1 && cy == 1) {
            props.add(SceneryProp("WATER_POOL", 101f, 92f, 11f, seed + 1))
        }
        if (zone.id == "crystal_lakes" && cx == 1 && cy == 1) {
            props.add(SceneryProp("WATER_POOL", 78f, 102f, 14f, seed + 2))
        }

        val count = if (zone.isDungeon) 14 else 22
        repeat(count) { idx ->
            val px = originX + rng.nextFloat() * CHUNK_SIZE
            val py = originY + rng.nextFloat() * CHUNK_SIZE
            // Keep spawn & altar plaza clear
            val dSpawn = (px - zone.spawnX) * (px - zone.spawnX) + (py - zone.spawnY) * (py - zone.spawnY)
            val dAltar = (px - zone.altarX) * (px - zone.altarX) + (py - zone.altarY) * (py - zone.altarY)
            if (dSpawn < 110f || dAltar < 80f) return@repeat

            val kind = when {
                zone.isDungeon -> if (idx % 2 == 0) "CRYSTAL" else "ROCK"
                zone.id == "sky_islands" -> when (idx % 4) {
                    0 -> "SKY_ISLAND"
                    1 -> "CRYSTAL"
                    2 -> "RUIN"
                    else -> "FLOWER"
                }
                zone.id == "lunareach" -> when (idx % 4) {
                    0, 1 -> "PINE"
                    2 -> "RUIN"
                    else -> "FLOWER"
                }
                else -> when (idx % 5) {
                    0, 1 -> "TREE"
                    2 -> "ROCK"
                    3 -> "RUIN"
                    else -> "FLOWER"
                }
            }
            val r = when (kind) {
                "TREE", "PINE" -> 2.1f + rng.nextFloat() * 1.1f
                "SKY_ISLAND" -> 4.2f + rng.nextFloat() * 2.0f
                "RUIN", "CRYSTAL" -> 1.8f + rng.nextFloat() * 0.9f
                "ROCK" -> 1.4f + rng.nextFloat() * 0.8f
                else -> 0.8f
            }
            props.add(SceneryProp(kind, px, py, r, seed + idx * 17))
        }
        return props
    }
}
