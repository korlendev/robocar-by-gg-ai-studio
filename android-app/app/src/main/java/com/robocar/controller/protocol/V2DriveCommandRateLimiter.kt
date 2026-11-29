package com.robocar.controller.protocol

import com.robocar.controller.domain.model.DifferentialCommand

/**
 * Bounds ROBOCAR v2 joystick traffic to 10 Hz, leaving enough time for the
 * Arduino UNO SoftwareSerial link to return ACK frames at 9600 baud.
 * Zero-output commands bypass pacing so release-to-stop is immediate.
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
        const val DEFAULT_MINIMUM_INTERVAL_MS = 100L
    }
}
