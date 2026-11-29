package com.robocar.controller.protocol

import com.robocar.controller.domain.model.DifferentialCommand

sealed interface OutboundIntent {
    data class Handshake(val protocolVersion: Int) : OutboundIntent
    data class Drive(val seq: Int, val command: DifferentialCommand) : OutboundIntent
    data class Ping(val seq: Int) : OutboundIntent
    data object Stop : OutboundIntent
}

sealed interface InboundMessage {
    data class Ready(val deviceRole: String, val protocolVersion: Int) : InboundMessage
    data class Ack(val seq: Int) : InboundMessage
    data class Pong(val seq: Int) : InboundMessage
    data class Status(
        val firmwareVersion: String,
        val left: Int,
        val right: Int,
        val watchdogOk: Boolean
    ) : InboundMessage
    data class Error(val code: String) : InboundMessage
    data class Unknown(val raw: String) : InboundMessage
}

/**
 * Read-only reference specification for the existing legacy Arduino UNO firmware
 * (`legacy_firmware_as_provided.ino`).
 *
 * - Transport: HC-05 Bluetooth Classic SPP over `SoftwareSerial HC05(4, 3)` at 9600 baud.
 * - Commands: single-byte ASCII characters `F`, `B`, `L`, `R`, `I`, `G`, `J`, `H`, `S`.
 * - Speed: fixed at `PWM = 150` (`analogWrite(ENA/ENB, 150)`); no speed command exists.
 * - Compatibility: [SharedDraftProtocolCodec] is a NEW Draft v1 protocol and is
 *   **NOT compatible** with the legacy `.ino` firmware. No real hardware command
 *   transmission is performed during P4 Mock Mode.
 */
object LegacyFirmwareReference {
    const val UART_BAUD_RATE = 9600
    const val FIXED_PWM_DUTY = 150
    const val IS_COMPATIBLE_WITH_SHARED_DRAFT_V1 = false
    val LEGACY_COMMAND_CHARS = listOf("F", "B", "L", "R", "I", "G", "J", "H", "S")
    const val SUMMARY =
        "Legacy .ino uses F/B/L/R/I/G/J/H/S at 9600 baud with fixed PWM 150 (not compatible with Draft v1)."
}

/**
 * Decoupled protocol contract (Draft v1).
 * Note: This draft protocol (`HELLO`/`CMD`/`PING`/`STOP`) is NOT compatible with the
 * legacy `.ino` firmware (`F/B/L/R/I/G/J/H/S`, fixed PWM 150). Keep preserved as a draft
 * during P4 Mock Mode until P5/P6 firmware synchronization.
 */
interface ProtocolCodec {
    val label: String
    val protocolVersion: Int
    fun encode(intent: OutboundIntent): String
    fun decodeLine(rawLine: String): InboundMessage
}

class SharedDraftProtocolCodec : ProtocolCodec {
    override val label: String = "Shared Protocol Adapter (Draft v1 — Not Legacy Compatible)"
    override val protocolVersion: Int = 1

    override fun encode(intent: OutboundIntent): String = when (intent) {
        is OutboundIntent.Handshake -> "HELLO,${intent.protocolVersion}\n"
        is OutboundIntent.Stop -> "STOP\n"
        is OutboundIntent.Ping -> "PING,${intent.seq.coerceAtLeast(1)}\n"
        is OutboundIntent.Drive -> {
            val left = intent.command.left.coerceIn(-255, 255)
            val right = intent.command.right.coerceIn(-255, 255)
            "CMD,${intent.seq.coerceAtLeast(1)},$left,$right\n"
        }
    }

    override fun decodeLine(rawLine: String): InboundMessage {
        val trimmed = rawLine.replace("\r", "").trim()
        if (trimmed.isEmpty()) return InboundMessage.Unknown(rawLine)
        if (trimmed.length > 48) return InboundMessage.Error("FRAME_TOO_LONG")

        val parts = trimmed.split(',')
        return when (parts[0]) {
            "READY" -> {
                val version = parts.getOrNull(2)?.toIntOrNull()
                if (parts.size != 3 || version == null || version < 1) {
                    InboundMessage.Error("MALFORMED_READY")
                } else {
                    InboundMessage.Ready(parts[1].ifBlank { "ROBOCAR" }, version)
                }
            }
            "ACK" -> {
                val seq = parts.getOrNull(1)?.toIntOrNull()
                if (parts.size != 2 || seq == null || seq < 1) {
                    InboundMessage.Error("MALFORMED_ACK")
                } else {
                    InboundMessage.Ack(seq)
                }
            }
            "PONG" -> {
                val seq = parts.getOrNull(1)?.toIntOrNull()
                if (parts.size != 2 || seq == null || seq < 1) {
                    InboundMessage.Error("MALFORMED_PONG")
                } else {
                    InboundMessage.Pong(seq)
                }
            }
            "STAT" -> {
                val left = parts.getOrNull(2)?.toIntOrNull()
                val right = parts.getOrNull(3)?.toIntOrNull()
                if (parts.size != 5 || left == null || right == null ||
                    left !in -255..255 || right !in -255..255
                ) {
                    InboundMessage.Error("MALFORMED_STAT")
                } else {
                    InboundMessage.Status(
                        firmwareVersion = parts[1],
                        left = left,
                        right = right,
                        watchdogOk = parts[4] == "OK" || parts[4] == "1"
                    )
                }
            }
            "ERR" -> InboundMessage.Error(parts.getOrNull(1) ?: "UNKNOWN_ERROR")
            else -> InboundMessage.Unknown(trimmed)
        }
    }
}
