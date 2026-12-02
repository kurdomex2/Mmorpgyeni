package com.example.aethermoor.lifeskills

import com.example.aethermoor.core.LifeSkillType
import com.example.aethermoor.data.LifeSkillProgress
import kotlin.math.abs

/**
 * GDD Section 11: Life Skills — Fishing timing mini-game, Mining (3 hits), Herbalism, and 1-100 XP progression.
 */
data class FishingMiniGameState(
    val active: Boolean = false,
    val nodeId: String = "",
    val cursorPos: Float = 0.1f, // 0..1 oscillating marker
    val direction: Float = 1f,
    val speed: Float = 1.15f,
    val targetCenter: Float = 0.52f,
    val targetHalfWidth: Float = 0.14f,
    val lastResultTr: String? = null,
    val lastResultEn: String? = null
)

object LifeSkillSystem {

    fun xpToNextLifeLevel(level: Int): Int = 50 + level * 35

    fun addLifeSkillXp(
        skills: Map<LifeSkillType, LifeSkillProgress>,
        type: LifeSkillType,
        xpGain: Int
    ): Map<LifeSkillType, LifeSkillProgress> {
        val cur = skills[type] ?: LifeSkillProgress()
        if (cur.level >= 100) return skills
        var lv = cur.level
        var xp = cur.xp + xpGain
        while (lv < 100) {
            val req = xpToNextLifeLevel(lv)
            if (xp >= req) {
                xp -= req
                lv++
            } else break
        }
        return skills + (type to LifeSkillProgress(lv, xp))
    }

    fun stepFishing(state: FishingMiniGameState, dt: Float): FishingMiniGameState {
        if (!state.active) return state
        var nextPos = state.cursorPos + state.direction * state.speed * dt
        var dir = state.direction
        if (nextPos >= 1f) {
            nextPos = 1f
            dir = -1f
        } else if (nextPos <= 0f) {
            nextPos = 0f
            dir = 1f
        }
        return state.copy(cursorPos = nextPos, direction = dir)
    }

    fun evaluateFishingHook(state: FishingMiniGameState): Boolean {
        return abs(state.cursorPos - state.targetCenter) <= state.targetHalfWidth
    }
}
