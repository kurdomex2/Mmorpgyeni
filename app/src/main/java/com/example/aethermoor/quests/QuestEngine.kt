package com.example.aethermoor.quests

import com.example.aethermoor.data.*

enum class NpcQuestMarker { NONE, AVAILABLE, TURN_IN }

data class AutoWalkTarget(
    val x: Float,
    val y: Float,
    val labelTr: String,
    val labelEn: String
)

object QuestEngine {

    fun markerForNpc(
        npcId: String,
        playerLevel: Int,
        questStates: Map<String, QuestProgress>,
        catalog: GameCatalog
    ): NpcQuestMarker {
        val npcQuests = catalog.quests.filter { it.giverNpcId == npcId }
        if (npcQuests.any { questStates[it.id]?.state == "READY_TURN_IN" }) {
            return NpcQuestMarker.TURN_IN
        }
        val hasAvailable = npcQuests.any { q ->
            val st = questStates[q.id]
            st == null && playerLevel >= q.levelReq
        }
        return if (hasAvailable) NpcQuestMarker.AVAILABLE else NpcQuestMarker.NONE
    }

    fun advanceQuests(
        quests: Map<String, QuestProgress>,
        objKind: String,
        targetId: String,
        amount: Int,
        catalog: GameCatalog
    ): Pair<Map<String, QuestProgress>, List<QuestDefinition>> {
        val mutable = quests.toMutableMap()
        val newlyReady = mutableListOf<QuestDefinition>()

        quests.values.filter { it.state == "ACTIVE" }.forEach { qp ->
            val def = catalog.quests.find { it.id == qp.questId } ?: return@forEach
            val targetMatches = def.target == targetId || def.target == "any"
            if (def.objKind == objKind && targetMatches) {
                val next = (qp.progress + amount).coerceAtMost(def.requiredCount)
                val ready = next >= def.requiredCount
                mutable[qp.questId] = qp.copy(
                    progress = next,
                    state = if (ready) "READY_TURN_IN" else "ACTIVE"
                )
                if (ready) newlyReady.add(def)
            }
        }
        return mutable to newlyReady
    }

    /**
     * Resolves an Auto-Walk destination for a tracked quest inside the current zone.
     * Note (GDD 10.2): Auto-walk navigates to the objective; combat ALWAYS remains 100% manual.
     */
    fun findAutoWalkTarget(
        quest: QuestDefinition,
        progress: QuestProgress,
        currentZone: ZoneDefinition
    ): AutoWalkTarget? {
        if (progress.state == "READY_TURN_IN") {
            val npc = currentZone.npcs.find { it.id == quest.giverNpcId }
            if (npc != null) return AutoWalkTarget(npc.x, npc.y, npc.nameTr, npc.nameEn)
        }
        if (quest.zoneId != currentZone.id) {
            val portal = currentZone.portals.find { it.targetZone == quest.zoneId }
                ?: currentZone.portals.firstOrNull()
            if (portal != null) return AutoWalkTarget(portal.x, portal.y, portal.labelTr, portal.labelEn)
            return null
        }
        return when (quest.objKind) {
            "TALK" -> currentZone.npcs.find { it.id == quest.target }?.let {
                AutoWalkTarget(it.x, it.y, it.nameTr, it.nameEn)
            }
            "KILL" -> {
                val sp = currentZone.spawns.find { it.mobId == quest.target } ?: currentZone.spawns.firstOrNull()
                sp?.let { AutoWalkTarget(it.x, it.y, quest.titleTr, quest.titleEn) }
            }
            "COLLECT", "MINE", "FISH" -> {
                val nd = currentZone.nodes.find { it.itemId == quest.target }
                if (nd != null) {
                    AutoWalkTarget(nd.x, nd.y, quest.titleTr, quest.titleEn)
                } else {
                    val sp = currentZone.spawns.firstOrNull()
                    sp?.let { AutoWalkTarget(it.x, it.y, quest.titleTr, quest.titleEn) }
                }
            }
            "REACH" -> when (quest.target) {
                "crystal_portal" -> currentZone.portals.find { it.targetZone == "crystal_cave" }?.let {
                    AutoWalkTarget(it.x, it.y, it.labelTr, it.labelEn)
                }
                else -> AutoWalkTarget(currentZone.altarX, currentZone.altarY, "Aether Sunağı", "Aether Altar")
            }
            else -> currentZone.npcs.firstOrNull()?.let { AutoWalkTarget(it.x, it.y, it.nameTr, it.nameEn) }
        }
    }
}
