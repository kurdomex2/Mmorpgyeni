package com.example.aethermoor.entity

import com.example.aethermoor.core.StatusEffectType
import com.example.aethermoor.data.ItemInstance

data class ActiveStatusEffect(
    val type: StatusEffectType,
    var remainingSec: Float,
    val totalSec: Float,
    val tickDamage: Float = 0f,
    var tickTimer: Float = 1.0f
)

enum class MobAiState { IDLE, CHASE, ATTACK, LEASH, DEAD }

data class MobEntity(
    val uid: String,
    val defId: String,
    val nameTr: String,
    val nameEn: String,
    val level: Int,
    val maxHp: Int,
    var hp: Int,
    val physAtk: Float,
    val defense: Float,
    val aggressive: Boolean,
    val aggroRange: Float,
    val leashRange: Float,
    val attackRange: Float,
    val moveSpeed: Float,
    val xp: Int,
    val goldMin: Int,
    val goldMax: Int,
    val respawnSec: Float,
    val isBoss: Boolean,
    val isElite: Boolean,
    val colorHex: Long,
    val shape: String,
    val spawnX: Float,
    val spawnY: Float,
    var x: Float,
    var y: Float,
    var facingX: Float = 0f,
    var facingY: Float = 1f,
    var state: MobAiState = MobAiState.IDLE,
    var attackCooldown: Float = 0f,
    var specialCooldown: Float = 4.5f,
    var respawnTimer: Float = 0f,
    var wanderTimer: Float = 2f,
    var wanderTargetX: Float = spawnX,
    var wanderTargetY: Float = spawnY,
    var hitFlashTimer: Float = 0f,
    var bossPhase: Int = 1,
    var bossShieldHp: Int = 0,
    var enrageTimer: Float = 480f,
    var ccDimCount: Int = 0,
    var ccImmuneTimer: Float = 0f,
    val statusEffects: MutableList<ActiveStatusEffect> = mutableListOf()
)

data class LootDropEntity(
    val uid: String,
    val x: Float,
    val y: Float,
    val gold: Int = 0,
    val item: ItemInstance? = null,
    val labelTr: String,
    val labelEn: String,
    val colorHex: Long,
    var lifetimeSec: Float = 45f
)

data class ResourceNodeEntity(
    val id: String,
    val kind: String, // FISH, ORE, HERB, SKY_CHEST
    val x: Float,
    val y: Float,
    val itemId: String,
    var hitsRemaining: Int = 3,
    var depletedTimer: Float = 0f
)

data class TelegraphZone(
    val uid: String,
    val sourceMobUid: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    var elapsed: Float,
    val duration: Float,
    val damage: Float,
    val label: String = ""
)

data class ProjectileEntity(
    val uid: String,
    var x: Float,
    var y: Float,
    val targetMobUid: String,
    val speed: Float,
    val colorHex: Long,
    val damage: Int,
    val isCrit: Boolean,
    val isBlock: Boolean,
    val isDodge: Boolean,
    val statusEffect: StatusEffectType = StatusEffectType.NONE,
    val statusDur: Float = 0f,
    val aoeRadius: Float = 0f
)

data class VisualEffectEntity(
    val uid: String,
    val kind: String, // SLASH, AOE_RING, HEAL, LEVEL_UP, DODGE_TRAIL
    val x: Float,
    val y: Float,
    val radius: Float,
    val angleRad: Float,
    val colorHex: Long,
    var elapsed: Float = 0f,
    val duration: Float = 0.4f
)

data class FloatingCombatText(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var text: String = "",
    var colorHex: Long = 0xFFFFFFFFL,
    var scale: Float = 1f,
    var elapsed: Float = 0f,
    var duration: Float = 0.95f
)

data class SceneryProp(
    val kind: String, // TREE, PINE, ROCK, CRYSTAL, RUIN, FLOWER, WATER_POOL, SKY_ISLAND
    val x: Float,
    val y: Float,
    val radius: Float,
    val seed: Int
)

data class ParticleEntity(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var z: Float = 0f,
    var vz: Float = 0f,
    var size: Float = 5f,
    var colorHex: Long = 0xFFFFD882L,
    var elapsed: Float = 0f,
    var duration: Float = 0.45f
)

data class HeroEmoteBubble(
    val icon: String,
    val labelTr: String,
    val labelEn: String,
    var remainingSec: Float = 3.0f
)
