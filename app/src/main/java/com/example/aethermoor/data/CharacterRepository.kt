package com.example.aethermoor.data

import com.example.aethermoor.core.*
import com.example.aethermoor.data.local.CharacterDao
import com.example.aethermoor.data.local.CharacterSaveEntity
import com.example.aethermoor.social.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class QuestProgress(
    val questId: String,
    val state: String, // ACTIVE, READY_TURN_IN, COMPLETED
    val progress: Int = 0
)

data class LifeSkillProgress(
    val level: Int = 1,
    val xp: Int = 0
)

data class CharacterProfile(
    val id: String,
    val serverId: String,
    val name: String,
    val faction: Faction,
    val race: Race,
    val heroClass: HeroClass,
    val hairColorHex: Long,
    val skinToneIndex: Int,
    val level: Int = 1,
    val xp: Long = 0L,
    val restXpPool: Long = 1000L,
    val gold: Long = 450L,
    val diamonds: Int = 50,
    val factionPoints: Int = 0,
    val skillPoints: Int = 2,
    val zoneId: String = "solhaven",
    val posX: Float = 80f,
    val posY: Float = 82f,
    val inventory: List<ItemInstance> = emptyList(),
    val equipment: Map<ItemSlot, ItemInstance> = emptyMap(),
    val skillLevels: Map<String, Int> = emptyMap(),
    val quests: Map<String, QuestProgress> = emptyMap(),
    val ownedPets: List<OwnedPet> = emptyList(),
    val ownedMountIds: List<String> = emptyList(),
    val selectedMountId: String? = null,
    val lifeSkills: Map<LifeSkillType, LifeSkillProgress> = LifeSkillType.entries.associateWith { LifeSkillProgress() },
    val unlockedAchievements: Set<String> = emptySet(),
    val activeTitleId: String? = null,
    val enhancePity: Int = 0,
    val dailyDungeonRuns: Int = 0,
    val social: SocialEconomyProfile = SocialEconomyProfile(),
    val lastSavedMs: Long = System.currentTimeMillis()
)

class CharacterRepository(private val dao: CharacterDao) {
    fun observeServerCharacters(serverId: String): Flow<List<CharacterSaveEntity>> =
        dao.observeCharactersForServer(serverId)

    suspend fun saveProfile(profile: CharacterProfile) {
        dao.upsert(profile.toEntity())
    }

    suspend fun deleteCharacter(id: String) {
        dao.deleteById(id)
    }

    fun createStarterProfile(
        serverId: String,
        name: String,
        faction: Faction,
        race: Race,
        heroClass: HeroClass,
        hairColorHex: Long,
        skinToneIndex: Int,
        catalog: GameCatalog
    ): CharacterProfile {
        val startZone = if (faction == Faction.SOLARI) "solhaven" else "lunareach"
        val zone = catalog.zones[startZone]
        val starterWeapon = ItemInstance(
            uid = UUID.randomUUID().toString(),
            defId = heroClass.starterWeaponId,
            quantity = 1,
            enhanceLevel = 0,
            durability = 100
        )
        val equip = mutableMapOf(ItemSlot.MAIN_HAND to starterWeapon)
        if (heroClass == HeroClass.WARDEN) {
            equip[ItemSlot.OFF_HAND] = ItemInstance(UUID.randomUUID().toString(), "wpn_warden_t1", 1, 0, 100)
        }
        val starterPetId = if (faction == Faction.SOLARI) "pet_sand_fennec" else "pet_shadow_cub"
        val starterBag = listOf(
            ItemInstance(UUID.randomUUID().toString(), "potion_hp_small", quantity = 8, durability = 0),
            ItemInstance(UUID.randomUUID().toString(), "potion_mp_small", quantity = 5, durability = 0),
            ItemInstance(UUID.randomUUID().toString(), "mat_enhance_stone", quantity = 4, durability = 0),
            ItemInstance(UUID.randomUUID().toString(), "mat_pet_food", quantity = 3, durability = 0),
            ItemInstance(UUID.randomUUID().toString(), "item_revive_charm", quantity = 2, durability = 0)
        )
        val firstQuests = mutableMapOf<String, QuestProgress>()
        val introId = if (faction == Faction.SOLARI) "q_main_01" else "q_side_04"
        firstQuests[introId] = QuestProgress(introId, "ACTIVE", 0)
        firstQuests["q_daily_01"] = QuestProgress("q_daily_01", "ACTIVE", 0)
        firstQuests["q_explore_01"] = QuestProgress("q_explore_01", "ACTIVE", 0)

        val classSkills = catalog.skillsByClass[heroClass].orEmpty().associate { it.id to 1 }
        return CharacterProfile(
            id = UUID.randomUUID().toString(),
            serverId = serverId,
            name = name.trim(),
            faction = faction,
            race = race,
            heroClass = heroClass,
            hairColorHex = hairColorHex,
            skinToneIndex = skinToneIndex,
            zoneId = startZone,
            posX = zone?.spawnX ?: 80f,
            posY = zone?.spawnY ?: 82f,
            inventory = starterBag,
            equipment = equip,
            skillLevels = classSkills,
            quests = firstQuests,
            ownedPets = listOf(OwnedPet(starterPetId, level = 1, exp = 0, active = true)),
            ownedMountIds = listOf("mnt_solari_steed", "mnt_aether_griffin"),
            selectedMountId = "mnt_aether_griffin"
        )
    }

    fun fromEntity(e: CharacterSaveEntity): CharacterProfile {
        val elapsedHours = ((System.currentTimeMillis() - e.lastSavedMs).coerceAtLeast(0L) / 3_600_000L).coerceAtMost(8L)
        val updatedRestXp = (e.restXpPool + elapsedHours * 1000L).coerceAtMost(8000L)
        return CharacterProfile(
            id = e.id,
            serverId = e.serverId,
            name = e.name,
            faction = runCatching { Faction.valueOf(e.faction) }.getOrDefault(Faction.SOLARI),
            race = runCatching { Race.valueOf(e.race) }.getOrDefault(Race.ALDREN),
            heroClass = runCatching { HeroClass.valueOf(e.heroClass) }.getOrDefault(HeroClass.VANGUARD),
            hairColorHex = e.hairColorHex,
            skinToneIndex = e.skinToneIndex,
            level = e.level,
            xp = e.xp,
            restXpPool = updatedRestXp,
            gold = e.gold,
            diamonds = e.diamonds,
            factionPoints = e.factionPoints,
            skillPoints = e.skillPoints,
            zoneId = e.zoneId,
            posX = e.posX,
            posY = e.posY,
            inventory = deserializeItems(e.inventoryJson),
            equipment = deserializeEquipment(e.equipmentJson),
            skillLevels = deserializeSkillLevels(e.skillLevelsJson),
            quests = deserializeQuests(e.questsJson),
            ownedPets = deserializePets(e.petsJson),
            ownedMountIds = deserializeMountIds(e.mountsJson).first,
            selectedMountId = deserializeMountIds(e.mountsJson).second,
            lifeSkills = deserializeLifeSkills(e.lifeSkillsJson),
            unlockedAchievements = deserializeStringSet(e.achievementsJson),
            activeTitleId = e.activeTitleId,
            enhancePity = e.enhancePity,
            dailyDungeonRuns = e.dailyDungeonRuns,
            social = deserializeSocial(e.socialStateJson),
            lastSavedMs = e.lastSavedMs
        )
    }

    private fun CharacterProfile.toEntity(): CharacterSaveEntity = CharacterSaveEntity(
        id = id,
        serverId = serverId,
        name = name,
        faction = faction.name,
        race = race.name,
        heroClass = heroClass.name,
        hairColorHex = hairColorHex,
        skinToneIndex = skinToneIndex,
        level = level,
        xp = xp,
        restXpPool = restXpPool,
        gold = gold,
        diamonds = diamonds,
        factionPoints = factionPoints,
        skillPoints = skillPoints,
        zoneId = zoneId,
        posX = posX,
        posY = posY,
        inventoryJson = serializeItems(inventory),
        equipmentJson = serializeEquipment(equipment),
        skillLevelsJson = JSONObject(skillLevels).toString(),
        questsJson = serializeQuests(quests),
        petsJson = serializePets(ownedPets),
        mountsJson = serializeMounts(ownedMountIds, selectedMountId),
        lifeSkillsJson = serializeLifeSkills(lifeSkills),
        achievementsJson = JSONArray(unlockedAchievements.toList()).toString(),
        activeTitleId = activeTitleId,
        enhancePity = enhancePity,
        dailyDungeonRuns = dailyDungeonRuns,
        socialStateJson = serializeSocial(social),
        lastSavedMs = System.currentTimeMillis()
    )

    private fun itemToJson(it: ItemInstance): JSONObject = JSONObject().apply {
        put("uid", it.uid)
        put("defId", it.defId)
        put("qty", it.quantity)
        put("enh", it.enhanceLevel)
        put("dur", it.durability)
        put("bnd", it.bound)
        put("ea", it.extraAtk.toDouble())
        put("ed", it.extraDef.toDouble())
        put("eh", it.extraHp)
        put("ec", it.extraCrit.toDouble())
        put("gems", JSONArray(it.socketedGemIds))
        put("q", it.qualityTag)
    }

    private fun jsonToItem(o: JSONObject): ItemInstance {
        val gArr = o.optJSONArray("gems") ?: JSONArray()
        val gems = buildList { for (i in 0 until gArr.length()) add(gArr.getString(i)) }
        return ItemInstance(
            uid = o.getString("uid"),
            defId = o.getString("defId"),
            quantity = o.optInt("qty", 1),
            enhanceLevel = o.optInt("enh", 0),
            durability = o.optInt("dur", 100),
            bound = o.optBoolean("bnd", false),
            extraAtk = o.optDouble("ea", 0.0).toFloat(),
            extraDef = o.optDouble("ed", 0.0).toFloat(),
            extraHp = o.optInt("eh", 0),
            extraCrit = o.optDouble("ec", 0.0).toFloat(),
            socketedGemIds = gems,
            qualityTag = o.optString("q", "NORMAL")
        )
    }

    private fun serializeItems(list: List<ItemInstance>): String =
        JSONArray().apply { list.forEach { put(itemToJson(it)) } }.toString()

    private fun deserializeItems(json: String): List<ItemInstance> = runCatching {
        val arr = JSONArray(json)
        buildList { for (i in 0 until arr.length()) add(jsonToItem(arr.getJSONObject(i))) }
    }.getOrDefault(emptyList())

    private fun serializeEquipment(map: Map<ItemSlot, ItemInstance>): String =
        JSONObject().apply { map.forEach { (k, v) -> put(k.name, itemToJson(v)) } }.toString()

    private fun deserializeEquipment(json: String): Map<ItemSlot, ItemInstance> = runCatching {
        val obj = JSONObject(json)
        val out = mutableMapOf<ItemSlot, ItemInstance>()
        obj.keys().forEach { k ->
            runCatching { ItemSlot.valueOf(k) }.getOrNull()?.let { slot ->
                out[slot] = jsonToItem(obj.getJSONObject(k))
            }
        }
        out
    }.getOrDefault(emptyMap())

    private fun deserializeSkillLevels(json: String): Map<String, Int> = runCatching {
        val obj = JSONObject(json)
        val out = mutableMapOf<String, Int>()
        obj.keys().forEach { k -> out[k] = obj.optInt(k, 1) }
        out
    }.getOrDefault(emptyMap())

    private fun serializeQuests(map: Map<String, QuestProgress>): String =
        JSONArray().apply {
            map.values.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.questId)
                    put("st", q.state)
                    put("pr", q.progress)
                })
            }
        }.toString()

    private fun deserializeQuests(json: String): Map<String, QuestProgress> = runCatching {
        val arr = JSONArray(json)
        val out = mutableMapOf<String, QuestProgress>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            out[id] = QuestProgress(id, o.getString("st"), o.optInt("pr", 0))
        }
        out
    }.getOrDefault(emptyMap())

    private fun serializePets(list: List<OwnedPet>): String =
        JSONArray().apply {
            list.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.petId)
                    put("lv", p.level)
                    put("xp", p.exp)
                    put("act", p.active)
                })
            }
        }.toString()

    private fun deserializePets(json: String): List<OwnedPet> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(OwnedPet(o.getString("id"), o.optInt("lv", 1), o.optInt("xp", 0), o.optBoolean("act", false)))
            }
        }
    }.getOrDefault(emptyList())

    private fun serializeMounts(ids: List<String>, selected: String?): String =
        JSONObject().apply {
            put("ids", JSONArray(ids))
            put("sel", selected ?: "")
        }.toString()

    private fun deserializeMountIds(json: String): Pair<List<String>, String?> = runCatching {
        val o = JSONObject(json)
        val arr = o.optJSONArray("ids") ?: JSONArray()
        val ids = buildList { for (i in 0 until arr.length()) add(arr.getString(i)) }
        val sel = o.optString("sel", "").ifEmpty { ids.firstOrNull() }
        ids to sel
    }.getOrDefault(emptyList<String>() to null)

    private fun serializeLifeSkills(map: Map<LifeSkillType, LifeSkillProgress>): String =
        JSONObject().apply {
            map.forEach { (k, v) ->
                put(k.name, JSONObject().apply { put("lv", v.level); put("xp", v.xp) })
            }
        }.toString()

    private fun deserializeLifeSkills(json: String): Map<LifeSkillType, LifeSkillProgress> = runCatching {
        val obj = JSONObject(json)
        LifeSkillType.entries.associateWith { type ->
            val sub = obj.optJSONObject(type.name)
            if (sub != null) LifeSkillProgress(sub.optInt("lv", 1), sub.optInt("xp", 0)) else LifeSkillProgress()
        }
    }.getOrDefault(LifeSkillType.entries.associateWith { LifeSkillProgress() })

    private fun deserializeStringSet(json: String): Set<String> = runCatching {
        val arr = JSONArray(json)
        buildSet { for (i in 0 until arr.length()) add(arr.getString(i)) }
    }.getOrDefault(emptySet())

    private fun serializeSocial(s: SocialEconomyProfile): String = JSONObject().apply {
        put("guild", JSONObject().apply {
            put("j", s.guild.joined)
            put("n", s.guild.name)
            put("lv", s.guild.level)
            put("xp", s.guild.exp)
            put("c", s.guild.contribution)
            put("gp", s.guild.guildPoints)
        })
        put("arena", JSONObject().apply {
            put("elo", s.arena.elo)
            put("w", s.arena.wins)
            put("l", s.arena.losses)
            put("ap", s.arena.arenaPoints)
        })
        put("mail", JSONArray().apply {
            s.mail.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("fr", m.fromName)
                    put("st", m.subjectTr); put("se", m.subjectEn)
                    put("bt", m.bodyTr); put("be", m.bodyEn)
                    put("g", m.attachedGold); put("d", m.attachedDiamonds)
                    put("it", m.attachedItemId ?: ""); put("cl", m.claimed)
                })
            }
        })
        put("ah", JSONArray().apply {
            s.auctionListings.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("sn", a.sellerName)
                    put("pl", a.isPlayerListing); put("pr", a.priceGold)
                    put("dur", a.durationHours); put("item", itemToJson(a.item))
                })
            }
        })
    }.toString()

    private fun deserializeSocial(json: String): SocialEconomyProfile = runCatching {
        if (json.isBlank() || json == "{}") return SocialEconomyProfile()
        val o = JSONObject(json)
        val go = o.optJSONObject("guild")
        val guild = if (go != null) GuildState(
            joined = go.optBoolean("j", false),
            name = go.optString("n", ""),
            level = go.optInt("lv", 1),
            exp = go.optInt("xp", 0),
            contribution = go.optInt("c", 0),
            guildPoints = go.optInt("gp", 0)
        ) else GuildState()

        val ao = o.optJSONObject("arena")
        val arena = if (ao != null) ArenaState(
            elo = ao.optInt("elo", 1000),
            wins = ao.optInt("w", 0),
            losses = ao.optInt("l", 0),
            arenaPoints = ao.optInt("ap", 150)
        ) else ArenaState()

        val mArr = o.optJSONArray("mail")
        val mail = if (mArr != null) buildList {
            for (i in 0 until mArr.length()) {
                val mo = mArr.getJSONObject(i)
                add(MailMessage(
                    id = mo.getString("id"), fromName = mo.getString("fr"),
                    subjectTr = mo.getString("st"), subjectEn = mo.getString("se"),
                    bodyTr = mo.getString("bt"), bodyEn = mo.getString("be"),
                    attachedGold = mo.optLong("g", 0L), attachedDiamonds = mo.optInt("d", 0),
                    attachedItemId = mo.optString("it", "").ifEmpty { null },
                    claimed = mo.optBoolean("cl", false)
                ))
            }
        } else defaultStarterMail()

        val ahArr = o.optJSONArray("ah")
        val ah = if (ahArr != null) buildList {
            for (i in 0 until ahArr.length()) {
                val ho = ahArr.getJSONObject(i)
                add(AuctionListing(
                    id = ho.getString("id"), sellerName = ho.getString("sn"),
                    isPlayerListing = ho.optBoolean("pl", false),
                    item = jsonToItem(ho.getJSONObject("item")),
                    priceGold = ho.optLong("pr", 100L),
                    durationHours = ho.optInt("dur", 24)
                ))
            }
        } else defaultMarketListings()

        SocialEconomyProfile(guild = guild, arena = arena, mail = mail, auctionListings = ah)
    }.getOrDefault(SocialEconomyProfile())
}
