package com.example.aethermoor.core

sealed class GameEvent {
    data class MobKilled(val mobId: String, val isBoss: Boolean, val isElite: Boolean) : GameEvent()
    data class ItemObtained(val itemId: String, val qty: Int) : GameEvent()
    data class NpcTalked(val npcId: String) : GameEvent()
    data class PointReached(val pointId: String) : GameEvent()
    data class ItemCrafted(val itemId: String, val quality: String) : GameEvent()
    data class FishCaught(val itemId: String) : GameEvent()
    data class OreMined(val itemId: String) : GameEvent()
    data class LevelUp(val newLevel: Int) : GameEvent()
    data class ToastMessage(val textTr: String, val textEn: String) : GameEvent()
}

class EventBus {
    private val listeners = mutableListOf<(GameEvent) -> Unit>()

    fun subscribe(listener: (GameEvent) -> Unit) {
        listeners.add(listener)
    }

    fun emit(event: GameEvent) {
        for (i in listeners.indices) {
            listeners[i](event)
        }
    }

    fun clear() = listeners.clear()
}

class ObjectPool<T>(
    private val maxSize: Int,
    private val factory: () -> T,
    private val reset: (T) -> Unit
) {
    private val pool = ArrayDeque<T>(maxSize)

    fun obtain(): T {
        return if (pool.isNotEmpty()) pool.removeFirst() else factory()
    }

    fun recycle(item: T) {
        reset(item)
        if (pool.size < maxSize) {
            pool.addLast(item)
        }
    }
}
