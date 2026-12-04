package com.robocar.controller.protocol

import com.robocar.controller.domain.model.DifferentialCommand

/**
 * ROBOCAR v2 text protocol. Host frames are lower-case and prefixed with
 * "rb2," so the immutable RC Man sketch ignores them instead of matching
 * its uppercase one-byte movement commands.
 */
class RobocarV2ProtocolCodec {
    val protocolVersion: Int = 2
    val label: String = "ROBOCAR Protocol v2"

    fun encode(intent: OutboundIntent): String = when (intent) {
        is OutboundIntent.Handshake -> "rb2,hello,${intent.protocolVersion.coerceAtLeast(1)}\n"
        is OutboundIntent.Drive -> {
            val left = intent.command.left.coerceIn(-255, 255)
            val right = intent.command.right.coerceIn(-255, 255)
            "rb2,cmd,${intent.seq.coerceIn(1, 65535)},$left,$right\n"
        }
        is OutboundIntent.Ping -> "rb2,ping,${intent.seq.coerceIn(1, 65535)}\n"
        is OutboundIntent.VoltageRequest -> "rb2,voltage\n"
        is OutboundIntent.DistanceRequest -> "rb2,distance\n"
        is OutboundIntent.ObstacleSafety -> "rb2,safety,${if (intent.enabled) "on" else "off"}\n"
        is OutboundIntent.Horn -> "rb2,horn,${if (intent.enabled) "on" else "off"}\n"
        is OutboundIntent.Stop -> "rb2,stop\n"
        is OutboundIntent.AlertStop -> "rb2,stop,alert\n"
        is OutboundIntent.Disconnect -> "rb2,bye\n"
    }

    fun decodeLine(rawLine: String): InboundMessage {
        val line = rawLine.replace("\r", "").trim()
        if (line.isEmpty()) return InboundMessage.Unknown(rawLine)
        if (line.length > 79) return InboundMessage.Error("FRAME_TOO_LONG")

        val parts = line.split(',')
        if (parts.firstOrNull() != "rb2") return InboundMessage.Unknown(line)
        if (parts.size < 2) return InboundMessage.Error("MALFORMED_FRAME")

        return when (parts[1]) {
            "ready" -> {
                val version = parts.getOrNull(3)?.toIntOrNull()
                if (parts.size !in 4..5 || version != protocolVersion) {
                    InboundMessage.Error("INCOMPATIBLE_FIRMWARE")
                } else {
                    val capabilities = parts.drop(4)
                        .flatMap { it.split('+') }
                        .map { it.trim().lowercase() }
                        .filter { it.matches(Regex("[a-z0-9_-]+")) }
                        .toSet()
                    InboundMessage.Ready(
                        parts[2].ifBlank { "ROBOCAR-UNO" },
                        version,
                        capabilities
                    )
                }
            }
            "ack" -> {
                val seq = parts.getOrNull(2)?.toIntOrNull()
                if (parts.size != 3 || seq == null || seq !in 0..65535) {
                    InboundMessage.Error("MALFORMED_ACK")
                } else {
                    InboundMessage.Ack(seq)
                }
            }
            "pong" -> {
                val seq = parts.getOrNull(2)?.toIntOrNull()
                if (parts.size != 3 || seq == null || seq !in 1..65535) {
                    InboundMessage.Error("MALFORMED_PONG")
                } else {
                    InboundMessage.Pong(seq)
                }
            }
            "voltage" -> {
                val millivolts = parts.getOrNull(2)?.toIntOrNull()
                val filteredMillivolts = if (parts.size == 4) parts[3].toIntOrNull() else millivolts
                if (parts.size !in 3..4 ||
                    millivolts == null || millivolts !in 0..20_000 ||
                    filteredMillivolts == null || filteredMillivolts !in 0..20_000
                ) {
                    InboundMessage.Error("MALFORMED_VOLTAGE")
                } else {
                    InboundMessage.Voltage(millivolts, filteredMillivolts)
                }
            }
            "distance" -> {
                val rawCentimeters = parts.getOrNull(2)?.toIntOrNull()
                val blocked = parts.getOrNull(3)
                if (parts.size != 4 || rawCentimeters == null ||
                    rawCentimeters !in 0..400 || (blocked != "0" && blocked != "1")
                ) {
                    InboundMessage.Error("MALFORMED_DISTANCE")
                } else {
                    InboundMessage.Distance(
                        centimeters = rawCentimeters.takeIf { it >= 2 },
                        obstacleDetected = blocked == "1"
                    )
                }
            }
            "status" -> {
                val left = parts.getOrNull(3)?.toIntOrNull()
                val right = parts.getOrNull(4)?.toIntOrNull()
                val watchdog = parts.getOrNull(5)
                if (parts.size != 6 || left == null || right == null ||
                    left !in -255..255 || right !in -255..255 ||
                    watchdog != "ok" && watchdog != "tripped"
                ) {
                    InboundMessage.Error("MALFORMED_STATUS")
                } else {
                    InboundMessage.Status(
                        firmwareVersion = parts[2],
                        left = left,
                        right = right,
                        watchdogOk = watchdog == "ok"
                    )
                }
            }
            "err" -> {
                if (parts.size != 3 || parts[2].isBlank()) {
                    InboundMessage.Error("MALFORMED_ERROR")
                } else {
                    InboundMessage.Error(parts[2])
                }
            }
            else -> InboundMessage.Unknown(line)
        }
    }
}
