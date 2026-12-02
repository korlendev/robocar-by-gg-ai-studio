package com.robocar.controller.protocol

import com.robocar.controller.domain.model.DifferentialCommand

/**
 * Bounds drive samples to the same ~14 Hz ceiling as the shared half-duplex
 * writer. The production ViewModel uses its conflated latest-command writer.
 * Zero-output updates bypass this input-sampling limiter. The shared P6 writer
 * still enforces a 100 ms wire gap for all frames so UNO SoftwareSerial can
 * finish ACK/PONG transmission before receiving the next host frame.
 */
class V2DriveCommandRateLimiter(
    private val minimumIntervalMs: Long = DEFAULT_MINIMUM_INTERVAL_MS
) {
    init {
        require(minimumIntervalMs > 0L) { "minimumIntervalMs must be positive" }
    }

    private var lastSentAtMs: Long? = null
    private var lastSentCommand: DifferentialCommand? = null

    fun shouldSend(command: DifferentialCommand, nowMs: Long): Boolean {
        if (command == lastSentCommand) return false

        val isZeroOutput = command.left == 0 && command.right == 0
        val previousSentAt = lastSentAtMs
        if (!isZeroOutput && previousSentAt != null &&
            nowMs - previousSentAt < minimumIntervalMs
        ) {
            return false
        }

        lastSentAtMs = nowMs
        lastSentCommand = command
        return true
    }

    fun reset() {
        lastSentAtMs = null
        lastSentCommand = null
    }

    companion object {
        const val DEFAULT_MINIMUM_INTERVAL_MS = 70L
    }
}
