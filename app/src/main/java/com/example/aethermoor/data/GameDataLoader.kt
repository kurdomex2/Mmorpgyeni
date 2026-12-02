package com.example.aethermoor.data

import android.content.Context
import com.example.aethermoor.core.*
import org.json.JSONArray
import org.json.JSONObject

object GameDataLoader {
    fun loadCatalog(context: Context): GameCatalog {
        val itemsJson = JSONObject(readAsset(context, "data/items.json"))
        val skillsJson = JSONObject(readAsset(context, "data/skills.json"))
        val mobsJson = JSONObject(readAsset(context, "data/mobs.json"))
        val questsJson = JSONObject(readAsset(context, "data/quests.json"))
        val petsMountsJson = JSONObject(readAsset(context, "data/pets_mounts.json"))
        val recipesJson = JSONObject(readAsset(context, "data/recipes.json"))
        val zonesJson = JSONObject(readAsset(context, "data/zones.json"))

        val items = parseItems(itemsJson.getJSONArray("items"))
        val sets = parseSets(itemsJson.getJSONArray("sets"))
        val skillsList = parseSkills(skillsJson.getJSONArray("skills"))
        val mobs = parseMobs(mobsJson.getJSONArray("mobs"))
        val quests = parseQuests(questsJson.getJSONArray("quests"))
        val pets = parsePets(petsMountsJson.getJSONArray("pets"))
        val mounts = parseMounts(petsMountsJson.getJSONArray("mounts"))
        val recipes = parseRecipes(recipesJson.getJSONArray("recipes"))
        val zones = parseZones(zonesJson.getJSONArray("zones"))

        return GameCatalog(
            items = items.associateBy { it.id },
            sets = sets.associateBy { it.id },
            skills = skillsList.associateBy { it.id },
            skillsByClass = skillsList.groupBy { it.heroClass }.mapValues { (_, list) -> list.sortedBy { it.slotIndex } },
            mobs = mobs.associateBy { it.id },
            quests = quests,
            pets = pets.associateBy { it.id },
            mounts = mounts.associateBy { it.id },
            recipes = recipes,
            zones = zones.associateBy { it.id }
        )
    }

    private fun readAsset(context: Context, path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }

    private fun parseColor(hex: String): Long {
        val clean = hex.removePrefix("#")
        return when (clean.length) {
            6 -> (0xFF000000L or clean.toLong(16))
            8 -> clean.toLong(16)
            else -> 0xFF8899AAL
        }
    }

    private fun parseItems(arr: JSONArray): List<ItemDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val stats = o.optJSONObject("base_stats") ?: JSONObject()
            val classesArr = o.optJSONArray("classes") ?: JSONArray()
            val classes = buildList { for (c in 0 until classesArr.length()) add(classesArr.getString(c)) }
            add(
                ItemDefinition(
                    id = o.getString("id"),
                    nameTr = o.getString("name_tr"),
                    nameEn = o.getString("name_en"),
                    type = ItemType.valueOf(o.getString("type")),
                    slot = ItemSlot.valueOf(o.getString("slot")),
                    rarity = Rarity.valueOf(o.getString("rarity")),
                    levelReq = o.optInt("level_req", 1),
                    classes = classes,
                    weaponDamage = stats.optDouble("weapon_damage", 0.0).toFloat(),
                    defense = stats.optDouble("defense", 0.0).toFloat(),
                    str = stats.optInt("str", 0),
                    agi = stats.optInt("agi", 0),
                    intStat = stats.optInt("int", 0),
                    vit = stats.optInt("vit", 0),
                    spi = stats.optInt("spi", 0),
                    maxHp = stats.optInt("max_hp", 0),
                    maxMp = stats.optInt("max_mp", 0),
                    critChance = stats.optDouble("crit_chance", 0.0).toFloat(),
                    critDamage = stats.optDouble("crit_damage", 0.0).toFloat(),
                    blockChance = stats.optDouble("block_chance", 0.0).toFloat(),
                    dodgeChance = stats.optDouble("dodge_chance", 0.0).toFloat(),
                    healHp = stats.optInt("heal_hp", 0),
                    healMp = stats.optInt("heal_mp", 0),
                    petExp = stats.optInt("pet_exp", 0),
                    sockets = o.optInt("sockets", 0),
                    bind = BindType.valueOf(o.optString("bind", "FREE")),
                    maxDurability = o.optInt("durability", 100),
                    sellPrice = o.optInt("sell_price", 10),
                    buyPrice = o.optInt("buy_price", 0),
                    setId = if (o.isNull("set_id")) null else o.optString("set_id").ifEmpty { null }
                )
            )
        }
    }

    private fun parseSets(arr: JSONArray): List<ItemSetDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ItemSetDefinition(
                    id = o.getString("id"),
                    nameTr = o.getString("name_tr"),
                    nameEn = o.getString("name_en"),
                    bonus2Tr = o.getString("bonus_2_tr"),
                    bonus2En = o.getString("bonus_2_en"),
                    bonus4Tr = o.getString("bonus_4_tr"),
                    bonus4En = o.getString("bonus_4_en"),
                    bonus6Tr = o.getString("bonus_6_tr"),
                    bonus6En = o.getString("bonus_6_en")
                )
            )
        }
    }

    private fun parseSkills(arr: JSONArray): List<SkillDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                SkillDefinition(
                    id = o.getString("id"),
                    heroClass = HeroClass.valueOf(o.getString("class")),
                    slotIndex = o.getInt("slot"),
                    unlockLevel = o.getInt("unlock_level"),
                    nameTr = o.getString("name_tr"),
                    nameEn = o.getString("name_en"),
                    descTr = o.getString("desc_tr"),
                    descEn = o.getString("desc_en"),
                    cooldown = o.getDouble("cooldown").toFloat(),
                    cost = o.getDouble("cost").toFloat(),
                    gain = o.getDouble("gain").toFloat(),
                    range = o.getDouble("range").toFloat(),
                    aoeRadius = o.getDouble("aoe").toFloat(),
                    scale = o.getDouble("scale").toFloat(),
                    statKind = o.getString("stat"),
                    effect = StatusEffectType.valueOf(o.getString("effect")),
                    effectDuration = o.getDouble("effect_dur").toFloat(),
                    colorHex = parseColor(o.getString("color"))
                )
            )
        }
    }

    private fun parseMobs(arr: JSONArray): List<MobDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val dArr = o.getJSONArray("drops")
            val drops = buildList {
                for (d in 0 until dArr.length()) {
                    val dd = dArr.getJSONObject(d)
                    add(LootDropEntry(dd.getString("item_id"), dd.getDouble("chance").toFloat()))
                }
            }
            add(
                MobDefinition(
                    id = o.getString("id"),
                    nameTr = o.getString("name_tr"),
                    nameEn = o.getString("name_en"),
                    level = o.getInt("level"),
                    hp = o.getInt("hp"),
                    physAtk = o.getDouble("phys_atk").toFloat(),
                    defense = o.getDouble("defense").toFloat(),
                    aggressive = o.getString("behavior") == "AGGRESSIVE",
                    aggroRange = o.getDouble("aggro_range").toFloat(),
                    leashRange = o.getDouble("leash").toFloat(),
                    attackRange = o.getDouble("attack_range").toFloat(),
                    moveSpeed = o.getDouble("move_speed").toFloat(),
                    xp = o.getInt("xp"),
                    goldMin = o.getInt("gold_min"),
                    goldMax = o.getInt("gold_max"),
                    respawnSec = o.getDouble("respawn_sec").toFloat(),
                    isBoss = o.getBoolean("is_boss"),
                    colorHex = parseColor(o.getString("color")),
                    shape = o.getString("shape"),
                    drops = drops
                )
            )
        }
    }

    private fun parseQuests(arr: JSONArray): List<QuestDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                QuestDefinition(
                    id = o.getString("id"),
                    type = o.getString("type"),
                    levelReq = o.getInt("level_req"),
                    zoneId = o.getString("zone_id"),
                    giverNpcId = o.getString("giver_npc"),
                    titleTr = o.getString("title_tr"),
                    titleEn = o.getString("title_en"),
                    descTr = o.getString("desc_tr"),
                    descEn = o.getString("desc_en"),
                    objKind = o.getString("obj_kind"),
                    target = o.getString("target"),
                    requiredCount = o.getInt("count"),
                    xp = o.getInt("xp"),
                    gold = o.getInt("gold"),
                    diamonds = o.optInt("diamonds", 0),
                    rewardItemId = if (o.isNull("reward_item")) null else o.optString("reward_item").ifEmpty { null }
                )
            )
        }
    }

    private fun parsePets(arr: JSONArray): List<PetDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                PetDefinition(
                    id = o.getString("id"),
                    nameTr = o.getString("name_tr"),
                    nameEn = o.getString("name_en"),
                    rarity = Rarity.valueOf(o.getString("rarity")),
                    factionStarter = o.getString("faction_starter"),
                    colorHex = parseColor(o.getString("color")),
                    recoveryBonus = o.getDouble("recovery_bonus").toFloat(),
                    goldBonus = o.getDouble("gold_bonus").toFloat(),
                    xpBonus = o.getDouble("xp_bonus").toFloat(),
                    atkBonus = o.getDouble("atk_bonus").toFloat(),
                    defBonus = o.getDouble("def_bonus").toFloat(),
                    lootRadius = o.getDouble("loot_radius").toFloat(),
                    buyPrice = o.getInt("buy_price"),
                    descTr = o.getString("desc_tr"),
                    descEn = o.getString("desc_en")
                )
            )
        }
    }

    private fun parseMounts(arr: JSONArray): List<MountDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                MountDefinition(
                    id = o.getString("id"),
                    nameTr = o.getString("name_tr"),
                    nameEn = o.getString("name_en"),
                    rarity = Rarity.valueOf(o.getString("rarity")),
                    canFly = o.getBoolean("can_fly"),
                    speedBonus = o.getDouble("speed_bonus").toFloat(),
                    flightStamina = o.getDouble("flight_stamina").toFloat(),
                    colorHex = parseColor(o.getString("color")),
                    buyPrice = o.getInt("buy_price"),
                    descTr = o.getString("desc_tr"),
                    descEn = o.getString("desc_en")
                )
            )
        }
    }

    private fun parseRecipes(arr: JSONArray): List<CraftRecipe> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val ingArr = o.getJSONArray("ingredients")
            val ings = buildList {
                for (k in 0 until ingArr.length()) {
                    val io = ingArr.getJSONObject(k)
                    add(RecipeIngredient(io.getString("item_id"), io.getInt("qty")))
                }
            }
            add(
                CraftRecipe(
                    id = o.getString("id"),
                    skill = LifeSkillType.valueOf(o.getString("skill")),
                    reqLevel = o.getInt("req_level"),
                    outputItemId = o.getString("output_item"),
                    outputQty = o.getInt("output_qty"),
                    goldCost = o.getInt("gold_cost"),
                    xpGain = o.getInt("xp_gain"),
                    ingredients = ings
                )
            )
        }
    }

    private fun parseZones(arr: JSONArray): List<ZoneDefinition> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val npcsArr = o.getJSONArray("npcs")
            val npcs = buildList {
                for (k in 0 until npcsArr.length()) {
                    val n = npcsArr.getJSONObject(k)
                    add(
                        ZoneNpcDef(
                            n.getString("id"), n.getString("name_tr"), n.getString("name_en"),
                            n.getString("role"), n.getDouble("x").toFloat(), n.getDouble("y").toFloat(),
                            n.getString("dialog_tr"), n.getString("dialog_en")
                        )
                    )
                }
            }
            val spArr = o.getJSONArray("spawns")
            val spawns = buildList {
                for (k in 0 until spArr.length()) {
                    val s = spArr.getJSONObject(k)
                    add(ZoneSpawnDef(s.getString("mob_id"), s.getDouble("x").toFloat(), s.getDouble("y").toFloat(), s.getInt("count"), s.getDouble("radius").toFloat()))
                }
            }
            val ndArr = o.getJSONArray("nodes")
            val nodes = buildList {
                for (k in 0 until ndArr.length()) {
                    val n = ndArr.getJSONObject(k)
                    add(ZoneNodeDef(n.getString("id"), n.getString("kind"), n.getDouble("x").toFloat(), n.getDouble("y").toFloat(), n.getString("item_id")))
                }
            }
            val ptArr = o.getJSONArray("portals")
            val portals = buildList {
                for (k in 0 until ptArr.length()) {
                    val p = ptArr.getJSONObject(k)
                    add(ZonePortalDef(p.getString("id"), p.getString("target_zone"), p.getString("label_tr"), p.getString("label_en"), p.getDouble("x").toFloat(), p.getDouble("y").toFloat()))
                }
            }
            add(
                ZoneDefinition(
                    id = o.getString("id"),
                    nameTr = o.getString("name_tr"),
                    nameEn = o.getString("name_en"),
                    levelRange = o.getString("level_range"),
                    faction = o.getString("faction"),
                    isDungeon = o.getBoolean("is_dungeon"),
                    flightAllowed = o.getBoolean("flight_allowed"),
                    width = o.getDouble("width").toFloat(),
                    height = o.getDouble("height").toFloat(),
                    spawnX = o.getDouble("spawn_x").toFloat(),
                    spawnY = o.getDouble("spawn_y").toFloat(),
                    altarX = o.getDouble("altar_x").toFloat(),
                    altarY = o.getDouble("altar_y").toFloat(),
                    groundPrimary = parseColor(o.getString("ground_primary")),
                    groundSecondary = parseColor(o.getString("ground_secondary")),
                    waterColor = parseColor(o.getString("water_color")),
                    ambientTint = parseColor(o.getString("ambient_tint")),
                    npcs = npcs,
                    spawns = spawns,
                    nodes = nodes,
                    portals = portals
                )
            )
        }
    }
}
