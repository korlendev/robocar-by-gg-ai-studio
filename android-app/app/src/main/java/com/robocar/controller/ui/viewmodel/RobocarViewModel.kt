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
import com.robocar.controller.domain.model.FirmwareProtocolMode
import com.robocar.controller.domain.model.LogCategory
import com.robocar.controller.domain.model.LogEntry
import com.robocar.controller.domain.model.SpeedProfile
import com.robocar.controller.protocol.InboundMessage
import com.robocar.controller.protocol.LegacyFirmwareCommandAdapter
import com.robocar.controller.protocol.RobocarV2ProtocolCodec
import com.robocar.controller.protocol.OutboundIntent
import com.robocar.controller.protocol.ProtocolCodec
import com.robocar.controller.protocol.SharedDraftProtocolCodec
import com.robocar.controller.protocol.V2DriveCommandRateLimiter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val activeMotorTest: String? = null,
    val isProtocolReady: Boolean = false
) {
    val isRobocarV2Mode: Boolean
        get() = !isMockMode && settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2
    val isLegacyLiveMode: Boolean
        get() = !isMockMode && settings.firmwareProtocolMode == FirmwareProtocolMode.LEGACY_RC_MAN
}

class RobocarViewModel(
    private val transport: BluetoothTransport,
    private val codec: ProtocolCodec = SharedDraftProtocolCodec()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RobocarUiState(
            isMockMode = transport.isMock,
            diagnostics = DiagnosticMetrics(
                transportName = transport.transportName,
                protocolLabel = if (transport.isMock) codec.label else LegacyFirmwareCommandAdapter.LABEL
            )
        )
    )
    val uiState: StateFlow<RobocarUiState> = _uiState.asStateFlow()

    private var sequence = 0
    private var motorTestJob: Job? = null
    private var lastLoggedCommand = DifferentialCommand(0, 0)
    private val transportWriteMutex = Mutex()
    private var lastLegacyCommandRequested: Char? = null
    private var legacyCommandRequestId = 0L
    private val v2Codec = RobocarV2ProtocolCodec()
    private val v2DriveRateLimiter = V2DriveCommandRateLimiter()
    private var heartbeatJob: Job? = null
    private var negotiationTimeoutJob: Job? = null
    private var lastV2ResponseAtMs: Long = 0L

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
                v2DriveRateLimiter.reset()
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.CONNECTED,
                        connectedDevice = event.device,
                        activeDirection = DpadDirection.IDLE,
                        driveVector = DriveVector(0f, 0f),
                        command = DifferentialCommand(0, 0),
                        isEmergencyStopped = false,
                        diagnostics = it.diagnostics.copy(
                            watchdogState = when {
                                transport.isMock -> "SIMULATED"
                                _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2 -> "NEGOTIATING"
                                else -> "NOT SUPPORTED"
                            },
                            firmwareLabel = when {
                                transport.isMock -> "Simulated Demo Target"
                                _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2 -> "ROBOCAR v2 · negotiating"
                                else -> "Legacy RC Man · PWM 150"
                            }
                        )
                    )
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) "Simulated demo link active: ${event.device?.name ?: "DEMO"}"
                    else if (_uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2) "Bluetooth link established · negotiating ROBOCAR v2"
                    else "HC-05 connected · legacy command mode",
                    if (transport.isMock) event.reason
                    else if (_uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2) "SPP connected. Waiting for version-2 READY before drive frames are enabled."
                    else "SPP 9600 baud. No motion command on connect; initial S only. Legacy PWM fixed at 150."
                )
                when {
                    transport.isMock -> sendFrame(codec.encode(OutboundIntent.Handshake(codec.protocolVersion)))
                    _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2 -> {
                        heartbeatJob?.cancel()
                        negotiationTimeoutJob?.cancel()
                        _uiState.update { it.copy(isProtocolReady = false) }
                        sendFrame(v2Codec.encode(OutboundIntent.Handshake(v2Codec.protocolVersion)))
                        startV2NegotiationTimeout()
                        appendLog(LogCategory.PROTOCOL, "ROBOCAR v2 handshake sent", "Waiting for READY v2 before drive frames are enabled.")
                    }
                    else -> {
                        lastLegacyCommandRequested = null
                        sendLegacyCommand('S', force = true)
                    }
                }
            }
            ConnectionState.CONNECTING -> {
                v2DriveRateLimiter.reset()
                lastLegacyCommandRequested = null
                heartbeatJob?.cancel()
                negotiationTimeoutJob?.cancel()
                _uiState.update { it.copy(isProtocolReady = false) }
                _uiState.update {
                    it.copy(connectionState = ConnectionState.CONNECTING, connectedDevice = event.device)
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) "Starting simulated link: ${event.device?.name}"
                    else "Connecting to ${event.device?.name}",
                    event.reason
                )
            }
            ConnectionState.DISCONNECTED, ConnectionState.ERROR -> {
                v2DriveRateLimiter.reset()
                motorTestJob?.cancel()
                heartbeatJob?.cancel()
                negotiationTimeoutJob?.cancel()
                lastLegacyCommandRequested = null
                val isV2Mode = !transport.isMock &&
                    _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2
                _uiState.update {
                    it.copy(
                        connectionState = event.state,
                        connectedDevice = null,
                        activeDirection = DpadDirection.IDLE,
                        driveVector = DriveVector(0f, 0f),
                        command = DifferentialCommand(0, 0),
                        activeMotorTest = null,
                        isProtocolReady = false,
                        diagnostics = it.diagnostics.copy(
                            watchdogState = when {
                                transport.isMock -> "STANDBY"
                                isV2Mode -> "STANDBY"
                                else -> "NOT SUPPORTED"
                            },
                            firmwareLabel = when {
                                transport.isMock -> "Mock Standby"
                                isV2Mode -> "ROBOCAR v2 offline"
                                else -> "Legacy firmware offline"
                            }
                        )
                    )
                }
                val disconnectDetail = when {
                    transport.isMock -> event.reason
                    isV2Mode -> listOfNotNull(
                        event.reason,
                        "P6 firmware has an independent 1250 ms watchdog; software STOP is not a physical power cutoff."
                    ).joinToString(" · ")
                    else -> listOfNotNull(
                        event.reason,
                        "Legacy firmware has no disconnect watchdog; a lost link may leave the last motor command latched."
                    ).joinToString(" · ")
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) "Simulated demo link stopped" else "Bluetooth disconnected",
                    disconnectDetail
                )
            }
        }
    }

    private fun handleInboundLine(line: String) {
        _uiState.update {
            it.copy(diagnostics = it.diagnostics.copy(framesReceived = it.diagnostics.framesReceived + 1))
        }
        if (!transport.isMock) {
            if (_uiState.value.settings.firmwareProtocolMode != FirmwareProtocolMode.ROBOCAR_V2) {
                appendLog(LogCategory.PROTOCOL, "Unexpected data received from legacy firmware", line.trim())
                return
            }
            when (val message = v2Codec.decodeLine(line)) {
                is InboundMessage.Ready -> {
                    if (message.protocolVersion != v2Codec.protocolVersion) {
                        appendLog(LogCategory.ERROR, "Unsupported firmware protocol version", "Expected v2.")
                        _uiState.update { it.copy(isProtocolReady = false) }
                        viewModelScope.launch { transport.disconnect("Incompatible firmware version") }
                    } else {
                        negotiationTimeoutJob?.cancel()
                        lastV2ResponseAtMs = System.currentTimeMillis()
                        _uiState.update {
                            it.copy(
                                isProtocolReady = true,
                                diagnostics = it.diagnostics.copy(
                                    firmwareLabel = "${message.deviceRole} · Proto v2",
                                    watchdogState = "ARMED",
                                    lastAckAtMs = lastV2ResponseAtMs
                                )
                            )
                        }
                        v2DriveRateLimiter.reset()
                        appendLog(LogCategory.PROTOCOL, "ROBOCAR Protocol v2 READY", message.deviceRole)
                        startV2Heartbeat()
                    }
                }
                is InboundMessage.Ack -> {
                    lastV2ResponseAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(diagnostics = it.diagnostics.copy(lastAckAtMs = lastV2ResponseAtMs))
                    }
                    if (message.seq != 0) appendLog(LogCategory.PROTOCOL, "P6 command acknowledged", "Sequence ${message.seq}")
                }
                is InboundMessage.Pong -> {
                    lastV2ResponseAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(diagnostics = it.diagnostics.copy(lastAckAtMs = lastV2ResponseAtMs))
                    }
                }
                is InboundMessage.Status -> {
                    lastV2ResponseAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(
                            isProtocolReady = message.watchdogOk,
                            diagnostics = it.diagnostics.copy(
                                firmwareLabel = message.firmwareVersion,
                                watchdogState = if (message.watchdogOk) "ARMED" else "TRIPPED",
                                lastAckAtMs = lastV2ResponseAtMs
                            )
                        )
                    }
                    if (!message.watchdogOk) {
                        heartbeatJob?.cancel()
                        appendLog(LogCategory.SAFETY, "P6 firmware watchdog tripped", "Firmware reports outputs stopped and session disarmed.")
                        viewModelScope.launch { transport.disconnect("P6 firmware watchdog tripped") }
                    }
                }
                is InboundMessage.Error -> {
                    _uiState.update {
                        it.copy(
                            isProtocolReady = false,
                            diagnostics = it.diagnostics.copy(protocolErrors = it.diagnostics.protocolErrors + 1)
                        )
                    }
                    heartbeatJob?.cancel()
                    appendLog(LogCategory.ERROR, "P6 protocol error", message.code)
                    viewModelScope.launch {
                        // Try the protocol's unconditional STOP before closing the socket.
                        runCatching {
                            transportWriteMutex.withLock {
                                transport.send(v2Codec.encode(OutboundIntent.Stop))
                            }
                        }.onFailure { err ->
                            appendLog(LogCategory.ERROR, "P6 STOP after protocol error failed", err.message)
                        }
                        transport.disconnect("P6 protocol error: ${message.code}")
                    }
                }
                is InboundMessage.Unknown -> appendLog(LogCategory.PROTOCOL, "Unrecognized P6 response", message.raw)
            }
            return
        }
        when (val msg = codec.decodeLine(line)) {
            is InboundMessage.Ready -> {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        firmwareLabel = "${msg.deviceRole} · Proto v${msg.protocolVersion}",
                        watchdogState = "ARMED",
                        lastAckAtMs = System.currentTimeMillis()
                    ))
                }
                appendLog(LogCategory.PROTOCOL, "Handshake ready (${msg.deviceRole})")
            }
            is InboundMessage.Ack, is InboundMessage.Pong -> {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        lastAckAtMs = System.currentTimeMillis(),
                        watchdogState = "ARMED"
                    ))
                }
            }
            is InboundMessage.Status -> {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        firmwareLabel = msg.firmwareVersion,
                        watchdogState = if (msg.watchdogOk) "ARMED" else "TRIPPED"
                    ))
                }
            }
            is InboundMessage.Error -> {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        protocolErrors = it.diagnostics.protocolErrors + 1
                    ))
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
            if (transport.isMock) {
                val seq = nextSeq()
                val frame = codec.encode(OutboundIntent.Drive(seq, cmd))
                sendFrame(frame)
                if (cmd != lastLoggedCommand && (cmd.left != 0 || cmd.right != 0)) {
                    lastLoggedCommand = cmd
                    appendLog(
                        LogCategory.COMMAND,
                        "[MOCK] Simulated Drive L:${cmd.left} R:${cmd.right}",
                        frame.trim()
                    )
                }
            } else if (_uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2) {
                if (_uiState.value.isProtocolReady &&
                    v2DriveRateLimiter.shouldSend(cmd, System.nanoTime() / 1_000_000L)
                ) {
                    sendV2SequencedFrame { seq -> OutboundIntent.Drive(seq, cmd) }
                }
            } else {
                val resolved = if (direction != DpadDirection.IDLE) direction
                    else LegacyFirmwareCommandAdapter.directionFor(vector)
                sendLegacyCommand(LegacyFirmwareCommandAdapter.encode(resolved).single())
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

    private fun latchEmergencyStopState() {
        v2DriveRateLimiter.reset()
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
            if (transport.isMock) "[MOCK] Emergency STOP latched"
            else if (_uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2) "P6 STOP requested"
            else "Emergency STOP requested (legacy S)",
            if (transport.isMock) "L:0 R:0 enforced locally (no real hardware output)"
            else if (_uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2) "P6 protocol STOP; firmware watchdog remains independently active."
            else "Legacy S is a logic stop only; it is not a physical power cutoff and firmware has no watchdog."
        )
    }

    fun triggerEmergencyStop() {
        latchEmergencyStopState()
        if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
            when {
                transport.isMock -> sendFrame(codec.encode(OutboundIntent.Stop))
                _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2 ->
                    sendFrame(v2Codec.encode(OutboundIntent.Stop))
                else -> sendLegacyCommand('S', force = true)
            }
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
            heartbeatJob?.cancel()
            negotiationTimeoutJob?.cancel()
            latchEmergencyStopState()
            if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
                val stopPayload = when {
                    transport.isMock -> codec.encode(OutboundIntent.Stop)
                    _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2 -> v2Codec.encode(OutboundIntent.Stop)
                    else -> "S"
                }
                if (!transport.isMock && _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.LEGACY_RC_MAN) {
                    lastLegacyCommandRequested = 'S'
                }
                runCatching {
                    // Await STOP write before closing the RFCOMM socket.
                    transportWriteMutex.withLock { transport.send(stopPayload) }
                }.onSuccess {
                    _uiState.update {
                        it.copy(diagnostics = it.diagnostics.copy(
                            framesSent = it.diagnostics.framesSent + 1
                        ))
                    }
                    if (!transport.isMock) appendLog(
                        LogCategory.COMMAND,
                        if (_uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2) "P6 STOP sent" else "Legacy command sent: S",
                        "STOP before disconnect"
                    )
                }.onFailure { err ->
                    appendLog(LogCategory.ERROR, "STOP write failed before disconnect", err.message)
                }
            }
            transport.disconnect(
                if (transport.isMock) "Mock simulation stopped by operator" else "Disconnected by operator"
            )
        }
    }

    fun sendHeartbeat() {
        if (_uiState.value.connectionState != ConnectionState.CONNECTED) return
        when {
            transport.isMock -> {
                val seq = nextSeq()
                appendLog(LogCategory.PROTOCOL, "Sent heartbeat PING #$seq")
                sendFrame(codec.encode(OutboundIntent.Ping(seq)))
            }
            _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2 -> {
                if (_uiState.value.isProtocolReady) sendV2SequencedFrame { seq -> OutboundIntent.Ping(seq) }
            }
            else -> appendLog(
                LogCategory.PROTOCOL,
                "Heartbeat unavailable in legacy mode",
                "Existing firmware has no PING/PONG or ACK protocol."
            )
        }
    }

    private fun startV2NegotiationTimeout() {
        negotiationTimeoutJob?.cancel()
        negotiationTimeoutJob = viewModelScope.launch {
            delay(2500)
            if (_uiState.value.connectionState == ConnectionState.CONNECTED &&
                !_uiState.value.isProtocolReady &&
                _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2
            ) {
                appendLog(
                    LogCategory.ERROR,
                    "No compatible ROBOCAR v2 firmware response",
                    "The P6 handshake timed out. The app did not send any movement frame."
                )
                transport.disconnect("ROBOCAR v2 handshake timeout")
            }
        }
    }

    private fun startV2Heartbeat() {
        heartbeatJob?.cancel()
        lastV2ResponseAtMs = System.currentTimeMillis()
        heartbeatJob = viewModelScope.launch {
            while (_uiState.value.connectionState == ConnectionState.CONNECTED &&
                _uiState.value.isProtocolReady &&
                _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2
            ) {
                delay(350)
                if (_uiState.value.connectionState != ConnectionState.CONNECTED ||
                    !_uiState.value.isProtocolReady
                ) break
                if (System.currentTimeMillis() - lastV2ResponseAtMs > 1700L) {
                    _uiState.update { it.copy(isProtocolReady = false) }
                    appendLog(
                        LogCategory.SAFETY,
                        "P6 response timeout — disconnecting",
                        "Firmware watchdog independently stops outputs after 1250 ms without a valid frame."
                    )
                    runCatching {
                        transportWriteMutex.withLock {
                            transport.send(v2Codec.encode(OutboundIntent.Stop))
                        }
                    }
                    transport.disconnect("P6 heartbeat response timeout")
                    break
                }
                sendV2SequencedFrame { seq -> OutboundIntent.Ping(seq) }
            }
        }
    }

    private fun canAdjustLiveSpeed(): Boolean =
        transport.isMock || _uiState.value.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2

    fun updateFirmwareProtocolMode(mode: FirmwareProtocolMode) {
        if (_uiState.value.connectionState != ConnectionState.DISCONNECTED) {
            appendLog(LogCategory.SAFETY, "Firmware mode locked while connected", "Disconnect before switching protocol.")
            return
        }
        v2DriveRateLimiter.reset()
        _uiState.update { it.copy(settings = it.settings.copy(firmwareProtocolMode = mode)) }
        appendLog(
            LogCategory.SAFETY,
            if (mode == FirmwareProtocolMode.ROBOCAR_V2) "ROBOCAR Protocol v2 selected" else "Legacy RC Man protocol selected",
            if (mode == FirmwareProtocolMode.ROBOCAR_V2) "Requires the separate P6 firmware to be installed on the Arduino." else "Uses the existing one-byte F/B/L/R/G/I/H/J/S firmware."
        )
    }

    fun runMotorGroupTest(group: String) {
        if (_uiState.value.connectionState != ConnectionState.CONNECTED) return
        if (!transport.isMock) {
            appendLog(
                LogCategory.SAFETY,
                "Motor group test unavailable in legacy mode",
                "The legacy sketch accepts direction characters only; independent group test frames are unsupported."
            )
            return
        }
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
        if (!canAdjustLiveSpeed()) return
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
        if (!canAdjustLiveSpeed()) return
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
        if (!canAdjustLiveSpeed()) return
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
        if (!canAdjustLiveSpeed()) return
        _uiState.update {
            val updatedCaps = it.settings.profileCaps.toMutableMap().apply {
                this[profile] = cap.coerceIn(20, 100)
            }
            it.copy(settings = it.settings.copy(profileCaps = updatedCaps))
        }
    }

    fun updateTrimOffset(offset: Int) {
        if (!canAdjustLiveSpeed()) return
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

    private fun sendLegacyCommand(command: Char, force: Boolean = false) {
        if (transport.isMock) return
        if (!force && lastLegacyCommandRequested == command) return

        lastLegacyCommandRequested = command
        legacyCommandRequestId += 1
        val requestId = legacyCommandRequestId
        viewModelScope.launch {
            runCatching {
                transportWriteMutex.withLock { transport.send(command.toString()) }
            }.onSuccess {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        framesSent = it.diagnostics.framesSent + 1
                    ))
                }
                appendLog(
                    LogCategory.COMMAND,
                    "Legacy command sent: $command",
                    "One ASCII byte · HC-05 SPP · no line ending"
                )
            }.onFailure { err ->
                if (legacyCommandRequestId == requestId) lastLegacyCommandRequested = null
                appendLog(LogCategory.ERROR, "Legacy Bluetooth write failed", err.message)
            }
        }
    }

    private fun sendFrame(frame: String) {
        viewModelScope.launch {
            runCatching {
                transportWriteMutex.withLock { transport.send(frame) }
            }.onSuccess {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        framesSent = it.diagnostics.framesSent + 1
                    ))
                }
            }.onFailure { err ->
                appendLog(LogCategory.ERROR, "Write failed", err.message)
            }
        }
    }

    /**
     * Allocate sequence numbers only after acquiring the same mutex that
     * serializes Bluetooth writes. This guarantees sequence order matches
     * the actual byte-frame order even when joystick and heartbeat race.
     */
    private fun sendV2SequencedFrame(intentFactory: (Int) -> OutboundIntent) {
        viewModelScope.launch {
            runCatching {
                transportWriteMutex.withLock {
                    val frame = v2Codec.encode(intentFactory(nextSeq()))
                    transport.send(frame)
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        framesSent = it.diagnostics.framesSent + 1
                    ))
                }
            }.onFailure { err ->
                appendLog(LogCategory.ERROR, "P6 write failed", err.message)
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
        heartbeatJob?.cancel()
        negotiationTimeoutJob?.cancel()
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
