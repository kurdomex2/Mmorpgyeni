package com.example.aethermoor.engine

import com.example.aethermoor.audio.SoundEffect
import com.example.aethermoor.combat.CombatFormulas
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.aethermoor.entity.*
import com.example.aethermoor.input.BufferedAction
import com.example.aethermoor.input.ControlInputState
import com.example.aethermoor.input.InputBuffer
import com.example.aethermoor.items.ItemSystem
import com.example.aethermoor.lifeskills.FishingMiniGameState
import com.example.aethermoor.lifeskills.LifeSkillSystem
import com.example.aethermoor.pets_mounts.MountFlightState
import com.example.aethermoor.pets_mounts.PetMountSystem
import com.example.aethermoor.quests.AutoWalkTarget
import com.example.aethermoor.quests.QuestEngine
import com.example.aethermoor.social.AchievementCatalog
import com.example.aethermoor.social.HeroEmote
import com.example.aethermoor.social.MailMessage
import com.example.aethermoor.social.PvPBalanceRules
import com.example.aethermoor.world.ChunkManager
import java.util.UUID
import kotlin.math.*
import kotlin.random.Random

data class NearbyInteraction(
    val kind: String, // NPC, PORTAL, FISH, ORE, HERB, SKY_CHEST
    val id: String,
    val labelTr: String,
    val labelEn: String
)

data class WorldRenderSnapshot(
    val frameTick: Long = 0L,
    val fps: Int = 60,
    val zone: ZoneDefinition? = null,
    val playerX: Float = 80f,
    val playerY: Float = 82f,
    val facingX: Float = 0f,
    val facingY: Float = 1f,
    val isMoving: Boolean = false,
    val walkPhase: Float = 0f,
    val attackAnimTimer: Float = 0f,
    val attackProgress: Float = 0f,
    val attackDuration: Float = 0.28f,
    val lastSkillColorHex: Long = 0xFFFFD882L,
    val lungeX: Float = 0f,
    val lungeY: Float = 0f,
    val screenShake: Float = 0f,
    val dayTimeSec: Float = 0f,
    val comboStep: Int = 0,
    val hp: Int = 200,
    val maxHp: Int = 200,
    val resource: Float = 100f,
    val maxResource: Float = 100f,
    val isDead: Boolean = false,
    val inCombatTimer: Float = 0f,
    val dodgeCooldown: Float = 0f,
    val dodgeTimer: Float = 0f,
    val gcdTimer: Float = 0f,
    val skillCooldowns: Map<String, Float> = emptyMap(),
    val playerEffects: List<ActiveStatusEffect> = emptyList(),
    val targetMobUid: String? = null,
    val mobs: List<MobEntity> = emptyList(),
    val lootDrops: List<LootDropEntity> = emptyList(),
    val resourceNodes: List<ResourceNodeEntity> = emptyList(),
    val telegraphs: List<TelegraphZone> = emptyList(),
    val projectiles: List<ProjectileEntity> = emptyList(),
    val vfx: List<VisualEffectEntity> = emptyList(),
    val particles: List<ParticleEntity> = emptyList(),
    val floatingTexts: List<FloatingCombatText> = emptyList(),
    val sceneryProps: List<SceneryProp> = emptyList(),
    val petX: Float = 78f,
    val petY: Float = 83f,
    val mountFlight: MountFlightState = MountFlightState(),
    val autoWalk: AutoWalkTarget? = null,
    val nearbyInteraction: NearbyInteraction? = null,
    val fishingState: FishingMiniGameState = FishingMiniGameState(),
    val dungeonDifficulty: DungeonDifficulty = DungeonDifficulty.NORMAL,
    val dungeonCleared: Boolean = false,
    val activeEmote: HeroEmoteBubble? = null,
    val isPvpArena: Boolean = false,
    val arenaResultTr: String? = null,
    val arenaResultEn: String? = null,
    val worldBossAlive: Boolean = true,
    val worldBossCooldownSec: Float = 0f
)

class WorldSimulation(
    private val catalog: GameCatalog,
    private val onSound: (SoundEffect) -> Unit,
    private val onToast: (String, String) -> Unit,
    private val onProfileMutated: ((CharacterProfile) -> CharacterProfile) -> Unit,
    private val onSystemChat: (String, String) -> Unit = { _, _ -> }
) {
    val chunkManager = ChunkManager()
    val inputState = ControlInputState()
    val inputBuffer = InputBuffer(150L)

    private var zone: ZoneDefinition = catalog.zones["solhaven"]!!
    private var dungeonDifficulty: DungeonDifficulty = DungeonDifficulty.NORMAL
    private var dungeonCleared: Boolean = false

    private var playerX = 80f
    private var playerY = 82f
    private var facingX = 0f
    private var facingY = 1f
    private var walkPhase = 0f
    private var attackAnimTimer = 0f
    private var attackDuration = 0.28f
    private var lastSkillColorHex = 0xFFFFD882L
    private var lungeX = 0f
    private var lungeY = 0f
    private var screenShake = 0f
    private var dayTimeSec = 35f // starts in warm late-morning daylight
    private var footstepDustTimer = 0f
    private var comboStep = 0
    private var comboResetTimer = 0f

    private var hp = 200
    private var maxHp = 200
    private var resource = 100f
    private var maxResource = 100f
    private var isDead = false
    private var inCombatTimer = 0f
    private var gcdTimer = 0f
    private var dodgeCooldown = 0f
    private var dodgeTimer = 0f
    private var dodgeDirX = 0f
    private var dodgeDirY = 0f
    private var petX = 78f
    private var petY = 83f
    private var targetMobUid: String? = null
    private var activeEmote: HeroEmoteBubble? = null
    private var arenaResultTr: String? = null
    private var arenaResultEn: String? = null
    private var worldBossAlive: Boolean = true
    private var worldBossCooldownSec: Float = 0f

    private val skillCooldowns = mutableMapOf<String, Float>()
    private val playerEffects = mutableListOf<ActiveStatusEffect>()
    private val mobs = mutableListOf<MobEntity>()
    private val lootDrops = mutableListOf<LootDropEntity>()
    private val resourceNodes = mutableListOf<ResourceNodeEntity>()
    private val telegraphs = mutableListOf<TelegraphZone>()
    private val projectiles = mutableListOf<ProjectileEntity>()
    private val vfx = mutableListOf<VisualEffectEntity>()

    // Object-pooled floating combat texts & particles (GDD 18.2)
    private val textPool = ObjectPool(
        maxSize = 48,
        factory = { FloatingCombatText() },
        reset = { it.active = false; it.elapsed = 0f }
    )
    private val activeTexts = mutableListOf<FloatingCombatText>()

    private val particlePool = ObjectPool(
        maxSize = 120,
        factory = { ParticleEntity() },
        reset = { it.active = false; it.elapsed = 0f }
    )
    private val activeParticles = mutableListOf<ParticleEntity>()

    private var mountFlight = MountFlightState()
    private var autoWalkTarget: AutoWalkTarget? = null
    private var fishingState = FishingMiniGameState()
    private var frameTick = 0L
    private var reachedPoints = mutableSetOf<String>()

    fun loadZone(
        profile: CharacterProfile,
        zoneId: String,
        difficulty: DungeonDifficulty = DungeonDifficulty.NORMAL,
        useSavedPos: Boolean = false
    ) {
        val nextZone = catalog.zones[zoneId] ?: catalog.zones["solhaven"]!!
        zone = nextZone
        dungeonDifficulty = difficulty
        dungeonCleared = false
        arenaResultTr = null
        arenaResultEn = null
        chunkManager.resetForZone(nextZone.id)
        playerX = if (useSavedPos) profile.posX.coerceIn(8f, nextZone.width - 8f) else nextZone.spawnX
        playerY = if (useSavedPos) profile.posY.coerceIn(8f, nextZone.height - 8f) else nextZone.spawnY
        petX = playerX - 2.2f
        petY = playerY + 1.2f
        targetMobUid = null
        autoWalkTarget = null
        fishingState = FishingMiniGameState()
        telegraphs.clear()
        projectiles.clear()
        vfx.clear()
        lootDrops.clear()
        activeTexts.forEach { textPool.recycle(it) }
        activeTexts.clear()
        activeParticles.forEach { particlePool.recycle(it) }
        activeParticles.clear()
        screenShake = 0f

        if (!nextZone.flightAllowed && mountFlight.isFlying) {
            mountFlight = mountFlight.copy(isFlying = false, altitudeMeters = 0f, isBoosting = false)
            onToast("Bu alanda uçuş kapalı!", "Flight disabled in this area!")
        }

        val stats = computeStats(profile)
        maxHp = stats.maxHp
        hp = if (isDead) stats.maxHp else hp.coerceIn(1, stats.maxHp)
        isDead = false
        maxResource = if (profile.heroClass.resourceType == ResourceType.MANA) stats.maxMp.toFloat() else 100f
        resource = if (profile.heroClass.resourceType == ResourceType.MANA) maxResource else 45f

        mobs.clear()
        nextZone.spawns.forEach { sp ->
            val def = catalog.mobs[sp.mobId] ?: return@forEach
            repeat(sp.count) { idx ->
                val angle = (idx.toFloat() / sp.count.coerceAtLeast(1)) * (2f * PI.toFloat())
                val dist = if (sp.count > 1) sp.radius * 0.55f else 0f
                val sx = (sp.x + cos(angle) * dist).coerceIn(6f, nextZone.width - 6f)
                val sy = (sp.y + sin(angle) * dist).coerceIn(6f, nextZone.height - 6f)
                mobs.add(spawnMobInstance(def, sx, sy, nextZone.isDungeon, difficulty))
            }
        }

        resourceNodes.clear()
        nextZone.nodes.forEach { nd ->
            resourceNodes.add(ResourceNodeEntity(nd.id, nd.kind, nd.x, nd.y, nd.itemId))
        }
        chunkManager.updateActiveChunks(zone, playerX, playerY)
    }

    private fun spawnMobInstance(
        def: MobDefinition,
        sx: Float,
        sy: Float,
        isDungeon: Boolean,
        diff: DungeonDifficulty
    ): MobEntity {
        val isElite = !def.isBoss && Random.nextFloat() < 0.08f // slightly boosted from 2% so players experience Elites often
        val hpMult = (if (isElite) 2.4f else 1f) * (if (isDungeon) diff.hpMult else 1f)
        val atkMult = (if (isElite) 1.3f else 1f) * (if (isDungeon) diff.atkMult else 1f)
        val totalHp = (def.hp * hpMult).roundToInt()
        return MobEntity(
            uid = UUID.randomUUID().toString(),
            defId = def.id,
            nameTr = if (isElite) "Elit ${def.nameTr}" else def.nameTr,
            nameEn = if (isElite) "Elite ${def.nameEn}" else def.nameEn,
            level = def.level,
            maxHp = totalHp,
            hp = totalHp,
            physAtk = def.physAtk * atkMult,
            defense = def.defense,
            aggressive = def.aggressive,
            aggroRange = def.aggroRange,
            leashRange = def.leashRange,
            attackRange = def.attackRange,
            moveSpeed = def.moveSpeed,
            xp = (def.xp * (if (isElite) 2.2f else 1f)).roundToInt(),
            goldMin = def.goldMin,
            goldMax = def.goldMax,
            respawnSec = def.respawnSec,
            isBoss = def.isBoss,
            isElite = isElite,
            colorHex = def.colorHex,
            shape = def.shape,
            spawnX = sx,
            spawnY = sy,
            x = sx,
            y = sy
        )
    }

    fun computeStats(profile: CharacterProfile): DerivedStats {
        val activeMount = if (mountFlight.isMounted) profile.selectedMountId?.let { catalog.mounts[it] } else null
        val titleBonus = AchievementCatalog.activeTitleBonus(profile.activeTitleId)
        val hasAtkBuff = playerEffects.any { it.type == StatusEffectType.ATK_UP }
        return CombatFormulas.calculateDerivedStats(
            heroClass = profile.heroClass,
            race = profile.race,
            level = profile.level,
            equipment = profile.equipment,
            activePets = profile.ownedPets,
            mountedMount = activeMount,
            catalog = catalog,
            titleBonusPct = titleBonus,
            hasAtkUpBuff = hasAtkBuff,
            guildAtkBonusPct = profile.social.guild.atkBonusPct,
            guildXpGoldBonusPct = profile.social.guild.xpAndGoldBonusPct
        )
    }

    fun triggerEmote(emote: HeroEmote) {
        activeEmote = HeroEmoteBubble(emote.icon, emote.labelTr, emote.labelEn, remainingSec = 3.2f)
        spawnParticles(playerX, playerY, 0xFFFFD882L, count = 8, speed = 2.6f, size = 5f)
        onSound(SoundEffect.LOOT)
    }

    fun requestBasicAttack() {
        inputBuffer.queue(BufferedAction.BasicAttack)
    }

    fun requestSkill(slotIndex: Int) {
        inputBuffer.queue(BufferedAction.CastSkill(slotIndex))
    }

    fun requestDodge() {
        inputBuffer.queue(BufferedAction.Dodge)
    }

    fun cycleTarget() {
        val alive = mobs.filter { it.state != MobAiState.DEAD }
            .sortedBy { dist(playerX, playerY, it.x, it.y) }
            .filter { dist(playerX, playerY, it.x, it.y) <= 22f }
        if (alive.isEmpty()) {
            targetMobUid = null
            return
        }
        val curIdx = alive.indexOfFirst { it.uid == targetMobUid }
        targetMobUid = alive[(curIdx + 1) % alive.size].uid
    }

    fun selectTargetAtWorld(wx: Float, wy: Float) {
        val clicked = mobs.filter { it.state != MobAiState.DEAD }
            .minByOrNull { dist(wx, wy, it.x, it.y) }
        if (clicked != null && dist(wx, wy, clicked.x, clicked.y) <= 4.5f) {
            targetMobUid = clicked.uid
        }
    }

    fun toggleMount(profile: CharacterProfile) {
        if (isDead) return
        if (mountFlight.isMounted || mountFlight.isSummoning) {
            mountFlight = mountFlight.copy(isMounted = false, isSummoning = false, summonProgress = 0f, isFlying = false, altitudeMeters = 0f, isBoosting = false)
            return
        }
        if (inCombatTimer > 0f) {
            onToast("Savaşta binek çağrılamaz!", "Cannot summon mount in combat!")
            return
        }
        val mId = profile.selectedMountId ?: profile.ownedMountIds.firstOrNull()
        val mDef = mId?.let { catalog.mounts[it] }
        if (mDef == null) {
            onToast("Önce bir binek edinmelisin!", "Acquire a mount first!")
            return
        }
        onSound(SoundEffect.MOUNT)
        mountFlight = mountFlight.copy(
            isSummoning = true,
            summonProgress = 0f,
            maxFlightStamina = mDef.flightStamina.coerceAtLeast(1f),
            flightStamina = mDef.flightStamina.coerceAtLeast(1f)
        )
    }

    fun startAutoWalk(target: AutoWalkTarget?) {
        autoWalkTarget = target
    }

    fun startFishing(nodeId: String) {
        autoWalkTarget = null
        fishingState = FishingMiniGameState(active = true, nodeId = nodeId, cursorPos = 0.08f, direction = 1f)
        onSound(SoundEffect.FISH_SPLASH)
    }

    fun cancelFishing() {
        fishingState = FishingMiniGameState(active = false)
    }

    fun hookFish(profile: CharacterProfile) {
        if (!fishingState.active) return
        val success = LifeSkillSystem.evaluateFishingHook(fishingState)
        if (success) {
            onSound(SoundEffect.LOOT)
            val fishDef = catalog.items["mat_silver_fish"]
            onProfileMutated { p ->
                var nextInv = if (fishDef != null) ItemSystem.addItemToInventory(p.inventory, fishDef, 1) else p.inventory
                val (nextQuests, ready) = QuestEngine.advanceQuests(p.quests, "FISH", "mat_silver_fish", 1, catalog)
                ready.forEach { onToast("Görev Hazır: ${it.titleTr}", "Quest Ready: ${it.titleEn}") }
                val nextLife = LifeSkillSystem.addLifeSkillXp(p.lifeSkills, LifeSkillType.FISHING, 35)
                val nextAch = p.unlockedAchievements + "ach_angler"
                p.copy(inventory = nextInv, quests = nextQuests, lifeSkills = nextLife, unlockedAchievements = nextAch)
            }
            spawnText(playerX, playerY - 1.5f, "+1 Balık!", 0xFF3CE5E0L, 1.15f)
            fishingState = fishingState.copy(active = false)
        } else {
            onSound(SoundEffect.ENHANCE_FAIL)
            spawnText(playerX, playerY - 1.5f, "Kaçtı!", 0xFFFF6B6BL, 1.0f)
            fishingState = fishingState.copy(active = false)
        }
    }

    fun interactNearby(profile: CharacterProfile, onOpenNpc: (ZoneNpcDef) -> Unit, onTravelZone: (String) -> Unit) {
        val near = findNearbyInteraction() ?: return
        when (near.kind) {
            "NPC" -> {
                val npc = zone.npcs.find { it.id == near.id } ?: return
                onProfileMutated { p ->
                    val (nq, ready) = QuestEngine.advanceQuests(p.quests, "TALK", npc.id, 1, catalog)
                    ready.forEach { onToast("Görev Hazır: ${it.titleTr}", "Quest Ready: ${it.titleEn}") }
                    p.copy(quests = nq)
                }
                onOpenNpc(npc)
            }
            "PORTAL" -> {
                val p = zone.portals.find { it.id == near.id } ?: return
                onTravelZone(p.targetZone)
            }
            "FISH" -> startFishing(near.id)
            "ORE" -> {
                val node = resourceNodes.find { it.id == near.id } ?: return
                if (node.depletedTimer > 0f) return
                onSound(SoundEffect.BLOCK)
                node.hitsRemaining--
                spawnText(node.x, node.y - 1f, "Kaz (${3 - node.hitsRemaining}/3)", 0xFFFFD54FL, 1f)
                if (node.hitsRemaining <= 0) {
                    node.depletedTimer = 45f
                    node.hitsRemaining = 3
                    val def = catalog.items[node.itemId]
                    onProfileMutated { p ->
                        val inv = if (def != null) ItemSystem.addItemToInventory(p.inventory, def, 2) else p.inventory
                        val (nq, ready) = QuestEngine.advanceQuests(p.quests, "MINE", node.itemId, 1, catalog)
                        ready.forEach { onToast("Görev Hazır: ${it.titleTr}", "Quest Ready: ${it.titleEn}") }
                        val life = LifeSkillSystem.addLifeSkillXp(p.lifeSkills, LifeSkillType.MINING, 30)
                        p.copy(inventory = inv, quests = nq, lifeSkills = life)
                    }
                    onSound(SoundEffect.LOOT)
                    spawnText(node.x, node.y - 1.4f, "+2 ${def?.nameTr ?: "Cevher"}", 0xFF4CD97BL, 1.15f)
                }
            }
            "HERB" -> {
                val node = resourceNodes.find { it.id == near.id } ?: return
                if (node.depletedTimer > 0f) return
                node.depletedTimer = 40f
                val def = catalog.items[node.itemId]
                onProfileMutated { p ->
                    val inv = if (def != null) ItemSystem.addItemToInventory(p.inventory, def, 2) else p.inventory
                    val (nq, ready) = QuestEngine.advanceQuests(p.quests, "COLLECT", node.itemId, 2, catalog)
                    ready.forEach { onToast("Görev Hazır: ${it.titleTr}", "Quest Ready: ${it.titleEn}") }
                    val life = LifeSkillSystem.addLifeSkillXp(p.lifeSkills, LifeSkillType.HERBALISM, 28)
                    p.copy(inventory = inv, quests = nq, lifeSkills = life)
                }
                onSound(SoundEffect.LOOT)
                spawnText(node.x, node.y - 1.4f, "+2 ${def?.nameTr ?: "Bitki"}", 0xFF69F0AEL, 1.15f)
            }
            "SKY_CHEST" -> {
                val node = resourceNodes.find { it.id == near.id } ?: return
                if (node.depletedTimer > 0f) return
                if (!mountFlight.isFlying && mountFlight.altitudeMeters < 15f) {
                    onToast("Gökyüzü sandığına ulaşmak için uçmalısın!", "Fly higher to open this Sky Chest!")
                    return
                }
                node.depletedTimer = 90f
                val def = catalog.items[node.itemId]
                onProfileMutated { p ->
                    val inv = if (def != null) ItemSystem.addItemToInventory(p.inventory, def, 2) else p.inventory
                    p.copy(inventory = inv, gold = p.gold + 250L, diamonds = p.diamonds + 10)
                }
                onSound(SoundEffect.LEVEL_UP)
                spawnText(node.x, node.y - 1.5f, "+250G +10◆", 0xFFFFD882L, 1.3f)
            }
        }
    }

    fun useQuickPotion(profile: CharacterProfile) {
        if (isDead) return
        val pot = profile.inventory.firstOrNull { it.defId == "potion_hp_medium" }
            ?: profile.inventory.firstOrNull { it.defId == "potion_hp_small" }
        if (pot == null) {
            onToast("Çantada can iksiri kalmadı!", "No healing potions left!")
            return
        }
        val def = catalog.items[pot.defId] ?: return
        val pvpHealMult = if (zone.id == "colosseum_arena") PvPBalanceRules.HEAL_MULTIPLIER else 1.0f
        val healAmt = (def.healHp.coerceAtLeast(100) * pvpHealMult).roundToInt()
        hp = (hp + healAmt).coerceAtMost(maxHp)
        onSound(SoundEffect.SPELL)
        spawnText(playerX, playerY - 1.5f, "+$healAmt HP", 0xFF34C77BL, 1.15f)
        spawnParticles(playerX, playerY, 0xFF34C77BL, count = 10, speed = 2.8f, size = 5f)
        vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "HEAL", playerX, playerY, 2.2f, 0f, 0xFF34C77BL, 0f, 0.55f))
        onProfileMutated { p ->
            val nextInv = ItemSystem.consumeItemCount(p.inventory, pot.defId, 1) ?: p.inventory
            p.copy(inventory = nextInv)
        }
    }

    fun respawnAtAltar(profile: CharacterProfile) {
        isDead = false
        val isPvp = zone.id == "colosseum_arena"
        playerX = zone.altarX
        playerY = zone.altarY
        val stats = computeStats(profile)
        maxHp = stats.maxHp
        hp = maxHp
        inCombatTimer = 0f
        playerEffects.clear()
        // GDD 6.6: PvE death reduces durability 5% (0 XP loss). PvP death has ZERO durability loss!
        if (isPvp) {
            onProfileMutated { p -> p.copy(posX = playerX, posY = playerY) }
            onToast("Arena'da dirildin (PvP'de dayanıklılık ve XP kaybı yok)", "Respawned in Arena (0 durability & 0 XP loss in PvP)")
        } else {
            onProfileMutated { p ->
                val degraded = p.equipment.mapValues { (_, inst) ->
                    val maxDur = catalog.items[inst.defId]?.maxDurability ?: 100
                    if (maxDur > 0) inst.copy(durability = (inst.durability - 5).coerceAtLeast(0)) else inst
                }
                p.copy(equipment = degraded, posX = playerX, posY = playerY)
            }
            onToast("Aether Sunağında dirildin (-%5 dayanıklılık, XP kaybı yok)", "Respawned at Aether Altar (-5% durability, 0 XP loss)")
        }
    }

    fun respawnHereWithCharm(profile: CharacterProfile) {
        val nextInv = ItemSystem.consumeItemCount(profile.inventory, "item_revive_charm", 1)
        if (nextInv == null) {
            onToast("Diriltme Tılsımı yok!", "No Revival Charm in bag!")
            return
        }
        isDead = false
        val stats = computeStats(profile)
        maxHp = stats.maxHp
        hp = maxHp
        onProfileMutated { it.copy(inventory = nextInv) }
        vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "HEAL", playerX, playerY, 3.0f, 0f, 0xFFFFD882L, 0f, 0.7f))
        onSound(SoundEffect.LEVEL_UP)
    }

    fun step(dtRaw: Float, profile: CharacterProfile, fps: Int, highLod: Boolean): WorldRenderSnapshot {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        frameTick++

        val stats = computeStats(profile)
        maxHp = stats.maxHp
        if (hp > maxHp) hp = maxHp
        maxResource = if (profile.heroClass.resourceType == ResourceType.MANA) stats.maxMp.toFloat() else 100f

        // Cooldowns, Day/Night & Visual Timers
        dayTimeSec = (dayTimeSec + dt) % 240f // 4-minute atmospheric day/dusk/night cycle
        if (screenShake > 0f) screenShake = (screenShake - dt * 3.8f).coerceAtLeast(0f)
        lungeX *= (1f - (dt * 12f).coerceAtMost(0.95f))
        lungeY *= (1f - (dt * 12f).coerceAtMost(0.95f))
        if (worldBossCooldownSec > 0f) {
            worldBossCooldownSec = (worldBossCooldownSec - dt).coerceAtLeast(0f)
            if (worldBossCooldownSec <= 0f) {
                worldBossAlive = true
                onSystemChat(
                    "Dünya Bossu Ignisrex Kızıl Kanyon'da yeniden belirdi!",
                    "World Boss Ignisrex has respawned in Crimson Canyon!"
                )
            }
        }
        activeEmote?.let { em ->
            em.remainingSec -= dt
            if (em.remainingSec <= 0f) activeEmote = null
        }

        if (gcdTimer > 0f) gcdTimer = (gcdTimer - dt).coerceAtLeast(0f)
        if (dodgeCooldown > 0f) dodgeCooldown = (dodgeCooldown - dt).coerceAtLeast(0f)
        if (dodgeTimer > 0f) dodgeTimer = (dodgeTimer - dt).coerceAtLeast(0f)
        if (attackAnimTimer > 0f) attackAnimTimer = (attackAnimTimer - dt).coerceAtLeast(0f)
        if (inCombatTimer > 0f) inCombatTimer = (inCombatTimer - dt).coerceAtLeast(0f)
        if (comboResetTimer > 0f) {
            comboResetTimer -= dt
            if (comboResetTimer <= 0f) comboStep = 0
        }

        val cdKeys = skillCooldowns.keys.toList()
        for (k in cdKeys) {
            val v = (skillCooldowns[k] ?: 0f) - dt
            if (v <= 0f) skillCooldowns.remove(k) else skillCooldowns[k] = v
        }

        // Fishing tick
        if (fishingState.active) {
            fishingState = LifeSkillSystem.stepFishing(fishingState, dt)
        }

        // Player Regeneration & Resource natural regen
        if (!isDead) {
            if (inCombatTimer <= 0f && hp < maxHp) {
                hp = (hp + (stats.recoveryPerSec * dt).roundToInt()).coerceAtMost(maxHp)
            }
            when (profile.heroClass.resourceType) {
                ResourceType.MANA -> resource = (resource + (4.5f + profile.level * 0.4f) * dt).coerceAtMost(maxResource)
                ResourceType.FOCUS -> resource = (resource + 6.5f * dt).coerceAtMost(100f)
                else -> {} // Fury/Bastion/Combo generated through combat actions
            }
        }

        // Player Status Effects
        updateStatusEffects(playerEffects, dt) { dmg ->
            if (!isDead) {
                hp = (hp - dmg).coerceAtLeast(0)
                if (hp <= 0) handlePlayerDeath()
            }
        }
        if (!isDead && playerEffects.any { it.type == StatusEffectType.REGEN }) {
            hp = (hp + (maxHp * 0.04f * dt).roundToInt().coerceAtLeast(1)).coerceAtMost(maxHp)
        }

        // Mount Summon Cast & Flight Physics
        val selectedMountDef = profile.selectedMountId?.let { catalog.mounts[it] }
        if (mountFlight.isSummoning) {
            val moved = abs(inputState.joyX) > 0.15f || abs(inputState.joyY) > 0.15f
            if (moved || inCombatTimer > 0f) {
                mountFlight = mountFlight.copy(isSummoning = false, summonProgress = 0f)
            } else {
                val prog = mountFlight.summonProgress + dt
                if (prog >= PetMountSystem.SUMMON_CAST_SEC) {
                    mountFlight = mountFlight.copy(isSummoning = false, summonProgress = 0f, isMounted = true)
                    onSound(SoundEffect.MOUNT)
                } else {
                    mountFlight = mountFlight.copy(summonProgress = prog)
                }
            }
        }
        mountFlight = PetMountSystem.updateFlight(
            state = mountFlight,
            dt = dt,
            mountDef = selectedMountDef,
            flightAllowed = zone.flightAllowed,
            ascending = inputState.ascending,
            descending = inputState.descending,
            boosting = inputState.boosting
        )
        if (mountFlight.altitudeMeters >= 40f && "ach_sky_rider" !in profile.unlockedAchievements) {
            onProfileMutated { it.copy(unlockedAchievements = it.unlockedAchievements + "ach_sky_rider") }
            onToast("Başarım: Bulut Süvarisi!", "Achievement: Sky Rider!")
        }

        // Process Buffered Manual Combat Input (150ms buffer per GDD 6.1)
        if (!isDead && !fishingState.active && !mountFlight.isFlying) {
            val stunned = playerEffects.any { it.type == StatusEffectType.STUN }
            if (!stunned && inputBuffer.peekValid()) {
                when (val action = inputBuffer.consumeIfValid()) {
                    is BufferedAction.Dodge -> executeDodge()
                    is BufferedAction.BasicAttack -> if (gcdTimer <= 0f) executeBasicAttack(profile, stats)
                    is BufferedAction.CastSkill -> if (gcdTimer <= 0f) executeSkill(action.slotIndex, profile, stats)
                    null -> {}
                }
            }
        } else if (mountFlight.isFlying && inputBuffer.peekValid()) {
            inputBuffer.clear()
            onToast("Uçarken savaş yapılamaz, önce iniş yap!", "Cannot fight while flying — land first!")
        }

        // Player Movement (Joystick overrides Auto-Walk; Dodge roll overrides normal walk)
        var isMoving = false
        if (!isDead && !fishingState.active) {
            val stunned = playerEffects.any { it.type == StatusEffectType.STUN }
            if (!stunned) {
                val slowMult = if (playerEffects.any { it.type == StatusEffectType.SLOW }) 0.6f else 1.0f
                val boostMult = if (mountFlight.isBoosting) 1.45f else 1.0f
                val moveSpd = stats.moveSpeed * slowMult * boostMult

                if (dodgeTimer > 0f) {
                    playerX = (playerX + dodgeDirX * 14.5f * dt).coerceIn(4f, zone.width - 4f)
                    playerY = (playerY + dodgeDirY * 14.5f * dt).coerceIn(4f, zone.height - 4f)
                    isMoving = true
                } else {
                    val jMag = hypot(inputState.joyX, inputState.joyY)
                    if (jMag > 0.08f) {
                        autoWalkTarget = null
                        val nx = inputState.joyX / jMag
                        val ny = inputState.joyY / jMag
                        facingX = nx
                        facingY = ny
                        playerX = (playerX + nx * moveSpd * jMag.coerceAtMost(1f) * dt).coerceIn(4f, zone.width - 4f)
                        playerY = (playerY + ny * moveSpd * jMag.coerceAtMost(1f) * dt).coerceIn(4f, zone.height - 4f)
                        isMoving = true
                    } else if (autoWalkTarget != null) {
                        val aw = autoWalkTarget!!
                        val dx = aw.x - playerX
                        val dy = aw.y - playerY
                        val d = hypot(dx, dy)
                        if (d <= 2.4f) {
                            autoWalkTarget = null
                        } else {
                            facingX = dx / d
                            facingY = dy / d
                            playerX = (playerX + facingX * moveSpd * dt).coerceIn(4f, zone.width - 4f)
                            playerY = (playerY + facingY * moveSpd * dt).coerceIn(4f, zone.height - 4f)
                            isMoving = true
                        }
                    }
                }
            }
        }
        if (isMoving) {
            walkPhase += dt * (if (mountFlight.isMounted) 12f else 9f)
            if (!mountFlight.isFlying) {
                footstepDustTimer -= dt
                if (footstepDustTimer <= 0f) {
                    footstepDustTimer = if (mountFlight.isMounted) 0.14f else 0.24f
                    spawnParticles(playerX, playerY + 0.15f, 0xFFD7CCC8L, count = 2, speed = 1.2f, size = 3.5f, duration = 0.36f)
                }
            }
        }

        // Exploration reach checks
        checkExplorePoints(profile)

        // Pet smooth follow & Auto-Loot (GDD 9.1)
        val petTargetX = playerX - facingX * 1.8f - facingY * 1.1f
        val petTargetY = playerY - facingY * 1.8f + facingX * 1.1f
        petX += (petTargetX - petX) * (5.5f * dt).coerceAtMost(1f)
        petY += (petTargetY - petY) * (5.5f * dt).coerceAtMost(1f)

        val lootRadius = PetMountSystem.activeLootRadius(profile.ownedPets, catalog)
        val collectedLoot = mutableListOf<LootDropEntity>()
        lootDrops.forEach { drop ->
            drop.lifetimeSec -= dt
            if (!isDead && dist(playerX, playerY, drop.x, drop.y) <= lootRadius) {
                collectedLoot.add(drop)
            }
        }
        lootDrops.removeAll { it.lifetimeSec <= 0f || it in collectedLoot }
        if (collectedLoot.isNotEmpty()) {
            onSound(SoundEffect.LOOT)
            onProfileMutated { p ->
                var g = p.gold
                var inv = p.inventory
                var qMap = p.quests
                collectedLoot.forEach { drop ->
                    if (drop.gold > 0) {
                        val bonusG = (drop.gold * (1f + stats.goldBonus)).roundToInt()
                        g += bonusG
                        spawnText(playerX, playerY - 1.3f, "+${bonusG}G", 0xFFFFD882L, 0.95f)
                    }
                    drop.item?.let { item ->
                        val def = catalog.items[item.defId]
                        if (def != null) {
                            inv = ItemSystem.addItemToInventory(inv, def, item.quantity)
                            spawnText(playerX, playerY - 1.9f, "+${def.nameTr}", def.rarity.color.value.toLong(), 0.95f)
                            val (nq, ready) = QuestEngine.advanceQuests(qMap, "COLLECT", def.id, item.quantity, catalog)
                            qMap = nq
                            ready.forEach { onToast("Görev Hazır: ${it.titleTr}", "Quest Ready: ${it.titleEn}") }
                        }
                    }
                }
                p.copy(gold = g, inventory = inv, quests = qMap)
            }
        }

        // Update Resource Node respawn timers
        resourceNodes.forEach { nd ->
            if (nd.depletedTimer > 0f) nd.depletedTimer = (nd.depletedTimer - dt).coerceAtLeast(0f)
        }

        // Update Projectiles
        updateProjectiles(dt, profile, stats)

        // Update Enemy AI & Telegraphs
        updateMobsAi(dt, profile, stats)
        updateTelegraphs(dt, stats)

        // Update VFX, Particles & Floating Texts
        vfx.forEach { it.elapsed += dt }
        vfx.removeAll { it.elapsed >= it.duration }

        val pIter = activeParticles.iterator()
        while (pIter.hasNext()) {
            val pt = pIter.next()
            pt.elapsed += dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.z = (pt.z + pt.vz * dt).coerceAtLeast(0f)
            pt.vz -= 12f * dt
            if (pt.elapsed >= pt.duration) {
                pIter.remove()
                particlePool.recycle(pt)
            }
        }

        val textIter = activeTexts.iterator()
        while (textIter.hasNext()) {
            val t = textIter.next()
            t.elapsed += dt
            t.y -= 1.8f * dt
            if (t.elapsed >= t.duration) {
                textIter.remove()
                textPool.recycle(t)
            }
        }

        // Chunk Streaming (5x5 active chunks around player)
        chunkManager.updateActiveChunks(zone, playerX, playerY)
        val visibleProps = chunkManager.visibleProps(playerX, playerY, 34f, 24f, highLod)
        val normAttackProgress = if (attackAnimTimer > 0f && attackDuration > 0f) {
            (1f - (attackAnimTimer / attackDuration)).coerceIn(0f, 1f)
        } else 0f

        return WorldRenderSnapshot(
            frameTick = frameTick,
            fps = fps,
            zone = zone,
            playerX = playerX,
            playerY = playerY,
            facingX = facingX,
            facingY = facingY,
            isMoving = isMoving,
            walkPhase = walkPhase,
            attackAnimTimer = attackAnimTimer,
            attackProgress = normAttackProgress,
            attackDuration = attackDuration,
            lastSkillColorHex = lastSkillColorHex,
            lungeX = lungeX,
            lungeY = lungeY,
            screenShake = screenShake,
            dayTimeSec = dayTimeSec,
            comboStep = comboStep,
            hp = hp,
            maxHp = maxHp,
            resource = resource,
            maxResource = maxResource,
            isDead = isDead,
            inCombatTimer = inCombatTimer,
            dodgeCooldown = dodgeCooldown,
            dodgeTimer = dodgeTimer,
            gcdTimer = gcdTimer,
            skillCooldowns = skillCooldowns.toMap(),
            playerEffects = playerEffects.map { it.copy() },
            targetMobUid = targetMobUid,
            mobs = mobs.map { it.copy() },
            lootDrops = lootDrops.toList(),
            resourceNodes = resourceNodes.map { it.copy() },
            telegraphs = telegraphs.map { it.copy() },
            projectiles = projectiles.map { it.copy() },
            vfx = vfx.map { it.copy() },
            particles = activeParticles.map { it.copy() },
            floatingTexts = activeTexts.map { it.copy() },
            sceneryProps = visibleProps,
            petX = petX,
            petY = petY,
            mountFlight = mountFlight,
            autoWalk = autoWalkTarget,
            nearbyInteraction = findNearbyInteraction(),
            fishingState = fishingState,
            dungeonDifficulty = dungeonDifficulty,
            dungeonCleared = dungeonCleared,
            activeEmote = activeEmote?.copy(),
            isPvpArena = zone.id == "colosseum_arena",
            arenaResultTr = arenaResultTr,
            arenaResultEn = arenaResultEn,
            worldBossAlive = worldBossAlive,
            worldBossCooldownSec = worldBossCooldownSec
        )
    }

    private fun executeDodge() {
        if (dodgeCooldown > 0f) return
        if (mountFlight.isMounted) mountFlight = mountFlight.copy(isMounted = false, isFlying = false, altitudeMeters = 0f)
        dodgeCooldown = 3.2f
        dodgeTimer = 0.24f
        val jMag = hypot(inputState.joyX, inputState.joyY)
        if (jMag > 0.1f) {
            dodgeDirX = inputState.joyX / jMag
            dodgeDirY = inputState.joyY / jMag
        } else {
            dodgeDirX = facingX
            dodgeDirY = facingY
        }
        vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "DODGE_TRAIL", playerX, playerY, 1.5f, atan2(dodgeDirY, dodgeDirX), 0xFF3CE5E0L, 0f, 0.35f))
        spawnParticles(playerX, playerY, 0xFF3CE5E0L, count = 8, speed = 3.2f, size = 4.5f, duration = 0.32f)
        onSound(SoundEffect.SLASH)
    }

    private fun executeBasicAttack(profile: CharacterProfile, stats: DerivedStats) {
        if (mountFlight.isMounted) mountFlight = mountFlight.copy(isMounted = false, isFlying = false, altitudeMeters = 0f)
        val target = resolveCombatTarget(profile.heroClass.baseAttackRange + 2.5f)
        comboStep = (comboStep % 3) + 1
        comboResetTimer = 1.6f
        attackDuration = if (comboStep == 3) 0.34f else 0.28f
        attackAnimTimer = attackDuration
        lastSkillColorHex = when {
            comboStep == 3 -> 0xFFFFD882L
            profile.heroClass.isMagic -> 0xFF3CE5E0L
            profile.heroClass == HeroClass.SHADE -> 0xFFCE93D8L
            else -> 0xFFFFFFFFL
        }
        gcdTimer = 0.42f
        inCombatTimer = 5.0f

        if (target != null) {
            val dx = target.x - playerX
            val dy = target.y - playerY
            val d = hypot(dx, dy).coerceAtLeast(0.01f)
            facingX = dx / d
            facingY = dy / d
        }
        // Forward combat lunge feel
        val lungeForce = if (profile.heroClass.isRanged) -0.18f else if (comboStep == 3) 0.65f else 0.38f
        lungeX = facingX * lungeForce
        lungeY = facingY * lungeForce

        // Generate class resource on hit
        if (profile.heroClass.resourceType == ResourceType.FURY ||
            profile.heroClass.resourceType == ResourceType.BASTION ||
            profile.heroClass.resourceType == ResourceType.COMBO
        ) {
            resource = (resource + 10f).coerceAtMost(100f)
        }

        val comboMult = when (comboStep) {
            1 -> 0.95f
            2 -> 1.08f
            else -> 1.32f
        }
        val atkPower = if (profile.heroClass.isMagic) stats.magAtk else stats.physAtk
        val angle = atan2(facingY, facingX)
        vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "SLASH", playerX + facingX * 1.4f, playerY + facingY * 1.4f, if (comboStep == 3) 2.75f else 2.25f, angle, lastSkillColorHex, 0f, if (comboStep == 3) 0.30f else 0.24f))
        if (comboStep == 3) {
            spawnParticles(playerX + facingX * 1.2f, playerY + facingY * 1.2f, lastSkillColorHex, count = 7, speed = 3.6f, size = 4.5f, duration = 0.34f)
        }
        onSound(SoundEffect.SLASH)

        if (target == null || dist(playerX, playerY, target.x, target.y) > profile.heroClass.baseAttackRange + 1.2f) {
            return
        }

        val dmg = CombatFormulas.calculateDamage(
            attackPower = atkPower,
            skillMultiplier = comboMult,
            attackerLevel = profile.level,
            targetDefense = target.defense,
            critChance = stats.critChance,
            critDamageBonus = stats.critDamage,
            targetBlockChance = 0.05f,
            targetDodgeChance = 0.03f
        )

        if (profile.heroClass.isRanged) {
            projectiles.add(
                ProjectileEntity(
                    uid = UUID.randomUUID().toString(),
                    x = playerX,
                    y = playerY,
                    targetMobUid = target.uid,
                    speed = 24f,
                    colorHex = if (profile.heroClass.isMagic) 0xFF3CE5E0L else 0xFFAED581L,
                    damage = dmg.finalDamage,
                    isCrit = dmg.isCritical,
                    isBlock = dmg.isBlocked,
                    isDodge = dmg.isDodged
                )
            )
        } else {
            applyPlayerDamageToMob(target, dmg.finalDamage, dmg.isCritical, dmg.isBlocked, dmg.isDodged, StatusEffectType.NONE, 0f, profile, stats)
        }
    }

    private fun executeSkill(slotIndex: Int, profile: CharacterProfile, stats: DerivedStats) {
        val skills = catalog.skillsByClass[profile.heroClass].orEmpty()
        val skill = skills.find { it.slotIndex == slotIndex } ?: return
        if (profile.level < skill.unlockLevel) {
            onToast("Seviye ${skill.unlockLevel} gerekli!", "Requires Level ${skill.unlockLevel}!")
            return
        }
        if ((skillCooldowns[skill.id] ?: 0f) > 0f) return
        if (resource < skill.cost) {
            onToast("Yetersiz ${profile.heroClass.resourceType.nameTr}!", "Not enough ${profile.heroClass.resourceType.nameEn}!")
            return
        }
        if (mountFlight.isMounted) mountFlight = mountFlight.copy(isMounted = false, isFlying = false, altitudeMeters = 0f)

        val skillLv = profile.skillLevels[skill.id] ?: 1
        val lvScaleBonus = 1f + (skillLv - 1) * 0.08f
        val effectiveCd = skill.cooldown * (1f - stats.cooldownReduction)

        resource = (resource - skill.cost + skill.gain).coerceIn(0f, maxResource)
        skillCooldowns[skill.id] = effectiveCd
        gcdTimer = 0.5f // GDD 6.3: 0.5s GCD
        attackDuration = 0.38f
        attackAnimTimer = attackDuration
        lastSkillColorHex = skill.colorHex
        comboStep = 3
        lungeX = facingX * (if (profile.heroClass.isRanged) -0.15f else 0.55f)
        lungeY = facingY * (if (profile.heroClass.isRanged) -0.15f else 0.55f)
        if (skill.slotIndex == 6) screenShake = max(screenShake, 0.65f) // Ultimate impact shake
        inCombatTimer = 5.5f
        onSound(SoundEffect.SPELL)
        spawnParticles(playerX, playerY, skill.colorHex, count = if (skill.slotIndex == 6) 16 else 9, speed = 4.2f, size = 5.5f, duration = 0.45f)

        // Pure Buff / Self-Heal skills
        val pvpHealMult = if (zone.id == "colosseum_arena") PvPBalanceRules.HEAL_MULTIPLIER else 1.0f
        if (skill.statKind == "BUFF" || skill.statKind == "HEAL") {
            if (skill.statKind == "HEAL") {
                val heal = (stats.maxHp * skill.scale * lvScaleBonus * pvpHealMult).roundToInt().coerceAtLeast(25)
                hp = (hp + heal).coerceAtMost(maxHp)
                spawnText(playerX, playerY - 1.6f, "+$heal", 0xFF69F0AEL, 1.25f)
            }
            if (skill.effect != StatusEffectType.NONE) {
                applyStatus(playerEffects, skill.effect, skill.effectDuration)
                spawnText(playerX, playerY - 2.2f, skill.effect.nameTr, skill.colorHex, 1.05f)
            }
            vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "HEAL", playerX, playerY, 3.2f, 0f, skill.colorHex, 0f, 0.55f))
            return
        }

        val target = resolveCombatTarget(skill.range + 2f)
        if (target != null) {
            val dx = target.x - playerX
            val dy = target.y - playerY
            val d = hypot(dx, dy).coerceAtLeast(0.01f)
            facingX = dx / d
            facingY = dy / d
            // Dash/Blink skills (Charge / Shadow Step)
            if (skill.id == "van_charge" || skill.id == "shd_shadow_step") {
                playerX = (target.x - facingX * 1.6f).coerceIn(4f, zone.width - 4f)
                playerY = (target.y - facingY * 1.6f).coerceIn(4f, zone.height - 4f)
            }
        }

        val atkPower = if (skill.statKind == "MAG") stats.magAtk else stats.physAtk
        val cx = if (skill.aoeRadius > 0f && target != null && profile.heroClass.isRanged) target.x else playerX
        val cy = if (skill.aoeRadius > 0f && target != null && profile.heroClass.isRanged) target.y else playerY

        if (skill.aoeRadius > 0f) {
            vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "AOE_RING", cx, cy, skill.aoeRadius, 0f, skill.colorHex, 0f, 0.52f))
            val hits = mobs.filter { it.state != MobAiState.DEAD && dist(cx, cy, it.x, it.y) <= skill.aoeRadius + 0.8f }
            hits.forEach { m ->
                val dmg = CombatFormulas.calculateDamage(
                    atkPower, skill.scale * lvScaleBonus, profile.level, m.defense,
                    stats.critChance, stats.critDamage, 0.05f, 0.02f
                )
                applyPlayerDamageToMob(m, dmg.finalDamage, dmg.isCritical, dmg.isBlocked, dmg.isDodged, skill.effect, skill.effectDuration, profile, stats)
            }
            if (skill.id == "clr_divine_nova") {
                val heal = (maxHp * 0.50f).roundToInt()
                hp = (hp + heal).coerceAtMost(maxHp)
                spawnText(playerX, playerY - 1.8f, "+$heal", 0xFF69F0AEL, 1.3f)
            }
            if (skill.id == "war_bastion_dome") {
                applyStatus(playerEffects, StatusEffectType.SHIELD, skill.effectDuration)
            }
        } else if (target != null && dist(playerX, playerY, target.x, target.y) <= skill.range + 1.5f) {
            val dmg = CombatFormulas.calculateDamage(
                atkPower, skill.scale * lvScaleBonus, profile.level, target.defense,
                stats.critChance, stats.critDamage, 0.05f, 0.02f
            )
            if (profile.heroClass.isRanged) {
                projectiles.add(
                    ProjectileEntity(
                        UUID.randomUUID().toString(), playerX, playerY, target.uid, 26f, skill.colorHex,
                        dmg.finalDamage, dmg.isCritical, dmg.isBlocked, dmg.isDodged, skill.effect, skill.effectDuration
                    )
                )
            } else {
                vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "SLASH", target.x, target.y, 2.8f, atan2(facingY, facingX), skill.colorHex, 0f, 0.35f))
                applyPlayerDamageToMob(target, dmg.finalDamage, dmg.isCritical, dmg.isBlocked, dmg.isDodged, skill.effect, skill.effectDuration, profile, stats)
            }
        } else {
            vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "SLASH", playerX + facingX * 2f, playerY + facingY * 2f, 2.6f, atan2(facingY, facingX), skill.colorHex, 0f, 0.35f))
        }
    }

    private fun resolveCombatTarget(maxDist: Float): MobEntity? {
        val current = mobs.find { it.uid == targetMobUid && it.state != MobAiState.DEAD }
        if (current != null && dist(playerX, playerY, current.x, current.y) <= maxDist + 4f) return current
        val nearest = mobs.filter { it.state != MobAiState.DEAD }
            .minByOrNull { dist(playerX, playerY, it.x, it.y) }
        if (nearest != null && dist(playerX, playerY, nearest.x, nearest.y) <= maxDist) {
            targetMobUid = nearest.uid
            return nearest
        }
        return null
    }

    private fun applyPlayerDamageToMob(
        mob: MobEntity,
        rawDmg: Int,
        isCrit: Boolean,
        isBlock: Boolean,
        isDodge: Boolean,
        effect: StatusEffectType,
        effectDur: Float,
        profile: CharacterProfile,
        stats: DerivedStats
    ) {
        if (mob.state == MobAiState.DEAD) return
        if (isDodge) {
            spawnText(mob.x, mob.y - 1.6f, "DODGE", 0xFFB0BEC5L, 0.95f)
            return
        }

        // Apply GDD 13.1 PvP Arena Damage Multiplier (x0.60)
        val isPvp = zone.id == "colosseum_arena"
        val adjustedDmg = if (isPvp) (rawDmg * PvPBalanceRules.DAMAGE_MULTIPLIER).roundToInt().coerceAtLeast(1) else rawDmg

        // Boss Phase 2 crystal shield absorbs damage first
        var remainingDmg = adjustedDmg
        if (mob.bossShieldHp > 0) {
            val absorbed = min(mob.bossShieldHp, remainingDmg)
            mob.bossShieldHp -= absorbed
            remainingDmg -= absorbed
            spawnText(mob.x, mob.y - 2.1f, "KALKAN -$absorbed", 0xFF80DEEA, 1.0f)
        }

        mob.hp = (mob.hp - remainingDmg).coerceAtLeast(0)
        mob.hitFlashTimer = 0.16f
        if (mob.state == MobAiState.IDLE) mob.state = MobAiState.CHASE

        // Impact sparks & screen shake on Crit!
        spawnParticles(
            x = mob.x,
            y = mob.y,
            colorHex = if (isCrit) 0xFFFFD84AL else lastSkillColorHex,
            count = if (isCrit) 12 else 5,
            speed = if (isCrit) 4.8f else 3.0f,
            size = if (isCrit) 6f else 4f,
            duration = if (isCrit) 0.45f else 0.30f
        )
        if (isCrit) screenShake = max(screenShake, 0.48f)

        val label = when {
            isCrit && isBlock -> "CRIT! $adjustedDmg (BLK)"
            isCrit -> "CRIT! $adjustedDmg"
            isBlock -> "BLOCK $adjustedDmg"
            else -> "$adjustedDmg"
        }
        val color = when {
            isCrit -> 0xFFFFD84AL
            isBlock -> 0xFF64B5F6L
            else -> 0xFFFFFFFFL
        }
        spawnText(mob.x + (Random.nextFloat() - 0.5f), mob.y - 1.5f, label, color, if (isCrit) 1.38f else 1.05f)
        if (isCrit) onSound(SoundEffect.CRIT) else if (isBlock) onSound(SoundEffect.BLOCK)

        // Apply CC with GDD 6.4 Diminishing Returns + GDD 13.1 PvP 50% CC reduction
        if (effect != StatusEffectType.NONE && effectDur > 0f) {
            val pvpCcMult = if (isPvp && effect.isCc) PvPBalanceRules.CC_DURATION_MULTIPLIER else 1.0f
            if (effect.isCc) {
                if (mob.ccImmuneTimer <= 0f) {
                    val durMult = when (mob.ccDimCount) {
                        0 -> 1.0f
                        1 -> 0.5f
                        else -> 0f
                    }
                    if (durMult > 0f) {
                        applyStatus(mob.statusEffects, effect, effectDur * durMult * pvpCcMult)
                        mob.ccDimCount++
                    } else {
                        mob.ccImmuneTimer = 5.0f
                        mob.ccDimCount = 0
                        spawnText(mob.x, mob.y - 2.3f, "BAĞIŞIK", 0xFFB0BEC5L, 0.9f)
                    }
                }
            } else {
                val dotTick = (stats.physAtk.coerceAtLeast(stats.magAtk) * 0.22f)
                applyStatus(mob.statusEffects, effect, effectDur, dotTick)
            }
        }

        if (mob.hp <= 0) {
            handleMobKilled(mob, profile, stats)
        }
    }

    private fun handleMobKilled(mob: MobEntity, profile: CharacterProfile, stats: DerivedStats) {
        mob.state = MobAiState.DEAD
        mob.respawnTimer = mob.respawnSec
        mob.statusEffects.clear()
        if (targetMobUid == mob.uid) targetMobUid = null

        val def = catalog.mobs[mob.defId]
        val goldDrop = Random.nextInt(mob.goldMin, (mob.goldMax + 1).coerceAtLeast(mob.goldMin + 1))
        lootDrops.add(
            LootDropEntity(
                uid = UUID.randomUUID().toString(),
                x = mob.x + (Random.nextFloat() - 0.5f) * 1.4f,
                y = mob.y + (Random.nextFloat() - 0.5f) * 1.4f,
                gold = goldDrop,
                labelTr = "${goldDrop} Altın",
                labelEn = "$goldDrop Gold",
                colorHex = 0xFFFFD882L
            )
        )
        def?.drops?.forEach { entry ->
            val boostedChance = entry.chance * (if (mob.isElite) 1.6f else 1f) * (if (zone.isDungeon) dungeonDifficulty.lootMult else 1f)
            if (Random.nextFloat() < boostedChance.coerceAtMost(1f)) {
                val itemDef = catalog.items[entry.itemId]
                if (itemDef != null) {
                    val inst = if (itemDef.slot != ItemSlot.NONE) ItemSystem.rollEquipmentInstance(itemDef) else ItemInstance(UUID.randomUUID().toString(), itemDef.id, 1, durability = 0)
                    lootDrops.add(
                        LootDropEntity(
                            uid = UUID.randomUUID().toString(),
                            x = mob.x + (Random.nextFloat() - 0.5f) * 2.2f,
                            y = mob.y + (Random.nextFloat() - 0.5f) * 2.2f,
                            item = inst,
                            labelTr = itemDef.nameTr,
                            labelEn = itemDef.nameEn,
                            colorHex = itemDef.rarity.color.value.toLong()
                        )
                    )
                }
            }
        }

        if (mob.defId == "boss_vaelor") {
            dungeonCleared = true
            screenShake = 0.8f
            spawnParticles(mob.x, mob.y, 0xFF00E5FFL, count = 24, speed = 5.5f, size = 7f, duration = 0.7f)
            onSound(SoundEffect.LEVEL_UP)
            onToast("Zindan Temizlendi! Vaelor yenildi!", "Dungeon Cleared! Vaelor defeated!")
            onSystemChat("Vaelor Zindanı başarıyla temizlendi!", "Crystal Cave cleared — Vaelor defeated!")
        }

        if (mob.defId == "wb_ignisrex") {
            worldBossAlive = false
            worldBossCooldownSec = mob.respawnSec
            screenShake = 0.9f
            spawnParticles(mob.x, mob.y, 0xFFFF7043L, count = 28, speed = 6.0f, size = 7.5f, duration = 0.8f)
            onSound(SoundEffect.LEVEL_UP)
            onToast("DÜNYA BOSSU IGNISREX YENİLDİ! Ödüller Posta kutuna gönderildi!", "WORLD BOSS IGNISREX DEFEATED! Rewards sent to Mailbox!")
            onSystemChat(
                "${profile.name} Dünya Bossu Alev Ejderi Ignisrex'i devirdi! Ödül Postaya gönderildi.",
                "${profile.name} defeated World Boss Ignisrex! Reward delivered via Mail."
            )
            val wbMail = MailMessage(
                id = "wb_${UUID.randomUUID().toString().take(8)}",
                fromName = "Aethermoor Avcı Loncası",
                subjectTr = "Dünya Bossu Ödülü: Ignisrex",
                subjectEn = "World Boss Reward: Ignisrex",
                bodyTr = "Kızıl Kanyon'da Alev Ejderi Ignisrex'i devirdiğin için ganimet payın ektedir!",
                bodyEn = "Your spoils for defeating World Boss Ignisrex in Crimson Canyon!",
                attachedGold = 600L,
                attachedDiamonds = 20,
                attachedItemId = "mat_enhance_stone",
                claimed = false
            )
            onProfileMutated { p ->
                p.copy(social = p.social.copy(mail = listOf(wbMail) + p.social.mail))
            }
        }

        if (mob.defId == "arena_rival_champion") {
            val eloGain = PvPBalanceRules.calculateEloDelta(won = true, currentElo = profile.social.arena.elo)
            val apGain = 80
            arenaResultTr = "ZAFER! +$eloGain ELO • +$apGain Arena Puanı"
            arenaResultEn = "VICTORY! +$eloGain ELO • +$apGain Arena Points"
            screenShake = 0.7f
            spawnParticles(mob.x, mob.y, 0xFFFFD882L, count = 22, speed = 5.2f, size = 6.5f, duration = 0.7f)
            onSound(SoundEffect.LEVEL_UP)
            onToast(arenaResultTr!!, arenaResultEn!!)
            onSystemChat(
                "${profile.name} 1v1 Kolezyum Arenası'nda Zafer kazandı! (+$eloGain ELO)",
                "${profile.name} won a 1v1 Colosseum Arena match! (+$eloGain ELO)"
            )
            onProfileMutated { p ->
                val ar = p.social.arena
                p.copy(
                    social = p.social.copy(
                        arena = ar.copy(
                            elo = (ar.elo + eloGain).coerceAtLeast(600),
                            wins = ar.wins + 1,
                            arenaPoints = ar.arenaPoints + apGain
                        )
                    )
                )
            }
        }

        // XP with GDD 7.3 Level Diff & Rest XP Pool (+50%)
        val diffMult = CombatFormulas.xpLevelDiffMultiplier(profile.level, mob.level)
        val rawXp = (mob.xp * diffMult * (1f + stats.xpBonus)).roundToLong().coerceAtLeast(5L)

        onProfileMutated { p ->
            val restBonus = if (p.restXpPool > 0L) (rawXp / 2L).coerceAtMost(p.restXpPool) else 0L
            val totalXpGain = rawXp + restBonus
            var curLv = p.level
            var curXp = p.xp + totalXpGain
            var sp = p.skillPoints
            var leveled = false
            while (curLv < 60) {
                val need = CombatFormulas.xpForNextLevel(curLv)
                if (curXp >= need) {
                    curXp -= need
                    curLv++
                    sp++
                    leveled = true
                } else break
            }
            if (leveled) {
                onSound(SoundEffect.LEVEL_UP)
                spawnText(playerX, playerY - 2.4f, "LEVEL $curLv!", 0xFFFFD84AL, 1.55f)
                spawnParticles(playerX, playerY, 0xFFFFD882L, count = 20, speed = 4.6f, size = 6f, duration = 0.7f)
                vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "LEVEL_UP", playerX, playerY, 4.5f, 0f, 0xFFFFD882L, 0f, 0.9f))
                onToast("Seviye Atladın: Seviye $curLv (+1 Beceri Puanı)", "Level Up: Level $curLv (+1 Skill Point)")
            } else {
                spawnText(mob.x, mob.y - 2.1f, "+$totalXpGain XP", 0xFF9E8CFFL, 0.95f)
            }

            val (nq, ready) = QuestEngine.advanceQuests(p.quests, "KILL", mob.defId, 1, catalog)
            ready.forEach { onToast("Görev Hazır: ${it.titleTr}", "Quest Ready: ${it.titleEn}") }

            var ach = p.unlockedAchievements + "ach_first_blood"
            if (curLv >= 5) ach = ach + "ach_level_5"
            if (mob.defId == "boss_vaelor") ach = ach + "ach_vaelor_slayer"

            p.copy(
                level = curLv,
                xp = curXp,
                restXpPool = (p.restXpPool - restBonus).coerceAtLeast(0L),
                skillPoints = sp,
                factionPoints = p.factionPoints + (if (zone.faction == "NEUTRAL") 10 else 2),
                dailyDungeonRuns = if (mob.defId == "boss_vaelor") p.dailyDungeonRuns + 1 else p.dailyDungeonRuns,
                quests = nq,
                unlockedAchievements = ach
            )
        }
    }

    private fun updateProjectiles(dt: Float, profile: CharacterProfile, stats: DerivedStats) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val pr = iter.next()
            val target = mobs.find { it.uid == pr.targetMobUid && it.state != MobAiState.DEAD }
            if (target == null) {
                iter.remove()
                continue
            }
            val dx = target.x - pr.x
            val dy = target.y - pr.y
            val d = hypot(dx, dy)
            if (d <= pr.speed * dt + 0.6f) {
                applyPlayerDamageToMob(target, pr.damage, pr.isCrit, pr.isBlock, pr.isDodge, pr.statusEffect, pr.statusDur, profile, stats)
                iter.remove()
            } else {
                pr.x += (dx / d) * pr.speed * dt
                pr.y += (dy / d) * pr.speed * dt
            }
        }
    }

    private fun updateMobsAi(dt: Float, profile: CharacterProfile, stats: DerivedStats) {
        val playerFlyingSafe = mountFlight.isFlying && mountFlight.altitudeMeters > 10f
        for (mob in mobs) {
            if (mob.hitFlashTimer > 0f) mob.hitFlashTimer = (mob.hitFlashTimer - dt).coerceAtLeast(0f)
            if (mob.ccImmuneTimer > 0f) mob.ccImmuneTimer = (mob.ccImmuneTimer - dt).coerceAtLeast(0f)

            if (mob.state == MobAiState.DEAD) {
                if (!zone.isDungeon) {
                    mob.respawnTimer -= dt
                    if (mob.respawnTimer <= 0f) {
                        mob.hp = mob.maxHp
                        mob.x = mob.spawnX
                        mob.y = mob.spawnY
                        mob.state = MobAiState.IDLE
                        mob.bossPhase = 1
                        mob.bossShieldHp = 0
                    }
                }
                continue
            }

            // Status effects & DoTs on mob
            updateStatusEffects(mob.statusEffects, dt) { dotDmg ->
                mob.hp = (mob.hp - dotDmg).coerceAtLeast(0)
                spawnText(mob.x, mob.y - 1.4f, "$dotDmg", 0xFFCE93D8L, 0.85f)
                if (mob.hp <= 0) handleMobKilled(mob, profile, stats)
            }
            if (mob.state == MobAiState.DEAD) continue

            val stunned = mob.statusEffects.any { it.type == StatusEffectType.STUN }
            if (stunned) continue
            val slowMult = if (mob.statusEffects.any { it.type == StatusEffectType.SLOW }) 0.55f else 1.0f

            // Boss 3-Phase mechanics (GDD 12.2: 100-70 / 70-40 / 40-0)
            if (mob.defId == "boss_vaelor" && mob.state != MobAiState.IDLE) {
                val hpRatio = mob.hp.toFloat() / mob.maxHp.coerceAtLeast(1)
                if (hpRatio <= 0.70f && mob.bossPhase == 1) {
                    mob.bossPhase = 2
                    mob.bossShieldHp = (mob.maxHp * 0.14f).roundToInt()
                    onToast("Vaelor Faz 2: Kristal Kalkanı açıldı!", "Vaelor Phase 2: Crystal Shield activated!")
                    spawnText(mob.x, mob.y - 2.6f, "FAZ 2: KALKAN!", 0xFF00E5FFL, 1.4f)
                } else if (hpRatio <= 0.40f && mob.bossPhase == 2) {
                    mob.bossPhase = 3
                    onToast("Vaelor Faz 3: Kristal Fırtınası! Kırmızı alanlardan kaç!", "Vaelor Phase 3: Crystal Tempest! Dodge red zones!")
                    spawnText(mob.x, mob.y - 2.6f, "FAZ 3: FIRTINA!", 0xFFFF5252L, 1.45f)
                }
            }

            val distToPlayer = dist(mob.x, mob.y, playerX, playerY)
            val distToSpawn = dist(mob.x, mob.y, mob.spawnX, mob.spawnY)

            if (mob.attackCooldown > 0f) mob.attackCooldown -= dt
            if (mob.specialCooldown > 0f) mob.specialCooldown -= dt

            when (mob.state) {
                MobAiState.IDLE -> {
                    if (!isDead && !playerFlyingSafe && mob.aggressive && distToPlayer <= mob.aggroRange) {
                        mob.state = MobAiState.CHASE
                    } else {
                        mob.wanderTimer -= dt
                        if (mob.wanderTimer <= 0f) {
                            mob.wanderTimer = 3f + Random.nextFloat() * 3f
                            val ang = Random.nextFloat() * 2f * PI.toFloat()
                            mob.wanderTargetX = mob.spawnX + cos(ang) * 4.5f
                            mob.wanderTargetY = mob.spawnY + sin(ang) * 4.5f
                        }
                        val dx = mob.wanderTargetX - mob.x
                        val dy = mob.wanderTargetY - mob.y
                        val d = hypot(dx, dy)
                        if (d > 0.4f) {
                            mob.x += (dx / d) * (mob.moveSpeed * 0.35f) * dt
                            mob.y += (dy / d) * (mob.moveSpeed * 0.35f) * dt
                        }
                    }
                }
                MobAiState.CHASE -> {
                    if (isDead || playerFlyingSafe || distToSpawn > mob.leashRange) {
                        mob.state = MobAiState.LEASH
                    } else if (distToPlayer <= mob.attackRange) {
                        mob.state = MobAiState.ATTACK
                    } else {
                        val dx = playerX - mob.x
                        val dy = playerY - mob.y
                        val d = hypot(dx, dy).coerceAtLeast(0.01f)
                        mob.facingX = dx / d
                        mob.facingY = dy / d
                        mob.x += mob.facingX * mob.moveSpeed * slowMult * dt
                        mob.y += mob.facingY * mob.moveSpeed * slowMult * dt
                    }
                }
                MobAiState.ATTACK -> {
                    if (isDead || playerFlyingSafe || distToSpawn > mob.leashRange) {
                        mob.state = MobAiState.LEASH
                    } else if (distToPlayer > mob.attackRange + 0.9f) {
                        mob.state = MobAiState.CHASE
                    } else {
                        // Telegraph AoE attack for bosses/elites/specials (GDD 6.5)
                        if ((mob.isBoss || mob.isElite) && mob.specialCooldown <= 0f) {
                            mob.specialCooldown = if (mob.bossPhase >= 3) 4.2f else 6.8f
                            val rad = if (mob.isBoss) 4.6f else 3.2f
                            telegraphs.add(
                                TelegraphZone(
                                    uid = UUID.randomUUID().toString(),
                                    sourceMobUid = mob.uid,
                                    x = playerX,
                                    y = playerY,
                                    radius = rad,
                                    elapsed = 0f,
                                    duration = 1.45f,
                                    damage = mob.physAtk * (if (mob.bossPhase >= 3) 2.2f else 1.75f),
                                    label = if (mob.isBoss) "KRİSTAL DARBESİ" else "AĞIR VURUŞ"
                                )
                            )
                        } else if (mob.attackCooldown <= 0f) {
                            mob.attackCooldown = 1.65f
                            dealMobDamageToPlayer(mob.physAtk, mob.level, stats, profile)
                        }
                    }
                }
                MobAiState.LEASH -> {
                    val dx = mob.spawnX - mob.x
                    val dy = mob.spawnY - mob.y
                    val d = hypot(dx, dy)
                    mob.hp = (mob.hp + (mob.maxHp * 0.45f * dt).roundToInt()).coerceAtMost(mob.maxHp)
                    if (d <= 1.2f) {
                        mob.hp = mob.maxHp
                        mob.state = MobAiState.IDLE
                    } else {
                        mob.x += (dx / d) * mob.moveSpeed * 1.5f * dt
                        mob.y += (dy / d) * mob.moveSpeed * 1.5f * dt
                    }
                }
                MobAiState.DEAD -> {}
            }
        }
    }

    private fun updateTelegraphs(dt: Float, stats: DerivedStats) {
        val iter = telegraphs.iterator()
        while (iter.hasNext()) {
            val tg = iter.next()
            tg.elapsed += dt
            if (tg.elapsed >= tg.duration) {
                vfx.add(VisualEffectEntity(UUID.randomUUID().toString(), "AOE_RING", tg.x, tg.y, tg.radius, 0f, 0xFFFF3D57L, 0f, 0.42f))
                screenShake = max(screenShake, 0.55f)
                spawnParticles(tg.x, tg.y, 0xFFFF5252L, count = 14, speed = 4.6f, size = 5.5f, duration = 0.42f)
                if (!isDead && dodgeTimer <= 0f && dist(playerX, playerY, tg.x, tg.y) <= tg.radius) {
                    val res = CombatFormulas.calculateDamage(
                        attackPower = tg.damage,
                        skillMultiplier = 1.0f,
                        attackerLevel = 10,
                        targetDefense = stats.defense,
                        critChance = 0.05f,
                        critDamageBonus = 0.3f,
                        targetBlockChance = stats.blockChance,
                        targetDodgeChance = stats.dodgeChance,
                        targetHasShield = playerEffects.any { it.type == StatusEffectType.SHIELD }
                    )
                    applyIncomingDamageToPlayer(res)
                }
                iter.remove()
            }
        }
    }

    private fun dealMobDamageToPlayer(mobAtk: Float, mobLevel: Int, stats: DerivedStats, profile: CharacterProfile) {
        if (isDead || dodgeTimer > 0f) {
            if (dodgeTimer > 0f) spawnText(playerX, playerY - 1.6f, "KAÇINMA!", 0xFF3CE5E0L, 1.05f)
            return
        }
        inCombatTimer = 5.0f
        if (mountFlight.isMounted) {
            mountFlight = mountFlight.copy(isMounted = false, isFlying = false, altitudeMeters = 0f) // GDD 9.2 auto-dismount on damage
        }
        val res = CombatFormulas.calculateDamage(
            attackPower = mobAtk,
            skillMultiplier = 1.0f,
            attackerLevel = mobLevel,
            targetDefense = stats.defense,
            critChance = 0.05f,
            critDamageBonus = 0.35f,
            targetBlockChance = stats.blockChance,
            targetDodgeChance = stats.dodgeChance,
            targetHasShield = playerEffects.any { it.type == StatusEffectType.SHIELD }
        )
        // Warden gains Bastion when blocking (GDD 4.4)
        if (res.isBlocked && profile.heroClass.resourceType == ResourceType.BASTION) {
            resource = (resource + 16f).coerceAtMost(100f)
        }
        applyIncomingDamageToPlayer(res)
    }

    private fun applyIncomingDamageToPlayer(res: com.example.aethermoor.combat.DamageResult) {
        if (res.isDodged) {
            spawnText(playerX, playerY - 1.5f, "DODGE", 0xFF80DEEA, 1.0f)
            return
        }
        val pvpMult = if (zone.id == "colosseum_arena") PvPBalanceRules.DAMAGE_MULTIPLIER else 1.0f
        val finalDmg = (res.finalDamage * pvpMult).roundToInt().coerceAtLeast(1)
        hp = (hp - finalDmg).coerceAtLeast(0)
        val txt = if (res.isBlocked) "BLOCK -$finalDmg" else "-$finalDmg"
        val col = if (res.isBlocked) 0xFF4BA3FFL else 0xFFFF4B5CL
        if (res.isBlocked) onSound(SoundEffect.BLOCK)
        spawnParticles(playerX, playerY, col, count = 6, speed = 3.2f, size = 4f, duration = 0.3f)
        spawnText(playerX, playerY - 1.6f, txt, col, if (res.isBlocked) 1.15f else 1.05f)
        if (hp <= 0) handlePlayerDeath()
    }

    private fun handlePlayerDeath() {
        isDead = true
        autoWalkTarget = null
        mountFlight = mountFlight.copy(isMounted = false, isFlying = false, altitudeMeters = 0f, isSummoning = false)
        onSound(SoundEffect.ENHANCE_FAIL)
        if (zone.id == "colosseum_arena") {
            onProfileMutated { p ->
                val ar = p.social.arena
                val delta = PvPBalanceRules.calculateEloDelta(won = false, currentElo = ar.elo)
                arenaResultTr = "YENİLGİ ($delta ELO) • Dayanıklılık kaybı yok"
                arenaResultEn = "DEFEAT ($delta ELO) • No durability loss"
                p.copy(
                    social = p.social.copy(
                        arena = ar.copy(
                            elo = (ar.elo + delta).coerceAtLeast(600),
                            losses = ar.losses + 1
                        )
                    )
                )
            }
        }
    }

    private fun updateStatusEffects(list: MutableList<ActiveStatusEffect>, dt: Float, onDotDamage: (Int) -> Unit) {
        val iter = list.iterator()
        while (iter.hasNext()) {
            val ef = iter.next()
            ef.remainingSec -= dt
            if (ef.tickDamage > 0f) {
                ef.tickTimer -= dt
                if (ef.tickTimer <= 0f) {
                    ef.tickTimer = 1.0f
                    onDotDamage(ef.tickDamage.roundToInt().coerceAtLeast(1))
                }
            }
            if (ef.remainingSec <= 0f) iter.remove()
        }
    }

    private fun applyStatus(list: MutableList<ActiveStatusEffect>, type: StatusEffectType, duration: Float, tickDmg: Float = 0f) {
        val existing = list.find { it.type == type }
        if (existing != null) {
            existing.remainingSec = max(existing.remainingSec, duration)
        } else if (list.size < 20) {
            list.add(ActiveStatusEffect(type, duration, duration, tickDmg))
        }
    }

    private fun checkExplorePoints(profile: CharacterProfile) {
        val altarPointId = when (zone.id) {
            "solhaven" -> "solhaven_altar"
            "lunareach" -> "lunareach_altar"
            "sky_islands" -> "sky_altar"
            else -> null
        }
        if (altarPointId != null && altarPointId !in reachedPoints && dist(playerX, playerY, zone.altarX, zone.altarY) <= 5f) {
            reachedPoints.add(altarPointId)
            advanceReachQuest(altarPointId)
        }
        if (zone.id == "crystal_lakes" && "crystal_portal" !in reachedPoints) {
            val portal = zone.portals.find { it.targetZone == "crystal_cave" }
            if (portal != null && dist(playerX, playerY, portal.x, portal.y) <= 6f) {
                reachedPoints.add("crystal_portal")
                advanceReachQuest("crystal_portal")
            }
        }
    }

    private fun advanceReachQuest(pointId: String) {
        onProfileMutated { p ->
            val (nq, ready) = QuestEngine.advanceQuests(p.quests, "REACH", pointId, 1, catalog)
            ready.forEach { onToast("Keşif Tamamlandı: ${it.titleTr}", "Discovery Complete: ${it.titleEn}") }
            p.copy(quests = nq)
        }
    }

    private fun findNearbyInteraction(): NearbyInteraction? {
        zone.npcs.firstOrNull { dist(playerX, playerY, it.x, it.y) <= 4.6f }?.let {
            return NearbyInteraction("NPC", it.id, it.nameTr, it.nameEn)
        }
        zone.portals.firstOrNull { dist(playerX, playerY, it.x, it.y) <= 4.5f }?.let {
            return NearbyInteraction("PORTAL", it.id, it.labelTr, it.labelEn)
        }
        resourceNodes.firstOrNull { it.depletedTimer <= 0f && dist(playerX, playerY, it.x, it.y) <= 4.8f }?.let { nd ->
            val (tr, en) = when (nd.kind) {
                "FISH" -> "Balık Tut" to "Fish Here"
                "ORE" -> "Cevher Kaz" to "Mine Ore"
                "HERB" -> "Bitki Topla" to "Gather Herb"
                "SKY_CHEST" -> "Gökyüzü Sandığı" to "Sky Chest"
                else -> "Etkileş" to "Interact"
            }
            return NearbyInteraction(nd.kind, nd.id, tr, en)
        }
        return null
    }

    private fun spawnText(x: Float, y: Float, text: String, colorHex: Long, scale: Float) {
        val ft = textPool.obtain()
        ft.active = true
        ft.x = x
        ft.y = y
        ft.text = text
        ft.colorHex = colorHex
        ft.scale = scale
        ft.elapsed = 0f
        ft.duration = 0.95f
        activeTexts.add(ft)
    }

    private fun spawnParticles(
        x: Float,
        y: Float,
        colorHex: Long,
        count: Int,
        speed: Float = 3.5f,
        size: Float = 4.5f,
        duration: Float = 0.42f
    ) {
        repeat(count) {
            if (activeParticles.size >= 110) return@repeat
            val pt = particlePool.obtain()
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = speed * (0.45f + Random.nextFloat() * 0.75f)
            pt.active = true
            pt.x = x
            pt.y = y
            pt.vx = cos(ang) * spd
            pt.vy = sin(ang) * spd
            pt.z = 0.4f + Random.nextFloat() * 0.6f
            pt.vz = 2.8f + Random.nextFloat() * 3.2f
            pt.size = size * (0.7f + Random.nextFloat() * 0.55f)
            pt.colorHex = colorHex
            pt.elapsed = 0f
            pt.duration = duration * (0.75f + Random.nextFloat() * 0.4f)
            activeParticles.add(pt)
        }
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float = hypot(x2 - x1, y2 - y1)
}
