package com.robocar.controller.protocol

/**
 * Distinguishes a dropped/corrupted UART line from a protocol/session failure.
 * Serial corruption is recoverable at the link layer, but the vehicle must STOP.
 */
object P6ProtocolErrorPolicy {
    fun isRecoverableSerialCorruption(code: String): Boolean =
        code.startsWith("INVALID_CHARACTER_0x")
}
