package com.example.aethermoor.engine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aethermoor.audio.SoundEffect
import com.example.aethermoor.audio.SoundEngine
import com.example.aethermoor.combat.CombatFormulas
import com.example.aethermoor.core.*
import com.example.aethermoor.data.*
import com.example.aethermoor.data.local.AethermoorDatabase
import com.example.aethermoor.items.ItemSystem
import com.example.aethermoor.lifeskills.LifeSkillSystem
import com.example.aethermoor.net.GameServerGateway
import com.example.aethermoor.net.OfflineLocalGateway
import com.example.aethermoor.pets_mounts.PetMountSystem
import com.example.aethermoor.quests.QuestEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class AppScreen { TITLE_SERVER, CHAR_SELECT, CHAR_CREATE, IN_GAME }

enum class HudModal {
    NONE, CHARACTER_BAG, SKILLS, ENHANCE_CRAFT_SHOP, QUESTS, PETS_MOUNTS, DUNGEON_MAP, ACHIEVEMENTS_SETTINGS
}

data class ActiveDialogue(
    val npc: ZoneNpcDef,
    val availableQuests: List<QuestDefinition>,
    val turnInQuests: List<QuestDefinition>
)

data class ToastBanner(
    val textTr: String,
    val textEn: String,
    val id: Long = System.currentTimeMillis()
)

data class GameUiState(
    val screen: AppScreen = AppScreen.TITLE_SERVER,
    val selectedServerId: String = "velmora_1",
    val serverCharacters: List<CharacterProfile> = emptyList(),
    val activeProfile: CharacterProfile? = null,
    val derivedStats: DerivedStats? = null,
    val world: WorldRenderSnapshot = WorldRenderSnapshot(),
    val activeModal: HudModal = HudModal.NONE,
    val activeDialogue: ActiveDialogue? = null,
    val settings: GameSettings = GameSettings(),
    val toast: ToastBanner? = null,
    val questTrackerExpanded: Boolean = true
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    val catalog: GameCatalog = GameDataLoader.loadCatalog(application)
    val serverGateway: GameServerGateway = OfflineLocalGateway()
    private val soundEngine = SoundEngine()
    private val database = AethermoorDatabase.getInstance(application)
    private val repository = CharacterRepository(database.characterDao())

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    val simulation = WorldSimulation(
        catalog = catalog,
        onSound = { soundEngine.play(it) },
        onToast = { tr, en -> showToast(tr, en) },
        onProfileMutated = { mutator -> mutateActiveProfile(mutator) }
    )

    private var serverObserverJob: Job? = null
    private var gameLoopJob: Job? = null
    private var autoSaveCounter = 0f

    init {
        selectServer("velmora_1")
    }

    fun selectServer(serverId: String) {
        _uiState.update { it.copy(selectedServerId = serverId) }
        serverObserverJob?.cancel()
        serverObserverJob = viewModelScope.launch {
            repository.observeServerCharacters(serverId).collect { entities ->
                val profiles = entities.map { repository.fromEntity(it) }
                _uiState.update { it.copy(serverCharacters = profiles) }
            }
        }
    }

    fun goToCharacterSelect() {
        stopGameLoop()
        _uiState.update { it.copy(screen = AppScreen.CHAR_SELECT, activeModal = HudModal.NONE, activeDialogue = null) }
    }

    fun goToTitle() {
        stopGameLoop()
        _uiState.update { it.copy(screen = AppScreen.TITLE_SERVER, activeModal = HudModal.NONE) }
    }

    fun goToCharacterCreate() {
        if (_uiState.value.serverCharacters.size >= 3) {
            showToast("Bu sunucuda en fazla 3 karakter oluşturulabilir!", "Maximum 3 characters per server!")
            return
        }
        _uiState.update { it.copy(screen = AppScreen.CHAR_CREATE) }
    }

    fun createAndEnterCharacter(
        name: String,
        faction: Faction,
        race: Race,
        heroClass: HeroClass,
        hairColorHex: Long,
        skinToneIndex: Int
    ) {
        val trimmed = name.trim()
        if (trimmed.length < 3 || trimmed.length > 12) {
            showToast("İsim 3-12 karakter olmalıdır!", "Name must be 3-12 characters!")
            return
        }
        val profile = repository.createStarterProfile(
            serverId = _uiState.value.selectedServerId,
            name = trimmed,
            faction = faction,
            race = race,
            heroClass = heroClass,
            hairColorHex = hairColorHex,
            skinToneIndex = skinToneIndex,
            catalog = catalog
        )
        viewModelScope.launch {
            repository.saveProfile(profile)
            enterWorldWithProfile(profile)
        }
    }

    fun deleteCharacter(id: String) {
        viewModelScope.launch {
            repository.deleteCharacter(id)
        }
    }

    fun enterWorldWithProfile(profile: CharacterProfile) {
        simulation.loadZone(profile, profile.zoneId, DungeonDifficulty.NORMAL, useSavedPos = true)
        val stats = simulation.computeStats(profile)
        _uiState.update {
            it.copy(
                screen = AppScreen.IN_GAME,
                activeProfile = profile,
                derivedStats = stats,
                activeModal = HudModal.NONE,
                activeDialogue = null
            )
        }
        startGameLoop()
    }

    fun travelToZone(zoneId: String, difficulty: DungeonDifficulty = DungeonDifficulty.NORMAL) {
        val profile = _uiState.value.activeProfile ?: return
        val targetZone = catalog.zones[zoneId] ?: return
        simulation.loadZone(profile, zoneId, difficulty, useSavedPos = false)
        mutateActiveProfile { p ->
            p.copy(zoneId = zoneId, posX = targetZone.spawnX, posY = targetZone.spawnY)
        }
        closeModal()
        showToast("${targetZone.nameTr} bölgesine geçildi", "Entered ${targetZone.nameEn}")
        saveActiveProfileNow()
    }

    fun openModal(modal: HudModal) {
        _uiState.update { it.copy(activeModal = modal, activeDialogue = null) }
    }

    fun closeModal() {
        _uiState.update { it.copy(activeModal = HudModal.NONE, activeDialogue = null) }
    }

    fun toggleQuestTracker() {
        _uiState.update { it.copy(questTrackerExpanded = !it.questTrackerExpanded) }
    }

    // --- Real-time Controls ---
    fun setJoystick(x: Float, y: Float) {
        simulation.inputState.joyX = x
        simulation.inputState.joyY = y
    }

    fun setFlightControls(ascend: Boolean? = null, descend: Boolean? = null, boost: Boolean? = null) {
        ascend?.let { simulation.inputState.ascending = it }
        descend?.let { simulation.inputState.descending = it }
        boost?.let { simulation.inputState.boosting = it }
    }

    fun onBasicAttack() = simulation.requestBasicAttack()
    fun onSkillCast(slotIndex: Int) = simulation.requestSkill(slotIndex)
    fun onDodge() = simulation.requestDodge()
    fun onCycleTarget() = simulation.cycleTarget()
    fun onTapWorld(wx: Float, wy: Float) = simulation.selectTargetAtWorld(wx, wy)
    fun onToggleMount() { _uiState.value.activeProfile?.let { simulation.toggleMount(it) } }
    fun onQuickPotion() { _uiState.value.activeProfile?.let { simulation.useQuickPotion(it) } }
    fun onHookFish() { _uiState.value.activeProfile?.let { simulation.hookFish(it) } }
    fun onCancelFish() = simulation.cancelFishing()
    fun onRespawnAltar() { _uiState.value.activeProfile?.let { simulation.respawnAtAltar(it); saveActiveProfileNow() } }
    fun onRespawnCharm() { _uiState.value.activeProfile?.let { simulation.respawnHereWithCharm(it); saveActiveProfileNow() } }

    fun onInteractNearby() {
        val p = _uiState.value.activeProfile ?: return
        simulation.interactNearby(
            profile = p,
            onOpenNpc = { npc -> openNpcDialogue(npc) },
            onTravelZone = { nextZone -> travelToZone(nextZone) }
        )
    }

    fun startAutoWalkToQuest(questId: String) {
        val p = _uiState.value.activeProfile ?: return
        val zone = _uiState.value.world.zone ?: return
        val qp = p.quests[questId] ?: return
        val qDef = catalog.quests.find { it.id == questId } ?: return
        val target = QuestEngine.findAutoWalkTarget(qDef, qp, zone)
        if (target != null) {
            simulation.startAutoWalk(target)
            closeModal()
            showToast("Oto-Yürü: ${target.labelTr} (Savaş manueldir)", "Auto-Walk: ${target.labelEn} (Combat stays manual)")
        }
    }

    fun stopAutoWalk() = simulation.startAutoWalk(null)

    // --- NPC Dialogue & Quests ---
    private fun openNpcDialogue(npc: ZoneNpcDef) {
        val p = _uiState.value.activeProfile ?: return
        val npcQuests = catalog.quests.filter { it.giverNpcId == npc.id }
        val turnIns = npcQuests.filter { p.quests[it.id]?.state == "READY_TURN_IN" }
        val avail = npcQuests.filter { p.quests[it.id] == null && p.level >= it.levelReq }
        _uiState.update { it.copy(activeDialogue = ActiveDialogue(npc, avail, turnIns)) }
    }

    fun acceptQuest(questId: String) {
        mutateActiveProfile { p ->
            if (p.quests.containsKey(questId)) return@mutateActiveProfile p
            p.copy(quests = p.quests + (questId to QuestProgress(questId, "ACTIVE", 0)))
        }
        _uiState.value.activeDialogue?.npc?.let { openNpcDialogue(it) }
        showToast("Görev kabul edildi!", "Quest accepted!")
    }

    fun turnInQuest(questId: String) {
        val qDef = catalog.quests.find { it.id == questId } ?: return
        mutateActiveProfile { p ->
            val qp = p.quests[questId] ?: return@mutateActiveProfile p
            if (qp.state != "READY_TURN_IN") return@mutateActiveProfile p
            var inv = p.inventory
            qDef.rewardItemId?.let { rid ->
                catalog.items[rid]?.let { def -> inv = ItemSystem.addItemToInventory(inv, def, 1) }
            }
            var curLv = p.level
            var curXp = p.xp + qDef.xp
            var sp = p.skillPoints
            while (curLv < 60 && curXp >= CombatFormulas.xpForNextLevel(curLv)) {
                curXp -= CombatFormulas.xpForNextLevel(curLv)
                curLv++
                sp++
            }
            var nextQuests = p.quests + (questId to qp.copy(state = "COMPLETED"))
            // Chain next main quest automatically if eligible
            val nextMain = catalog.quests.firstOrNull { it.type == "MAIN" && !nextQuests.containsKey(it.id) && curLv >= it.levelReq }
            if (nextMain != null) {
                nextQuests = nextQuests + (nextMain.id to QuestProgress(nextMain.id, "ACTIVE", 0))
            }
            p.copy(
                level = curLv,
                xp = curXp,
                skillPoints = sp,
                gold = p.gold + qDef.gold,
                diamonds = p.diamonds + qDef.diamonds,
                inventory = inv,
                quests = nextQuests
            )
        }
        soundEngine.play(SoundEffect.LEVEL_UP)
        _uiState.value.activeDialogue?.npc?.let { openNpcDialogue(it) }
        showToast("Görev tamamlandı! +${qDef.xp} XP, +${qDef.gold}G", "Quest complete! +${qDef.xp} XP, +${qDef.gold}G")
        saveActiveProfileNow()
    }

    // --- Items, Equipment, Enhancement, Gems, Craft, Shop ---
    fun equipOrUseInventoryItem(itemUid: String) {
        val p = _uiState.value.activeProfile ?: return
        val inst = p.inventory.find { it.uid == itemUid } ?: return
        val def = catalog.items[inst.defId] ?: return

        if (def.type == ItemType.CONSUMABLE) {
            when {
                def.healHp > 0 -> simulation.useQuickPotion(p)
                def.petExp > 0 -> {
                    val activePet = p.ownedPets.firstOrNull { it.active } ?: p.ownedPets.firstOrNull()
                    if (activePet != null) feedPet(activePet.petId)
                }
                else -> showToast("Bu tüketilebilir özel durumlarda kullanılır.", "Used in special encounters.")
            }
            return
        }

        if (def.slot == ItemSlot.NONE) return
        if (p.level < def.levelReq) {
            showToast("Seviye ${def.levelReq} gerekli!", "Requires Level ${def.levelReq}!")
            return
        }
        if ("ALL" !in def.classes && p.heroClass.name !in def.classes) {
            showToast("Bu eşya ${p.heroClass.nameTr} sınıfına uygun değil!", "Not usable by ${p.heroClass.nameEn}!")
            return
        }

        mutateActiveProfile { cur ->
            val oldEquipped = cur.equipment[def.slot]
            val newBag = cur.inventory.filterNot { it.uid == itemUid }.toMutableList()
            if (oldEquipped != null) newBag.add(oldEquipped)
            val boundInst = if (def.bind == BindType.BOE) inst.copy(bound = true) else inst
            cur.copy(inventory = newBag, equipment = cur.equipment + (def.slot to boundInst))
        }
        soundEngine.play(SoundEffect.LOOT)
        saveActiveProfileNow()
    }

    fun unequipSlot(slot: ItemSlot) {
        mutateActiveProfile { p ->
            val item = p.equipment[slot] ?: return@mutateActiveProfile p
            if (p.inventory.size >= 40) return@mutateActiveProfile p
            p.copy(equipment = p.equipment - slot, inventory = p.inventory + item)
        }
    }

    fun sortInventory() {
        mutateActiveProfile { p ->
            val sorted = p.inventory.sortedWith(
                compareByDescending<ItemInstance> { catalog.items[it.defId]?.rarity?.ordinal ?: 0 }
                    .thenBy { catalog.items[it.defId]?.type?.ordinal ?: 9 }
                    .thenBy { it.defId }
            )
            p.copy(inventory = sorted)
        }
    }

    fun sellInventoryItem(itemUid: String) {
        val p = _uiState.value.activeProfile ?: return
        val inst = p.inventory.find { it.uid == itemUid } ?: return
        val def = catalog.items[inst.defId] ?: return
        val price = def.sellPrice * inst.quantity
        mutateActiveProfile { cur ->
            cur.copy(inventory = cur.inventory.filterNot { it.uid == itemUid }, gold = cur.gold + price)
        }
        soundEngine.play(SoundEffect.LOOT)
        showToast("+${price} Altın kazanıldı", "Sold for +${price} Gold")
    }

    fun repairAllEquipment() {
        val p = _uiState.value.activeProfile ?: return
        val cost = ItemSystem.calculateRepairCost(p.equipment, catalog)
        if (cost <= 0) {
            showToast("Tüm ekipmanlar zaten sağlam!", "All equipment is at full durability!")
            return
        }
        if (p.gold < cost) {
            showToast("Yetersiz altın ($cost G gerekli)", "Not enough gold ($cost G required)")
            return
        }
        mutateActiveProfile { cur ->
            val repaired = cur.equipment.mapValues { (_, inst) ->
                val maxDur = catalog.items[inst.defId]?.maxDurability ?: 100
                inst.copy(durability = maxDur)
            }
            cur.copy(equipment = repaired, gold = cur.gold - cost)
        }
        soundEngine.play(SoundEffect.ENHANCE_SUCCESS)
        showToast("Tüm ekipmanlar onarıldı (-$cost G)", "All gear repaired (-$cost G)")
    }

    fun enhanceEquippedSlot(slot: ItemSlot, useProtection: Boolean) {
        val p = _uiState.value.activeProfile ?: return
        val inst = p.equipment[slot] ?: return
        if (inst.enhanceLevel >= 10) {
            showToast("Maksimum +10 seviyesine ulaşıldı!", "Already at max +10!")
            return
        }
        val targetLv = inst.enhanceLevel + 1
        val goldCost = CombatFormulas.enhanceGoldCost(targetLv)
        if (p.gold < goldCost) {
            showToast("Yetersiz altın ($goldCost G)", "Not enough gold ($goldCost G)")
            return
        }
        var nextInv = ItemSystem.consumeItemCount(p.inventory, "mat_enhance_stone", 1)
        if (nextInv == null) {
            showToast("Aether Güçlendirme Taşı eksik!", "Missing Aether Enhancement Stone!")
            return
        }
        val reallyProtect = useProtection && targetLv >= 7
        if (reallyProtect) {
            val afterProt = ItemSystem.consumeItemCount(nextInv, "mat_protect_talisman", 1)
            if (afterProt == null) {
                showToast("Koruma Tılsımı eksik!", "Missing Protection Talisman!")
                return
            }
            nextInv = afterProt
        }

        val outcome = ItemSystem.attemptEnhance(inst.enhanceLevel, p.enhancePity, reallyProtect)
        mutateActiveProfile { cur ->
            val updated = inst.copy(enhanceLevel = outcome.newLevel)
            val ach = if (outcome.newLevel >= 4) cur.unlockedAchievements + "ach_master_smith" else cur.unlockedAchievements
            cur.copy(
                gold = cur.gold - goldCost,
                inventory = nextInv,
                equipment = cur.equipment + (slot to updated),
                enhancePity = outcome.newPity,
                unlockedAchievements = ach
            )
        }
        if (outcome.success) {
            soundEngine.play(SoundEffect.ENHANCE_SUCCESS)
            showToast("Güçlendirme Başarılı! +${outcome.newLevel}", "Enhancement Succeeded! +${outcome.newLevel}")
        } else {
            soundEngine.play(SoundEffect.ENHANCE_FAIL)
            val detailTr = when {
                outcome.protectedByTalisman -> "Koruma Tılsımı seviyeyi korudu! (Pity +%2)"
                outcome.downgraded -> "Başarısız: -1 seviye düştü (+${outcome.newLevel})"
                else -> "Başarısız! Seviye korundu (Pity +%2)"
            }
            val detailEn = when {
                outcome.protectedByTalisman -> "Protection Talisman prevented downgrade! (+2% Pity)"
                outcome.downgraded -> "Failed: Downgraded to +${outcome.newLevel}"
                else -> "Failed! Level kept (+2% Pity)"
            }
            showToast(detailTr, detailEn)
        }
        saveActiveProfileNow()
    }

    fun socketGemIntoSlot(slot: ItemSlot, gemDefId: String) {
        val p = _uiState.value.activeProfile ?: return
        val inst = p.equipment[slot] ?: return
        val def = catalog.items[inst.defId] ?: return
        if (inst.socketedGemIds.size >= def.sockets) {
            showToast("Boş mücevher soketi yok!", "No open gem sockets!")
            return
        }
        val nextInv = ItemSystem.consumeItemCount(p.inventory, gemDefId, 1) ?: return
        mutateActiveProfile { cur ->
            cur.copy(
                inventory = nextInv,
                equipment = cur.equipment + (slot to inst.copy(socketedGemIds = inst.socketedGemIds + gemDefId))
            )
        }
        soundEngine.play(SoundEffect.ENHANCE_SUCCESS)
        showToast("Mücevher takıldı!", "Gem socketed!")
    }

    fun fuseGems(sourceGemId: String, resultGemId: String) {
        val p = _uiState.value.activeProfile ?: return
        val nextInv = ItemSystem.consumeItemCount(p.inventory, sourceGemId, 3)
        if (nextInv == null) {
            showToast("Birleştirme için 3 aynı mücevher gerekir!", "Requires 3 identical gems to fuse!")
            return
        }
        val resDef = catalog.items[resultGemId] ?: return
        mutateActiveProfile { cur ->
            cur.copy(inventory = ItemSystem.addItemToInventory(nextInv, resDef, 1))
        }
        soundEngine.play(SoundEffect.ENHANCE_SUCCESS)
        showToast("Mücevher birleştirildi: ${resDef.nameTr}", "Fused: ${resDef.nameEn}")
    }

    fun craftItem(recipeId: String) {
        val p = _uiState.value.activeProfile ?: return
        val rec = catalog.recipes.find { it.id == recipeId } ?: return
        if (p.gold < rec.goldCost) {
            showToast("Yetersiz altın!", "Not enough gold!")
            return
        }
        var workingInv = p.inventory
        for (ing in rec.ingredients) {
            workingInv = ItemSystem.consumeItemCount(workingInv, ing.itemId, ing.qty) ?: run {
                showToast("Eksik üretim malzemesi!", "Missing crafting materials!")
                return
            }
        }
        val outDef = catalog.items[rec.outputItemId] ?: return
        val outcome = ItemSystem.craftRecipe(outDef, rec.outputQty)
        mutateActiveProfile { cur ->
            val nextInv = if (outDef.slot != ItemSlot.NONE) {
                workingInv + outcome.item
            } else {
                ItemSystem.addItemToInventory(workingInv, outDef, rec.outputQty)
            }
            val nextLife = LifeSkillSystem.addLifeSkillXp(cur.lifeSkills, rec.skill, rec.xpGain)
            val (nq, ready) = QuestEngine.advanceQuests(cur.quests, "CRAFT", outDef.id, 1, catalog)
            ready.forEach { showToast("Görev Hazır: ${it.titleTr}", "Quest Ready: ${it.titleEn}") }
            cur.copy(gold = cur.gold - rec.goldCost, inventory = nextInv, lifeSkills = nextLife, quests = nq)
        }
        soundEngine.play(SoundEffect.ENHANCE_SUCCESS)
        showToast("Üretildi (${outcome.quality}): ${outDef.nameTr}", "Crafted (${outcome.quality}): ${outDef.nameEn}")
        saveActiveProfileNow()
    }

    fun buyShopItem(itemDefId: String) {
        val p = _uiState.value.activeProfile ?: return
        val def = catalog.items[itemDefId] ?: return
        if (def.buyPrice <= 0 || p.gold < def.buyPrice) {
            showToast("Yetersiz altın!", "Not enough gold!")
            return
        }
        mutateActiveProfile { cur ->
            cur.copy(gold = cur.gold - def.buyPrice, inventory = ItemSystem.addItemToInventory(cur.inventory, def, 1))
        }
        soundEngine.play(SoundEffect.LOOT)
        showToast("Satın alındı: ${def.nameTr}", "Purchased: ${def.nameEn}")
    }

    // --- Skills, Pets, Mounts, Titles, Settings ---
    fun upgradeSkill(skillId: String) {
        val p = _uiState.value.activeProfile ?: return
        val curLv = p.skillLevels[skillId] ?: 1
        if (curLv >= 10) return
        val goldCost = curLv * 120L
        if (p.skillPoints <= 0) {
            showToast("Beceri puanı (SP) yetersiz!", "No Skill Points left!")
            return
        }
        if (p.gold < goldCost) {
            showToast("Yetersiz altın ($goldCost G)!", "Not enough gold ($goldCost G)!")
            return
        }
        mutateActiveProfile { cur ->
            cur.copy(
                skillPoints = cur.skillPoints - 1,
                gold = cur.gold - goldCost,
                skillLevels = cur.skillLevels + (skillId to (curLv + 1))
            )
        }
        soundEngine.play(SoundEffect.ENHANCE_SUCCESS)
    }

    fun togglePetActive(petId: String) {
        val p = _uiState.value.activeProfile ?: return
        val maxSlots = PetMountSystem.maxActivePetSlots(p.level)
        mutateActiveProfile { cur ->
            val target = cur.ownedPets.find { it.petId == petId } ?: return@mutateActiveProfile cur
            val nextActive = !target.active
            val updated = cur.ownedPets.map { pet ->
                when {
                    pet.petId == petId -> pet.copy(active = nextActive)
                    nextActive && maxSlots == 1 -> pet.copy(active = false)
                    else -> pet
                }
            }
            cur.copy(ownedPets = updated)
        }
    }

    fun feedPet(petId: String) {
        val p = _uiState.value.activeProfile ?: return
        val foodDefId = when {
            p.inventory.any { it.defId == "mat_pet_food" } -> "mat_pet_food"
            p.inventory.any { it.defId == "mat_silver_fish" } -> "mat_silver_fish"
            else -> null
        }
        if (foodDefId == null) {
            showToast("Çantada Pet Yemi veya Balık yok!", "No Pet Treat or Fish in bag!")
            return
        }
        val expGain = catalog.items[foodDefId]?.petExp ?: 100
        val nextInv = ItemSystem.consumeItemCount(p.inventory, foodDefId, 1) ?: return
        mutateActiveProfile { cur ->
            val updated = cur.ownedPets.map { if (it.petId == petId) PetMountSystem.feedPet(it, expGain) else it }
            cur.copy(inventory = nextInv, ownedPets = updated)
        }
        soundEngine.play(SoundEffect.LOOT)
        showToast("Pet beslendi! (+$expGain XP)", "Pet fed! (+$expGain XP)")
    }

    fun buyPet(petId: String) {
        val p = _uiState.value.activeProfile ?: return
        val def = catalog.pets[petId] ?: return
        if (p.ownedPets.any { it.petId == petId }) return
        if (p.gold < def.buyPrice) {
            showToast("Yetersiz altın (${def.buyPrice} G)", "Not enough gold (${def.buyPrice} G)")
            return
        }
        mutateActiveProfile { cur ->
            cur.copy(gold = cur.gold - def.buyPrice, ownedPets = cur.ownedPets + OwnedPet(petId, 1, 0, active = false))
        }
        soundEngine.play(SoundEffect.LEVEL_UP)
        showToast("Yeni Pet: ${def.nameTr}!", "Unlocked Pet: ${def.nameEn}!")
    }

    fun selectOrBuyMount(mountId: String) {
        val p = _uiState.value.activeProfile ?: return
        val def = catalog.mounts[mountId] ?: return
        if (mountId in p.ownedMountIds) {
            mutateActiveProfile { it.copy(selectedMountId = mountId) }
            showToast("Seçili Binek: ${def.nameTr}", "Active Mount: ${def.nameEn}")
        } else {
            if (p.gold < def.buyPrice) {
                showToast("Yetersiz altın (${def.buyPrice} G)", "Not enough gold (${def.buyPrice} G)")
                return
            }
            mutateActiveProfile { cur ->
                cur.copy(gold = cur.gold - def.buyPrice, ownedMountIds = cur.ownedMountIds + mountId, selectedMountId = mountId)
            }
            soundEngine.play(SoundEffect.LEVEL_UP)
            showToast("Yeni Binek: ${def.nameTr}!", "Unlocked Mount: ${def.nameEn}!")
        }
    }

    fun equipTitle(achievementId: String?) {
        mutateActiveProfile { it.copy(activeTitleId = achievementId) }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            soundEngine.enabled = next.soundEnabled
            state.copy(settings = next)
        }
    }

    fun saveActiveProfileNow() {
        val snap = _uiState.value.world
        val p = _uiState.value.activeProfile ?: return
        val updated = p.copy(posX = snap.playerX, posY = snap.playerY)
        viewModelScope.launch {
            repository.saveProfile(updated)
            serverGateway.syncCheckpoint(updated.id, updated.zoneId, updated.posX, updated.posY)
        }
    }

    private fun mutateActiveProfile(mutator: (CharacterProfile) -> CharacterProfile) {
        _uiState.update { state ->
            val cur = state.activeProfile ?: return@update state
            val next = mutator(cur)
            val stats = simulation.computeStats(next)
            state.copy(activeProfile = next, derivedStats = stats)
        }
    }

    private fun showToast(tr: String, en: String) {
        val banner = ToastBanner(tr, en)
        _uiState.update { it.copy(toast = banner) }
        viewModelScope.launch {
            delay(2600L)
            _uiState.update { if (it.toast?.id == banner.id) it.copy(toast = null) else it }
        }
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch(Dispatchers.Default) {
            var lastNs = System.nanoTime()
            var fpsFrames = 0
            var fpsAccum = 0f
            var currentFps = 60
            while (isActive) {
                val state = _uiState.value
                val profile = state.activeProfile
                val targetFps = if (state.settings.batterySaver) 30 else state.settings.targetFps
                val frameMs = (1000L / targetFps.coerceIn(24, 60))

                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.005f, 0.05f)
                lastNs = nowNs

                fpsFrames++
                fpsAccum += dt
                if (fpsAccum >= 0.5f) {
                    currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
                    fpsFrames = 0
                    fpsAccum = 0f
                }

                if (profile != null && state.screen == AppScreen.IN_GAME) {
                    val highLod = state.settings.graphics != GraphicsQuality.LOW && !state.settings.batterySaver
                    val snapshot = simulation.step(dt, profile, currentFps, highLod)
                    val derived = simulation.computeStats(profile)
                    _uiState.update { it.copy(world = snapshot, derivedStats = derived) }

                    autoSaveCounter += dt
                    if (autoSaveCounter >= 12f) {
                        autoSaveCounter = 0f
                        val toSave = profile.copy(posX = snapshot.playerX, posY = snapshot.playerY)
                        repository.saveProfile(toSave)
                    }
                }
                delay(frameMs)
            }
        }
    }

    private fun stopGameLoop() {
        saveActiveProfileNow()
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    override fun onCleared() {
        stopGameLoop()
        super.onCleared()
    }
}
