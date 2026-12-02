package com.robocar.controller.protocol

/**
 * Keeps a conservative half-duplex UART recovery interval between host frames
 * while reducing the previous 100 ms control dead time. At 9600 baud, the
 * 70 ms interval leaves margin for a CMD frame and its ACK/PONG response.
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
        const val DEFAULT_MINIMUM_INTERVAL_MS = 70L
    }
}
