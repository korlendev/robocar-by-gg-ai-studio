package com.robocar.controller.domain.model

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

enum class ControlMode {
    SPLIT_PADS,
    SPLIT_STICKS
}

enum class FirmwareProtocolMode {
    LEGACY_RC_MAN,
    ROBOCAR_V2
}

enum class SpeedProfile(val label: String, val defaultCapPercent: Int) {
    PRECISION("Precision", 25),
    NORMAL("Normal", 50),
    SPORT("Sport", 100)
}

enum class DpadDirection {
    IDLE,
    FORWARD,
    BACKWARD,
    LEFT,
    RIGHT,
    FORWARD_LEFT,
    FORWARD_RIGHT,
    BACKWARD_LEFT,
    BACKWARD_RIGHT
}

data class BluetoothDeviceInfo(
    val id: String,
    val name: String,
    val address: String,
    val bonded: Boolean = true,
    val sppSupported: Boolean = true,
    val isDemo: Boolean = false
)

data class DriveVector(
    val x: Float = 0f,
    val y: Float = 0f
)

data class DifferentialCommand(
    val left: Int = 0,
    val right: Int = 0
)

enum class AppLanguage(val label: String) {
    VI("Tiếng Việt"),
    EN("English")
}

data class DriveSettings(
    val language: AppLanguage = AppLanguage.VI,
    val defaultControlMode: ControlMode = ControlMode.SPLIT_PADS,
    val firmwareProtocolMode: FirmwareProtocolMode = FirmwareProtocolMode.LEGACY_RC_MAN,
    val activeProfile: SpeedProfile = SpeedProfile.NORMAL,
    val activeGear: Int = 2,
    val speedPercent: Int = 50,
    val profileCaps: Map<SpeedProfile, Int> = mapOf(
        SpeedProfile.PRECISION to 25,
        SpeedProfile.NORMAL to 50,
        SpeedProfile.SPORT to 100
    ),
    val trimOffset: Int = 0,
    val selectedDeviceAddress: String? = null
)

enum class LogCategory {
    LINK,
    COMMAND,
    PROTOCOL,
    SAFETY,
    ERROR
}

data class LogEntry(
    val id: String,
    val timestampMs: Long,
    val category: LogCategory,
    val summary: String,
    val detail: String? = null
)

data class DiagnosticMetrics(
    val transportName: String = "MockTransport",
    val protocolLabel: String = "Shared Protocol Adapter",
    val firmwareLabel: String = "Awaiting handshake",
    val watchdogState: String = "STANDBY",
    val framesSent: Int = 0,
    val framesReceived: Int = 0,
    val protocolErrors: Int = 0,
    val lastAckAtMs: Long? = null
)
