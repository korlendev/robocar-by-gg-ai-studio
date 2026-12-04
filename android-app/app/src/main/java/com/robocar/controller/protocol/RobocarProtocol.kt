package com.robocar.controller.protocol

import com.robocar.controller.domain.model.DifferentialCommand

sealed interface OutboundIntent {
    data class Handshake(val protocolVersion: Int) : OutboundIntent
    data class Drive(val seq: Int, val command: DifferentialCommand) : OutboundIntent
    data class Ping(val seq: Int) : OutboundIntent
    data object VoltageRequest : OutboundIntent
    data object DistanceRequest : OutboundIntent
    data class ObstacleSafety(val enabled: Boolean) : OutboundIntent
    data class Horn(val enabled: Boolean) : OutboundIntent
    data object Stop : OutboundIntent
    data object AlertStop : OutboundIntent
    data object Disconnect : OutboundIntent
}

sealed interface InboundMessage {
    data class Ready(
        val deviceRole: String,
        val protocolVersion: Int,
        val capabilities: Set<String> = emptySet()
    ) : InboundMessage
    data class Ack(val seq: Int) : InboundMessage
    data class Pong(val seq: Int) : InboundMessage
    data class Voltage(val millivolts: Int, val filteredMillivolts: Int = millivolts) : InboundMessage
    data class Distance(val centimeters: Int?, val obstacleDetected: Boolean) : InboundMessage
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
 * Decoupled protocol contract (Draft v1).
 * This draft codec is retained only for isolated Mock Mode demonstrations.
 * Real Bluetooth hardware uses RobocarV2ProtocolCodec exclusively.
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
        is OutboundIntent.AlertStop -> "STOP,ALERT\n"
        is OutboundIntent.Ping -> "PING,${intent.seq.coerceAtLeast(1)}\n"
        is OutboundIntent.VoltageRequest -> "VOLTAGE\n"
        is OutboundIntent.DistanceRequest -> "DISTANCE\n"
        is OutboundIntent.ObstacleSafety -> "SAFETY,${if (intent.enabled) "ON" else "OFF"}\n"
        is OutboundIntent.Horn -> "HORN,${if (intent.enabled) "ON" else "OFF"}\n"
        is OutboundIntent.Disconnect -> "DISCONNECT\n"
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
