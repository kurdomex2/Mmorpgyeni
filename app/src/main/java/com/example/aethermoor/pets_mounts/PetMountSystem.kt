package com.example.aethermoor.pets_mounts

import com.example.aethermoor.data.*

/**
 * GDD Section 9: Pet, Mount & Flight Systems
 * - Pet bonuses are ALWAYS active + auto-loot pickup.
 * - Mount bonuses apply ONLY while mounted; auto-dismount on combat/damage.
 * - Flight is open-world only (disabled in dungeons), 0..150m altitude, stamina bar.
 */
data class MountFlightState(
    val isSummoning: Boolean = false,
    val summonProgress: Float = 0f, // 0..1.5s cast
    val isMounted: Boolean = false,
    val isFlying: Boolean = false,
    val altitudeMeters: Float = 0f, // 0..150m
    val flightStamina: Float = 45f,
    val maxFlightStamina: Float = 45f,
    val isBoosting: Boolean = false
)

object PetMountSystem {
    const val SUMMON_CAST_SEC = 1.5f
    const val MAX_ALTITUDE = 150f

    fun maxActivePetSlots(playerLevel: Int): Int = if (playerLevel >= 30) 2 else 1

    fun activeLootRadius(ownedPets: List<OwnedPet>, catalog: GameCatalog): Float {
        val active = ownedPets.filter { it.active }
        if (active.isEmpty()) return 2.8f
        return active.maxOf { catalog.pets[it.petId]?.lootRadius ?: 6.5f }
    }

    fun feedPet(pet: OwnedPet, expGain: Int): OwnedPet {
        if (pet.level >= 20) return pet
        var lv = pet.level
        var xp = pet.exp + expGain
        while (lv < 20) {
            val need = lv * 120
            if (xp >= need) {
                xp -= need
                lv++
            } else break
        }
        return pet.copy(level = lv, exp = xp)
    }

    fun updateFlight(
        state: MountFlightState,
        dt: Float,
        mountDef: MountDefinition?,
        flightAllowed: Boolean,
        ascending: Boolean,
        descending: Boolean,
        boosting: Boolean
    ): MountFlightState {
        if (!state.isMounted || mountDef == null) {
            return state.copy(isFlying = false, altitudeMeters = 0f, isBoosting = false)
        }
        val maxStam = mountDef.flightStamina.coerceAtLeast(1f)
        if (!mountDef.canFly || !flightAllowed) {
            return state.copy(isFlying = false, altitudeMeters = 0f, maxFlightStamina = maxStam, isBoosting = false)
        }

        var alt = state.altitudeMeters
        var flying = state.isFlying
        var stam = state.flightStamina.coerceAtMost(maxStam)

        if (ascending && stam > 2f) {
            flying = true
            alt = (alt + 32f * dt).coerceAtMost(MAX_ALTITUDE)
        } else if (descending) {
            alt = (alt - 38f * dt).coerceAtLeast(0f)
            if (alt <= 0.5f) {
                alt = 0f
                flying = false
            }
        }

        if (flying) {
            val drain = if (boosting) 2.2f else 1.0f
            stam = (stam - drain * dt).coerceAtLeast(0f)
            if (stam <= 0f) {
                // Out of stamina: gentle glide descent
                alt = (alt - 26f * dt).coerceAtLeast(0f)
                if (alt <= 0.5f) {
                    alt = 0f
                    flying = false
                }
            }
        } else {
            stam = (stam + 6.5f * dt).coerceAtMost(maxStam)
        }

        return state.copy(
            isFlying = flying,
            altitudeMeters = alt,
            flightStamina = stam,
            maxFlightStamina = maxStam,
            isBoosting = flying && boosting && stam > 1f
        )
    }
}
