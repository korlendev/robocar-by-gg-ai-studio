package com.robocar.controller.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.robocar.controller.bluetooth.BluetoothTransport
import com.robocar.controller.bluetooth.TransportEvent
import com.robocar.controller.domain.drive.DriveMixer
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.BluetoothDeviceInfo
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.domain.model.DiagnosticMetrics
import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.domain.model.DpadDirection
import com.robocar.controller.domain.model.DriveSettings
import com.robocar.controller.domain.model.DriveVector
import com.robocar.controller.domain.model.LogCategory
import com.robocar.controller.domain.model.LogEntry
import com.robocar.controller.domain.model.SpeedProfile
import com.robocar.controller.protocol.InboundMessage
import com.robocar.controller.protocol.OutboundIntent
import com.robocar.controller.protocol.ProtocolCodec
import com.robocar.controller.protocol.SharedDraftProtocolCodec
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RobocarUiState(
    val isMockMode: Boolean = true,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedDevice: BluetoothDeviceInfo? = null,
    val pairedDevices: List<BluetoothDeviceInfo> = emptyList(),
    val controlMode: ControlMode = ControlMode.SPLIT_PADS,
    val activeDirection: DpadDirection = DpadDirection.IDLE,
    val driveVector: DriveVector = DriveVector(),
    val command: DifferentialCommand = DifferentialCommand(0, 0),
    val settings: DriveSettings = DriveSettings(),
    val diagnostics: DiagnosticMetrics = DiagnosticMetrics(),
    val logs: List<LogEntry> = emptyList(),
    val isEmergencyStopped: Boolean = false,
    val activeMotorTest: String? = null
)

class RobocarViewModel(
    private val transport: BluetoothTransport,
    private val codec: ProtocolCodec = SharedDraftProtocolCodec()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RobocarUiState(
            isMockMode = transport.isMock,
            diagnostics = DiagnosticMetrics(
                transportName = transport.transportName,
                protocolLabel = codec.label
            )
        )
    )
    val uiState: StateFlow<RobocarUiState> = _uiState.asStateFlow()

    private var sequence = 0
    private var motorTestJob: Job? = null
    private var lastLoggedCommand = DifferentialCommand(0, 0)

    init {
        appendLog(
            LogCategory.SAFETY,
            if (transport.isMock) "MOCK MODE initialized in STOP state" else "Controller initialized in STOP state",
            if (transport.isMock) {
                "Simulated transport active — no real HC-05 hardware or Bluetooth permission used."
            } else {
                "Select a paired HC-05 device to connect."
            }
        )
        refreshPairedDevices()
        observeTransport()
    }

    fun refreshPairedDevices() {
        viewModelScope.launch {
            val devices = transport.getPairedDevices()
            _uiState.update { it.copy(pairedDevices = devices) }
        }
    }

    private fun observeTransport() {
        viewModelScope.launch {
            transport.events.collect { event ->
                when (event) {
                    is TransportEvent.StateChanged -> handleStateChange(event)
                    is TransportEvent.LineReceived -> handleInboundLine(event.line)
                    is TransportEvent.Error -> appendLog(
                        LogCategory.ERROR,
                        "Bluetooth transport error",
                        event.message
                    )
                }
            }
        }
    }

    private fun handleStateChange(event: TransportEvent.StateChanged) {
        when (event.state) {
            ConnectionState.CONNECTED -> {
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.CONNECTED,
                        connectedDevice = event.device,
                        activeDirection = DpadDirection.IDLE,
                        driveVector = DriveVector(0f, 0f),
                        command = DifferentialCommand(0, 0),
                        isEmergencyStopped = false,
                        diagnostics = it.diagnostics.copy(
                            watchdogState = if (transport.isMock) "SIMULATED" else "ARMED",
                            firmwareLabel = if (transport.isMock) "Simulated Demo Target" else "Negotiating..."
                        )
                    )
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) {
                        "Simulated demo link active: ${event.device?.name ?: "DEMO"}"
                    } else {
                        "Connected to ${event.device?.name ?: "HC-05"}"
                    },
                    event.reason
                )
                sendFrame(codec.encode(OutboundIntent.Handshake(codec.protocolVersion)))
            }
            ConnectionState.CONNECTING -> {
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.CONNECTING,
                        connectedDevice = event.device
                    )
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) {
                        "Starting simulated link: ${event.device?.name}"
                    } else {
                        "Connecting to ${event.device?.name}"
                    },
                    event.reason
                )
            }
            ConnectionState.DISCONNECTED, ConnectionState.ERROR -> {
                motorTestJob?.cancel()
                _uiState.update {
                    it.copy(
                        connectionState = event.state,
                        connectedDevice = null,
                        activeDirection = DpadDirection.IDLE,
                        driveVector = DriveVector(0f, 0f),
                        command = DifferentialCommand(0, 0),
                        activeMotorTest = null,
                        diagnostics = it.diagnostics.copy(
                            watchdogState = "STANDBY",
                            firmwareLabel = if (transport.isMock) "Mock Standby" else "Awaiting handshake"
                        )
                    )
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) "Simulated demo link stopped" else "Bluetooth disconnected",
                    event.reason
                )
            }
        }
    }

    private fun handleInboundLine(line: String) {
        _uiState.update {
            it.copy(
                diagnostics = it.diagnostics.copy(
                    framesReceived = it.diagnostics.framesReceived + 1
                )
            )
        }
        when (val msg = codec.decodeLine(line)) {
            is InboundMessage.Ready -> {
                _uiState.update {
                    it.copy(
                        diagnostics = it.diagnostics.copy(
                            firmwareLabel = "${msg.deviceRole} · Proto v${msg.protocolVersion}",
                            watchdogState = "ARMED",
                            lastAckAtMs = System.currentTimeMillis()
                        )
                    )
                }
                appendLog(LogCategory.PROTOCOL, "Handshake ready (${msg.deviceRole})")
            }
            is InboundMessage.Ack, is InboundMessage.Pong -> {
                _uiState.update {
                    it.copy(
                        diagnostics = it.diagnostics.copy(
                            lastAckAtMs = System.currentTimeMillis(),
                            watchdogState = "ARMED"
                        )
                    )
                }
            }
            is InboundMessage.Status -> {
                _uiState.update {
                    it.copy(
                        diagnostics = it.diagnostics.copy(
                            firmwareLabel = msg.firmwareVersion,
                            watchdogState = if (msg.watchdogOk) "ARMED" else "TRIPPED"
                        )
                    )
                }
            }
            is InboundMessage.Error -> {
                _uiState.update {
                    it.copy(
                        diagnostics = it.diagnostics.copy(
                            protocolErrors = it.diagnostics.protocolErrors + 1
                        )
                    )
                }
                appendLog(LogCategory.ERROR, "Protocol error (${msg.code})", line.trim())
            }
            is InboundMessage.Unknown -> Unit
        }
    }

    fun selectControlMode(mode: ControlMode) {
        _uiState.update { it.copy(controlMode = mode) }
    }

    fun setThrottleAxis(throttleY: Float) {
        val currentVector = _uiState.value.driveVector
        dispatchDrive(DriveVector(x = currentVector.x, y = throttleY.coerceIn(-1f, 1f)), DpadDirection.IDLE)
    }

    fun setSteeringAxis(steeringX: Float) {
        val currentVector = _uiState.value.driveVector
        dispatchDrive(DriveVector(x = steeringX.coerceIn(-1f, 1f), y = currentVector.y), DpadDirection.IDLE)
    }

    fun setDpadDirection(direction: DpadDirection) {
        dispatchDrive(DriveMixer.directionToVector(direction), direction)
    }

    fun setJoystickVector(vector: DriveVector) {
        dispatchDrive(vector, DpadDirection.IDLE)
    }

    private fun dispatchDrive(vector: DriveVector, direction: DpadDirection) {
        val current = _uiState.value
        val cmd = DriveMixer.mix(
            rawVector = vector,
            speedPercent = current.settings.speedPercent,
            profileCapPercent = 100,
            trimOffset = current.settings.trimOffset
        )

        _uiState.update {
            it.copy(
                activeDirection = direction,
                driveVector = vector,
                command = cmd,
                isEmergencyStopped = false
            )
        }

        if (current.connectionState == ConnectionState.CONNECTED) {
            val seq = nextSeq()
            val frame = codec.encode(OutboundIntent.Drive(seq, cmd))
            sendFrame(frame)
            if (cmd != lastLoggedCommand && (cmd.left != 0 || cmd.right != 0)) {
                lastLoggedCommand = cmd
                appendLog(
                    LogCategory.COMMAND,
                    if (transport.isMock) "[MOCK] Simulated Drive L:${cmd.left} R:${cmd.right}" else "Drive L:${cmd.left} R:${cmd.right}",
                    frame.trim()
                )
            }
        } else if (transport.isMock && cmd != lastLoggedCommand) {
            lastLoggedCommand = cmd
            if (cmd.left != 0 || cmd.right != 0) {
                appendLog(
                    LogCategory.COMMAND,
                    "[MOCK] Local preview L:${cmd.left} R:${cmd.right}",
                    "Preview only — no real hardware transmission"
                )
            }
        }
    }

    fun triggerEmergencyStop() {
        motorTestJob?.cancel()
        lastLoggedCommand = DifferentialCommand(0, 0)
        _uiState.update {
            it.copy(
                activeDirection = DpadDirection.IDLE,
                driveVector = DriveVector(0f, 0f),
                command = DifferentialCommand(0, 0),
                isEmergencyStopped = true,
                activeMotorTest = null
            )
        }
        appendLog(
            LogCategory.SAFETY,
            if (transport.isMock) "[MOCK] Emergency STOP latched" else "Emergency STOP triggered",
            if (transport.isMock) "L:0 R:0 enforced locally (no real hardware output)" else "L:0 R:0 enforced"
        )
        if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
            sendFrame(codec.encode(OutboundIntent.Stop))
        }
    }

    fun connect(deviceAddress: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(settings = it.settings.copy(selectedDeviceAddress = deviceAddress))
            }
            runCatching { transport.connect(deviceAddress) }
                .onFailure { err ->
                    appendLog(LogCategory.ERROR, "Connection failed", err.message)
                }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            triggerEmergencyStop()
            transport.disconnect(
                if (transport.isMock) "Mock simulation stopped by operator" else "Disconnected by operator"
            )
        }
    }

    fun sendHeartbeat() {
        if (_uiState.value.connectionState != ConnectionState.CONNECTED) return
        val seq = nextSeq()
        appendLog(LogCategory.PROTOCOL, "Sent heartbeat PING #$seq")
        sendFrame(codec.encode(OutboundIntent.Ping(seq)))
    }

    fun runMotorGroupTest(group: String) {
        if (_uiState.value.connectionState != ConnectionState.CONNECTED) return
        motorTestJob?.cancel()
        motorTestJob = viewModelScope.launch {
            val cmd = if (group == "left") {
                DifferentialCommand(left = 75, right = 0)
            } else {
                DifferentialCommand(left = 0, right = 75)
            }
            _uiState.update {
                it.copy(activeMotorTest = group, command = cmd, isEmergencyStopped = false)
            }
            val seq = nextSeq()
            sendFrame(codec.encode(OutboundIntent.Drive(seq, cmd)))
            appendLog(LogCategory.SAFETY, "Bench test pulse: $group group", "L:${cmd.left} R:${cmd.right}")
            delay(450)
            _uiState.update {
                it.copy(activeMotorTest = null, command = DifferentialCommand(0, 0))
            }
            sendFrame(codec.encode(OutboundIntent.Stop))
        }
    }

    fun updateSpeedPercent(percent: Int) {
        val clamped = percent.coerceIn(10, 100)
        val gear = when {
            clamped <= 37 -> 1
            clamped <= 62 -> 2
            clamped <= 87 -> 3
            else -> 4
        }
        val profile = when (gear) {
            1 -> SpeedProfile.PRECISION
            2 -> SpeedProfile.NORMAL
            else -> SpeedProfile.SPORT
        }
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    speedPercent = clamped,
                    activeGear = gear,
                    activeProfile = profile
                )
            )
        }
        val vec = _uiState.value.driveVector
        if (vec.x != 0f || vec.y != 0f) {
            dispatchDrive(vec, _uiState.value.activeDirection)
        }
    }

    fun selectGear(gear: Int) {
        val clampedGear = gear.coerceIn(1, 4)
        val caps = _uiState.value.settings.profileCaps
        val targetSpeed = when (clampedGear) {
            1 -> caps[SpeedProfile.PRECISION] ?: 25
            2 -> caps[SpeedProfile.NORMAL] ?: 50
            3 -> 75
            else -> caps[SpeedProfile.SPORT] ?: 100
        }
        val profile = when (clampedGear) {
            1 -> SpeedProfile.PRECISION
            2 -> SpeedProfile.NORMAL
            else -> SpeedProfile.SPORT
        }
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    activeGear = clampedGear,
                    activeProfile = profile,
                    speedPercent = targetSpeed
                )
            )
        }
        appendLog(
            LogCategory.COMMAND,
            "Gear $clampedGear selected ($targetSpeed%)",
            if (transport.isMock) "Simulated speed cap updated (legacy .ino fixed at PWM 150)" else null
        )
        val vec = _uiState.value.driveVector
        if (vec.x != 0f || vec.y != 0f) {
            dispatchDrive(vec, _uiState.value.activeDirection)
        }
    }

    fun shiftUp() = selectGear(_uiState.value.settings.activeGear + 1)

    fun shiftDown() = selectGear(_uiState.value.settings.activeGear - 1)

    fun selectProfile(profile: SpeedProfile) {
        val targetGear = when (profile) {
            SpeedProfile.PRECISION -> 1
            SpeedProfile.NORMAL -> 2
            SpeedProfile.SPORT -> 4
        }
        val targetSpeed = _uiState.value.settings.profileCaps[profile] ?: profile.defaultCapPercent
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    activeProfile = profile,
                    activeGear = targetGear,
                    speedPercent = targetSpeed
                )
            )
        }
        val vec = _uiState.value.driveVector
        if (vec.x != 0f || vec.y != 0f) {
            dispatchDrive(vec, _uiState.value.activeDirection)
        }
    }

    fun updateProfileCap(profile: SpeedProfile, cap: Int) {
        _uiState.update {
            val updatedCaps = it.settings.profileCaps.toMutableMap().apply {
                this[profile] = cap.coerceIn(20, 100)
            }
            it.copy(settings = it.settings.copy(profileCaps = updatedCaps))
        }
    }

    fun updateTrimOffset(offset: Int) {
        _uiState.update {
            it.copy(settings = it.settings.copy(trimOffset = offset.coerceIn(-30, 30)))
        }
    }

    fun updateLanguage(language: AppLanguage) {
        _uiState.update {
            it.copy(settings = it.settings.copy(language = language))
        }
    }

    fun updateDefaultControlMode(mode: ControlMode) {
        _uiState.update {
            it.copy(
                controlMode = mode,
                settings = it.settings.copy(defaultControlMode = mode)
            )
        }
    }

    fun resetSettings() {
        val defaults = DriveSettings()
        _uiState.update {
            it.copy(controlMode = defaults.defaultControlMode, settings = defaults)
        }
        appendLog(LogCategory.SAFETY, "Preferences reset to defaults")
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    private fun nextSeq(): Int {
        sequence = (sequence % 65535) + 1
        return sequence
    }

    private fun sendFrame(frame: String) {
        viewModelScope.launch {
            runCatching { transport.send(frame) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            diagnostics = it.diagnostics.copy(
                                framesSent = it.diagnostics.framesSent + 1
                            )
                        )
                    }
                }
                .onFailure { err ->
                    appendLog(LogCategory.ERROR, "Write failed", err.message)
                }
        }
    }

    private fun appendLog(category: LogCategory, summary: String, detail: String? = null) {
        val entry = LogEntry(
            id = UUID.randomUUID().toString(),
            timestampMs = System.currentTimeMillis(),
            category = category,
            summary = summary,
            detail = detail
        )
        _uiState.update {
            it.copy(logs = (listOf(entry) + it.logs).take(120))
        }
    }

    override fun onCleared() {
        transport.close()
        super.onCleared()
    }

    class Factory(
        private val transport: BluetoothTransport
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RobocarViewModel(transport) as T
        }
    }
}
