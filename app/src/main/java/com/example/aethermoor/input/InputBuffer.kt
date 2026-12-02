package com.example.aethermoor.input

/**
 * GDD 6.1 Responsive Mobile Controls & 150ms Input Buffer.
 * Guarantees snappy manual combat without auto-battle.
 */
sealed class BufferedAction {
    data object BasicAttack : BufferedAction()
    data class CastSkill(val slotIndex: Int) : BufferedAction()
    data object Dodge : BufferedAction()
}

class InputBuffer(private val bufferWindowMs: Long = 150L) {
    private var pendingAction: BufferedAction? = null
    private var queuedAtMs: Long = 0L

    fun queue(action: BufferedAction, nowMs: Long = System.currentTimeMillis()) {
        pendingAction = action
        queuedAtMs = nowMs
    }

    fun consumeIfValid(nowMs: Long = System.currentTimeMillis()): BufferedAction? {
        val act = pendingAction ?: return null
        pendingAction = null
        return if (nowMs - queuedAtMs <= bufferWindowMs) act else null
    }

    fun peekValid(nowMs: Long = System.currentTimeMillis()): Boolean {
        return pendingAction != null && (nowMs - queuedAtMs <= bufferWindowMs)
    }

    fun clear() {
        pendingAction = null
    }
}

data class ControlInputState(
    var joyX: Float = 0f,
    var joyY: Float = 0f,
    var ascending: Boolean = false,
    var descending: Boolean = false,
    var boosting: Boolean = false
)
