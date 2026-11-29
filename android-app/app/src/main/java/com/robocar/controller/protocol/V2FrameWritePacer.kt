package com.robocar.controller.protocol

/**
 * Applies the same quiet interval to every host-to-UNO protocol frame.
 * STOP and PING do not bypass this guard: SoftwareSerial cannot transmit and
 * receive simultaneously, so the UNO must finish ACK/PONG before the next frame.
 */
class V2FrameWritePacer(
    private val minimumIntervalMs: Long = DEFAULT_MINIMUM_INTERVAL_MS
) {
    init {
        require(minimumIntervalMs > 0L) { "minimumIntervalMs must be positive" }
    }

    private var lastSentAtMs: Long? = null

    fun delayBeforeNextWriteMs(nowMs: Long): Long {
        val previous = lastSentAtMs ?: return 0L
        return (minimumIntervalMs - (nowMs - previous)).coerceAtLeast(0L)
    }

    fun markSent(nowMs: Long) {
        lastSentAtMs = nowMs
    }

    fun reset() {
        lastSentAtMs = null
    }

    companion object {
        const val DEFAULT_MINIMUM_INTERVAL_MS = 100L
    }
}
