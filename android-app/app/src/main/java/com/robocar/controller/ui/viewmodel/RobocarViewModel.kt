package com.robocar.controller.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.robocar.controller.bluetooth.BluetoothTransport
import com.robocar.controller.bluetooth.ConnectionPolicy
import com.robocar.controller.bluetooth.TransportEvent
import com.robocar.controller.domain.drive.DriveMixer
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.BluetoothDeviceInfo
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.domain.model.DiagnosticMetrics
import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.domain.model.DpadDirection
import com.robocar.controller.domain.model.DriveSettings
import com.robocar.controller.domain.model.DriveVector
import com.robocar.controller.domain.model.LogCategory
import com.robocar.controller.domain.model.LogEntry
import com.robocar.controller.domain.model.SpeedProfile
import com.robocar.controller.protocol.InboundMessage
import com.robocar.controller.protocol.RobocarV2ProtocolCodec
import com.robocar.controller.protocol.OutboundIntent
import com.robocar.controller.protocol.P6ProtocolErrorPolicy
import com.robocar.controller.protocol.ProtocolCodec
import com.robocar.controller.protocol.SharedDraftProtocolCodec
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import com.robocar.controller.protocol.V2FrameWritePacer
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

private const val BATTERY_VOLTAGE_POLL_INTERVAL_MS = 2000L
private const val DISTANCE_POLL_INTERVAL_MS = 300L
private const val V2_HEARTBEAT_INTERVAL_MS = 350L

data class RobocarUiState(
    val isMockMode: Boolean = true,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedDevice: BluetoothDeviceInfo? = null,
    val pairedDevices: List<BluetoothDeviceInfo> = emptyList(),
    val activeDirection: DpadDirection = DpadDirection.IDLE,
    val driveVector: DriveVector = DriveVector(),
    val command: DifferentialCommand = DifferentialCommand(0, 0),
    val settings: DriveSettings = DriveSettings(),
    val diagnostics: DiagnosticMetrics = DiagnosticMetrics(),
    val logs: List<LogEntry> = emptyList(),
    val isEmergencyStopped: Boolean = false,
    val activeMotorTest: String? = null,
    val isProtocolReady: Boolean = false,
    val isBuzzerSupported: Boolean = false,
    val isBatteryVoltageSupported: Boolean = false,
    val batteryVoltageMv: Int? = null,
    val batterySocVoltageMv: Int? = null,
    val isDistanceSensorSupported: Boolean = false,
    val isObstacleSafetySupported: Boolean = false,
    val obstacleDistanceCm: Int? = null,
    val isObstacleDetected: Boolean = false,
    val supportsGracefulDisconnect: Boolean = false
) {
    val isRobocarV2Mode: Boolean
        get() = !isMockMode
}

private data class PendingDriveCommand(
    val command: DifferentialCommand,
    val connectionGeneration: Long,
    val driveGeneration: Long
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
                protocolLabel = if (transport.isMock) codec.label else "ROBOCAR Protocol v2"
            )
        )
    )
    val uiState: StateFlow<RobocarUiState> = _uiState.asStateFlow()

    private var sequence = 0
    private var motorTestJob: Job? = null
    private var connectJob: Job? = null
    private var disconnectJob: Job? = null
    private var autoReconnectJob: Job? = null
    private var batteryPollJob: Job? = null
    private var distancePollJob: Job? = null
    private var pendingShutdownAck: CompletableDeferred<Unit>? = null
    private var lastLoggedCommand = DifferentialCommand(0, 0)
    private val transportWriteMutex = Mutex()
    private val v2Codec = RobocarV2ProtocolCodec()
    private val v2FrameWritePacer = V2FrameWritePacer()
    // Latest-value queue: newer movement or neutral release replaces stale unsent input.
    private val latestDriveCommands = Channel<PendingDriveCommand>(Channel.CONFLATED)
    private val driveQueueLock = Any()
    @Volatile private var connectionGeneration = 0L
    @Volatile private var driveGeneration = 0L
    @Volatile private var driveCommandPending = false
    @Volatile private var lastP6DriveCommand = DifferentialCommand(0, 0)
    @Volatile private var lastP6DriveSentAtMs = 0L
    private var driveWriterJob: Job? = null
    private var hornPulseJob: Job? = null
    private var heartbeatJob: Job? = null
    private var negotiationTimeoutJob: Job? = null
    private var lastV2ResponseAtMs: Long = 0L
    private var lastBatteryPollAtMs: Long = 0L
    private var lastDistancePollAtMs: Long = 0L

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
        startLatestDriveWriter()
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
                sequence = 0
                v2FrameWritePacer.reset()
                heartbeatJob?.cancel()
                batteryPollJob?.cancel()
                distancePollJob?.cancel()
                negotiationTimeoutJob?.cancel()
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.CONNECTED,
                        connectedDevice = event.device,
                        activeDirection = DpadDirection.IDLE,
                        driveVector = DriveVector(0f, 0f),
                        command = DifferentialCommand(0, 0),
                        isEmergencyStopped = !transport.isMock,
                        isProtocolReady = transport.isMock,
                        isBuzzerSupported = transport.isMock,
                        isBatteryVoltageSupported = false,
                        batteryVoltageMv = null,
                        batterySocVoltageMv = null,
                        isDistanceSensorSupported = false,
                        isObstacleSafetySupported = false,
                        obstacleDistanceCm = null,
                        isObstacleDetected = false,
                        supportsGracefulDisconnect = transport.isMock,
                        diagnostics = it.diagnostics.copy(
                            watchdogState = if (transport.isMock) "SIMULATED" else "NEGOTIATING",
                            firmwareLabel = if (transport.isMock) "Simulated Demo Target" else "ROBOCAR v2 · negotiating"
                        )
                    )
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) "Simulated demo link active: ${event.device?.name ?: "DEMO"}"
                    else "HC-05 SPP connected · negotiating ROBOCAR v2",
                    if (transport.isMock) event.reason
                    else "Waiting for READY v2. Drive commands remain locked until the P6 firmware responds."
                )
                if (transport.isMock) {
                    sendFrame(codec.encode(OutboundIntent.Handshake(codec.protocolVersion)))
                } else {
                    _uiState.update { it.copy(isProtocolReady = false) }
                    sendV2Frame(v2Codec.encode(OutboundIntent.Handshake(v2Codec.protocolVersion)))
                    startV2NegotiationTimeout()
                    appendLog(LogCategory.PROTOCOL, "ROBOCAR v2 HELLO sent", "Waiting for rb2,ready,ROBOCAR-UNO,2.")
                }
            }
            ConnectionState.CONNECTING -> {
                connectionGeneration += 1L
                driveGeneration += 1L
                v2FrameWritePacer.reset()
                clearPendingDriveCommands()
                heartbeatJob?.cancel()
                batteryPollJob?.cancel()
                distancePollJob?.cancel()
                hornPulseJob?.cancel()
                negotiationTimeoutJob?.cancel()
                _uiState.update {
                    it.copy(
                        isProtocolReady = false,
                        isBuzzerSupported = false,
                        isBatteryVoltageSupported = false,
                        batteryVoltageMv = null,
                        batterySocVoltageMv = null,
                        isDistanceSensorSupported = false,
                        isObstacleSafetySupported = false,
                        obstacleDistanceCm = null,
                        isObstacleDetected = false,
                        supportsGracefulDisconnect = false,
                        connectionState = ConnectionState.CONNECTING,
                        connectedDevice = event.device
                    )
                }
                appendLog(
                    LogCategory.LINK,
                    if (transport.isMock) "Starting simulated link: ${event.device?.name}" else "Connecting to ${event.device?.name}",
                    event.reason
                )
            }
            ConnectionState.DISCONNECTED, ConnectionState.ERROR -> {
                connectionGeneration += 1L
                driveGeneration += 1L
                clearPendingDriveCommands()
                v2FrameWritePacer.reset()
                motorTestJob?.cancel()
                hornPulseJob?.cancel()
                heartbeatJob?.cancel()
                batteryPollJob?.cancel()
                distancePollJob?.cancel()
                negotiationTimeoutJob?.cancel()
                _uiState.update {
                    it.copy(
                        connectionState = event.state,
                        connectedDevice = null,
                        activeDirection = DpadDirection.IDLE,
                        driveVector = DriveVector(0f, 0f),
                        command = DifferentialCommand(0, 0),
                        activeMotorTest = null,
                        isEmergencyStopped = true,
                        isProtocolReady = false,
                        isBuzzerSupported = false,
                        isBatteryVoltageSupported = false,
                        batteryVoltageMv = null,
                        batterySocVoltageMv = null,
                        isDistanceSensorSupported = false,
                        isObstacleSafetySupported = false,
                        obstacleDistanceCm = null,
                        isObstacleDetected = false,
                        supportsGracefulDisconnect = false,
                        diagnostics = it.diagnostics.copy(
                            watchdogState = "STANDBY",
                            firmwareLabel = if (transport.isMock) "Mock Standby" else "ROBOCAR v2 offline"
                        )
                    )
                }
                val socketFailure = !transport.isMock && (
                    event.state == ConnectionState.ERROR ||
                        event.reason?.contains("Write failure", ignoreCase = true) == true ||
                        event.reason?.contains("Remote HC-05 closed", ignoreCase = true) == true
                )
                appendLog(
                    if (socketFailure) LogCategory.ERROR else LogCategory.LINK,
                    when {
                        transport.isMock -> "Simulated demo link stopped"
                        socketFailure -> "Bluetooth link lost"
                        else -> "Bluetooth disconnected"
                    },
                    listOfNotNull(
                        event.reason,
                        if (socketFailure) "Drive remains stopped. If the peer closed the RFCOMM stream, the app makes up to three bounded reconnect attempts; no previous motion is restored."
                        else if (!transport.isMock) "The session is disarmed and movement is not restored automatically." else null
                    ).joinToString(" · ")
                )
                val peerStreamClosed = event.reason?.let {
                    it.contains("RFCOMM read failed", ignoreCase = true) ||
                        it.contains("Remote HC-05 closed the RFCOMM stream", ignoreCase = true) ||
                        it.contains("Write failure", ignoreCase = true)
                } == true
                if (!transport.isMock && peerStreamClosed) {
                    val address = _uiState.value.settings.selectedDeviceAddress
                    if (address != null) scheduleBoundedReconnect(address)
                }
            }
        }
    }

    private fun handleInboundLine(line: String) {
        _uiState.update {
            it.copy(diagnostics = it.diagnostics.copy(framesReceived = it.diagnostics.framesReceived + 1))
        }
        if (!transport.isMock) {
            when (val message = v2Codec.decodeLine(line)) {
                is InboundMessage.Ready -> {
                    if (message.protocolVersion != v2Codec.protocolVersion) {
                        _uiState.update {
                            it.copy(
                                isProtocolReady = false,
                                isEmergencyStopped = true,
                                diagnostics = it.diagnostics.copy(
                                    watchdogState = "INCOMPATIBLE",
                                    firmwareLabel = "ROBOCAR v2 · incompatible"
                                )
                            )
                        }
                        driveGeneration += 1L
                        clearPendingDriveCommands()
                        appendLog(LogCategory.ERROR, "Incompatible P6 firmware version", "Expected protocol v2, received v${message.protocolVersion}.")
                        requestV2Stop("incompatible firmware")
                    } else {
                        negotiationTimeoutJob?.cancel()
                        lastV2ResponseAtMs = System.currentTimeMillis()
                        _uiState.update {
                            it.copy(
                                isProtocolReady = true,
                                isEmergencyStopped = false,
                                isBuzzerSupported = message.capabilities.contains("buzzer"),
                                isBatteryVoltageSupported = message.capabilities.contains("voltage"),
                                batteryVoltageMv = null,
                        batterySocVoltageMv = null,
                                isDistanceSensorSupported = message.capabilities.contains("distance"),
                                isObstacleSafetySupported = message.capabilities.contains("safety"),
                                obstacleDistanceCm = null,
                                isObstacleDetected = false,
                                supportsGracefulDisconnect = message.capabilities.contains("bye"),
                                diagnostics = it.diagnostics.copy(
                                    firmwareLabel = "${message.deviceRole} · Proto v2",
                                    watchdogState = "ARMED",
                                    lastAckAtMs = lastV2ResponseAtMs
                                )
                            )
                        }
                                                appendLog(LogCategory.PROTOCOL, "ROBOCAR Protocol v2 READY", message.deviceRole)
                        if (message.capabilities.contains("safety")) {
                            val safetyEnabled = _uiState.value.settings.obstacleSafetyEnabled
                            sendV2Frame(v2Codec.encode(OutboundIntent.ObstacleSafety(safetyEnabled)))
                            appendLog(
                                LogCategory.SAFETY,
                                "Obstacle interlock preference synchronized",
                                if (safetyEnabled) "Automatic obstacle lock enabled for this P6 session."
                                else "Distance telemetry remains active; automatic lock and proximity beeps are disabled."
                            )
                        } else if (_uiState.value.settings.obstacleSafetyEnabled) {
                            appendLog(
                                LogCategory.ERROR,
                                "Obstacle interlock unavailable",
                                "This firmware advertises distance telemetry but not the safety setting. Update the P6 firmware before enabling it."
                            )
                        }
                        lastBatteryPollAtMs = 0L
                        lastDistancePollAtMs = 0L
                        startV2Heartbeat()
                    }
                }
                is InboundMessage.Ack -> {
                    lastV2ResponseAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(diagnostics = it.diagnostics.copy(lastAckAtMs = lastV2ResponseAtMs))
                    }
                    if (message.seq == 0) {
                        pendingShutdownAck?.complete(Unit)
                    } else {
                        appendLog(LogCategory.PROTOCOL, "P6 command acknowledged", "Sequence ${message.seq}")
                    }
                }
                is InboundMessage.Pong -> {
                    lastV2ResponseAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(diagnostics = it.diagnostics.copy(lastAckAtMs = lastV2ResponseAtMs))
                    }
                }
                is InboundMessage.Voltage -> {
                    if (_uiState.value.isBatteryVoltageSupported) {
                        _uiState.update {
                            it.copy(
                                batteryVoltageMv = message.millivolts,
                                batterySocVoltageMv = message.filteredMillivolts
                            )
                        }
                    } else {
                        appendLog(
                            LogCategory.PROTOCOL,
                            "Unexpected battery telemetry",
                            "Firmware sent voltage data without advertising the voltage capability."
                        )
                    }
                }
                is InboundMessage.Distance -> {
                    if (_uiState.value.isDistanceSensorSupported) {
                        val wasBlocked = _uiState.value.isObstacleDetected
                        _uiState.update {
                            it.copy(
                                obstacleDistanceCm = message.centimeters,
                                isObstacleDetected = message.obstacleDetected
                            )
                        }
                        if (message.obstacleDetected && !wasBlocked) {
                            appendLog(
                                LogCategory.SAFETY,
                                "Front obstacle detected · forward blocked",
                                "Arduino applied its local obstacle interlock. Release the control and issue a fresh command after the path is clear."
                            )
                        } else if (!message.obstacleDetected && wasBlocked) {
                            appendLog(
                                LogCategory.SAFETY,
                                "Front obstacle zone cleared",
                                "Forward motion remains stopped until a new drive command is issued."
                            )
                        }
                    } else {
                        appendLog(
                            LogCategory.PROTOCOL,
                            "Unexpected distance telemetry",
                            "Firmware sent distance data without advertising the distance capability."
                        )
                    }
                }
                is InboundMessage.Status -> {
                    lastV2ResponseAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(
                            isProtocolReady = message.watchdogOk,
                            isEmergencyStopped = !message.watchdogOk || it.isEmergencyStopped,
                            diagnostics = it.diagnostics.copy(
                                firmwareLabel = message.firmwareVersion,
                                watchdogState = if (message.watchdogOk) "ARMED" else "TRIPPED",
                                lastAckAtMs = lastV2ResponseAtMs
                            )
                        )
                    }
                    if (!message.watchdogOk) {
                        _uiState.update {
                            it.copy(
                                batteryVoltageMv = null,
                        batterySocVoltageMv = null,
                                obstacleDistanceCm = null,
                                isObstacleDetected = false
                            )
                        }
                        heartbeatJob?.cancel()
                        driveGeneration += 1L
                        clearPendingDriveCommands()
                        hornPulseJob?.cancel()
                        appendLog(
                            LogCategory.SAFETY,
                            "P6 watchdog tripped · outputs stopped",
                            "Firmware disarmed the session. Bluetooth stays connected; reconnect to negotiate a new session."
                        )
                    }
                }
                is InboundMessage.Error -> {
                    val isSerialCorruption = P6ProtocolErrorPolicy.isRecoverableSerialCorruption(message.code)
                    // A single corrupt UART frame is not proof that the P6 session is dead.
                    // Latch the controls and send STOP, but keep PING alive so the link can
                    // recover and the operator can inspect whether corruption repeats.
                    _uiState.update {
                        it.copy(
                            isProtocolReady = if (isSerialCorruption) it.isProtocolReady else false,
                            isEmergencyStopped = true,
                            activeDirection = DpadDirection.IDLE,
                            driveVector = DriveVector(0f, 0f),
                            command = DifferentialCommand(0, 0),
                            diagnostics = it.diagnostics.copy(
                                protocolErrors = it.diagnostics.protocolErrors + 1,
                                watchdogState = if (isSerialCorruption) "UART NOISE · STOP LATCHED" else "PROTOCOL FAULT",
                                firmwareLabel = if (isSerialCorruption) "ROBOCAR v2 · UART warning" else "ROBOCAR v2 · fault"
                            )
                        )
                    }
                    driveGeneration += 1L
                    clearPendingDriveCommands()
                    hornPulseJob?.cancel()
                    if (!isSerialCorruption) heartbeatJob?.cancel()
                    val driveAgeMs = if (lastP6DriveSentAtMs > 0L) {
                        (System.currentTimeMillis() - lastP6DriveSentAtMs).coerceAtLeast(0L)
                    } else {
                        -1L
                    }
                    val driveContext = if (driveAgeMs >= 0L) {
                        "Last drive target L:${lastP6DriveCommand.left} R:${lastP6DriveCommand.right} was sent ${driveAgeMs} ms before this error."
                    } else {
                        "No live drive frame has been recorded in this connection yet."
                    }
                    val byteDiagnostic = if (isSerialCorruption) {
                        "The app validates printable ASCII and writes US-ASCII only. 0xC4 is not a valid P6 byte; inspect HC-05 UART wiring/logic levels, common GND, 9600 baud, power stability and ensure only one controller is connected."
                    } else {
                        "Android validates outbound P6 frames as printable ASCII and writes US-ASCII."
                    }
                    appendLog(
                        LogCategory.ERROR,
                        if (isSerialCorruption) "UART byte corruption · drive STOP latched" else "P6 firmware rejected a frame: ${message.code}",
                        "Received: ${line.trim()}. $driveContext $byteDiagnostic " +
                            if (isSerialCorruption) "Heartbeat remains active; clear the STOP latch manually after checking the link."
                            else "App locked drive commands and requested STOP."
                    )
                    requestV2Stop("protocol error ${message.code}")
                }
                is InboundMessage.Unknown -> appendLog(LogCategory.PROTOCOL, "Unrecognized P6 response", message.raw.trim())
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
            is InboundMessage.Voltage -> Unit
            is InboundMessage.Distance -> Unit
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

    private fun requestV2Stop(reason: String, alert: Boolean = false) {
        val generation = connectionGeneration
        viewModelScope.launch {
            runCatching {
                writeV2Frame(expectedGeneration = generation) {
                    v2Codec.encode(if (alert) OutboundIntent.AlertStop else OutboundIntent.Stop)
                }
            }.onSuccess { frame ->
                if (frame != null) {
                    recordV2FrameSent()
                    appendLog(LogCategory.SAFETY, "P6 STOP requested", reason)
                }
            }.onFailure { err ->
                appendLog(LogCategory.ERROR, "P6 STOP write failed", err.message)
            }
        }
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

    fun setDriveVector(vector: DriveVector) {
        dispatchDrive(vector, DpadDirection.IDLE)
    }

    private fun dispatchDrive(vector: DriveVector, direction: DpadDirection) {
        val current = _uiState.value
        // Real hardware accepts input only after the current P6 session is READY.
        // Never retain touch state while disconnected or negotiating.
        if (!transport.isMock &&
            (current.connectionState != ConnectionState.CONNECTED || !current.isProtocolReady)
        ) {
            _uiState.update {
                it.copy(
                    activeDirection = DpadDirection.IDLE,
                    driveVector = DriveVector(0f, 0f),
                    command = DifferentialCommand(0, 0)
                )
            }
            return
        }
        if (current.isEmergencyStopped && (vector.x != 0f || vector.y != 0f)) {
            _uiState.update {
                it.copy(
                    activeDirection = DpadDirection.IDLE,
                    driveVector = DriveVector(0f, 0f),
                    command = DifferentialCommand(0, 0)
                )
            }
            return
        }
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
                // Neutral pointer release must not clear a latched STOP.
                isEmergencyStopped = if (cmd.left != 0 || cmd.right != 0) false else it.isEmergencyStopped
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
            } else if (_uiState.value.isProtocolReady && cmd != current.command) {
                enqueueDriveCommand(cmd, connectionGeneration)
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
        driveGeneration += 1L
        clearPendingDriveCommands()
        hornPulseJob?.cancel()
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
            if (transport.isMock) "[MOCK] Emergency STOP latched" else "P6 STOP requested",
            if (transport.isMock) "L:0 R:0 enforced locally (no real hardware output)"
            else "P6 protocol STOP; firmware watchdog remains independently active."
        )
    }

    fun triggerEmergencyStop() {
        val current = _uiState.value
        if (current.isEmergencyStopped) {
            if (current.connectionState == ConnectionState.CONNECTED && current.isProtocolReady) {
                _uiState.update { it.copy(isEmergencyStopped = false) }
                appendLog(LogCategory.SAFETY, "Emergency STOP released", "Drive controls explicitly re-enabled by the operator.")
            }
            return
        }
        latchEmergencyStopState()
        if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
            if (transport.isMock) sendFrame(codec.encode(OutboundIntent.AlertStop))
            else sendV2Frame(v2Codec.encode(OutboundIntent.AlertStop))
        }
    }

    fun stopForBackground() {
        latchEmergencyStopState()
        if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
            if (transport.isMock) sendFrame(codec.encode(OutboundIntent.Stop))
            else sendV2Frame(v2Codec.encode(OutboundIntent.Stop))
        }
    }

    fun triggerHorn() {
        val state = _uiState.value
        if (state.connectionState != ConnectionState.CONNECTED ||
            !state.isProtocolReady || !state.isBuzzerSupported
        ) return
        if (transport.isMock) {
            appendLog(LogCategory.COMMAND, "[MOCK] Horn tapped", "Simulated buzzer event")
            return
        }
        if (hornPulseJob?.isActive == true) return

        val generation = connectionGeneration
        hornPulseJob = viewModelScope.launch {
            var hornStarted = false
            try {
                val frame = writeV2Frame(
                    requireProtocolReady = true,
                    expectedGeneration = generation
                ) { v2Codec.encode(OutboundIntent.Horn(true)) }
                if (frame != null) {
                    hornStarted = true
                    recordV2FrameSent()
                    appendLog(LogCategory.COMMAND, "Horn pressed", "P6 buzzer command sent")
                    delay(220L)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                appendLog(LogCategory.ERROR, "Horn command failed", err.message)
            } finally {
                if (hornStarted && !_uiState.value.isEmergencyStopped &&
                    _uiState.value.connectionState == ConnectionState.CONNECTED
                ) withContext(NonCancellable) {
                    runCatching {
                        writeV2Frame(
                            requireProtocolReady = true,
                            expectedGeneration = generation
                        ) {
                            v2Codec.encode(OutboundIntent.Horn(false))
                        }
                    }.onSuccess { sent -> if (sent != null) recordV2FrameSent() }
                        .onFailure { err -> appendLog(LogCategory.ERROR, "Horn release failed", err.message) }
                }
            }
        }
    }

    fun connect(deviceAddress: String) {
        val current = _uiState.value
        if (connectJob?.isActive == true ||
            !ConnectionPolicy.canStartConnection(current.connectionState)
        ) {
            val detail = when (current.connectionState) {
                ConnectionState.CONNECTED ->
                    "Disconnect the current HC-05 before selecting another device."
                ConnectionState.CONNECTING ->
                    "A Bluetooth connection attempt is already in progress."
                else -> "A Bluetooth connection transition is already in progress."
            }
            appendLog(LogCategory.LINK, "Connection request ignored", detail)
            return
        }

        val target = current.pairedDevices.firstOrNull { it.address == deviceAddress }
            ?: BluetoothDeviceInfo(id = deviceAddress, name = deviceAddress, address = deviceAddress)

        // Update synchronously before launching I/O: a second tap is rejected
        // immediately and cannot create a competing RFCOMM connection.
        _uiState.update {
            it.copy(
                settings = it.settings.copy(selectedDeviceAddress = deviceAddress),
                connectionState = ConnectionState.CONNECTING,
                connectedDevice = target,
                activeDirection = DpadDirection.IDLE,
                driveVector = DriveVector(0f, 0f),
                command = DifferentialCommand(0, 0),
                isProtocolReady = false,
                isBuzzerSupported = false,
                supportsGracefulDisconnect = false,
                isEmergencyStopped = true,
                diagnostics = it.diagnostics.copy(watchdogState = "CONNECTING")
            )
        }

        connectJob = viewModelScope.launch {
            try {
                transport.connect(deviceAddress)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    if (state.connectionState == ConnectionState.CONNECTING) {
                        state.copy(
                            connectionState = ConnectionState.ERROR,
                            connectedDevice = null,
                            isProtocolReady = false,
                            isEmergencyStopped = true,
                            diagnostics = state.diagnostics.copy(watchdogState = "CONNECT FAILED")
                        )
                    } else state
                }
                if (transport.connectionState.value != ConnectionState.ERROR) {
                    appendLog(LogCategory.ERROR, "Connection failed", error.message)
                }
            }
        }
    }

    private fun scheduleBoundedReconnect(deviceAddress: String) {
        if (transport.isMock || autoReconnectJob?.isActive == true) return

        autoReconnectJob = viewModelScope.launch {
            val backoffMs = listOf(1_000L, 2_000L, 4_000L)
            for ((attemptIndex, waitMs) in backoffMs.withIndex()) {
                delay(waitMs)
                val beforeAttempt = _uiState.value
                if (beforeAttempt.settings.selectedDeviceAddress != deviceAddress ||
                    beforeAttempt.connectionState !in setOf(ConnectionState.ERROR, ConnectionState.DISCONNECTED)
                ) return@launch

                appendLog(
                    LogCategory.LINK,
                    "HC-05 reconnect attempt ${attemptIndex + 1}/${backoffMs.size}",
                    "Reopening RFCOMM after peer closed the stream. Drive remains zero; a new HELLO/READY handshake is required."
                )
                connect(deviceAddress)

                // Wait until this retry actually leaves the old ERROR/DISCONNECTED
                // state; otherwise StateFlow could immediately return the stale error.
                val attemptStarted = withTimeoutOrNull(5_000L) {
                    uiState.first {
                        it.connectionState == ConnectionState.CONNECTING ||
                            it.connectionState == ConnectionState.CONNECTED
                    }
                }
                if (attemptStarted == null) continue

                val settled = if (attemptStarted.connectionState == ConnectionState.CONNECTED) {
                    attemptStarted
                } else {
                    withTimeoutOrNull(16_000L) {
                        uiState.first { it.connectionState != ConnectionState.CONNECTING }
                    }
                }
                if (settled?.connectionState == ConnectionState.CONNECTED) {
                    val ready = withTimeoutOrNull(4_000L) {
                        uiState.first {
                            it.isProtocolReady || it.connectionState != ConnectionState.CONNECTED
                        }
                    }
                    if (ready?.isProtocolReady == true) {
                        appendLog(
                            LogCategory.LINK,
                            "HC-05 link restored",
                            "ROBOCAR v2 handshake completed. Motor targets were reset to zero; drive requires a new operator command."
                        )
                        return@launch
                    }
                    if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
                        transport.disconnect("P6 READY timeout after automatic reconnect")
                    }
                }
            }
            appendLog(
                LogCategory.ERROR,
                "Automatic reconnect stopped",
                "Three bounded attempts failed. Check the HC-05 supply, UART wiring, logic level and common GND, then reconnect manually."
            )
        }
    }

    fun disconnect() {
        if (disconnectJob?.isActive == true) return
        autoReconnectJob?.cancel()
        autoReconnectJob = null
        disconnectJob = viewModelScope.launch {
            heartbeatJob?.cancel()
            batteryPollJob?.cancel()
            distancePollJob?.cancel()
            negotiationTimeoutJob?.cancel()
            latchEmergencyStopState()
            val generation = connectionGeneration

            if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
                val stopPayload = if (transport.isMock) {
                    codec.encode(OutboundIntent.Stop)
                } else if (_uiState.value.supportsGracefulDisconnect && _uiState.value.isProtocolReady) {
                    v2Codec.encode(OutboundIntent.Disconnect)
                } else {
                    v2Codec.encode(OutboundIntent.Stop)
                }

                val shutdownAck = if (transport.isMock) null else CompletableDeferred<Unit>().also {
                    pendingShutdownAck = it
                }
                try {
                    val sentFrame = if (transport.isMock) {
                        transportWriteMutex.withLock { transport.send(stopPayload) }
                        stopPayload
                    } else {
                        writeV2Frame(expectedGeneration = generation) { stopPayload }
                    }

                    if (sentFrame != null) {
                        _uiState.update {
                            it.copy(diagnostics = it.diagnostics.copy(
                                framesSent = it.diagnostics.framesSent + 1
                            ))
                        }
                        if (!transport.isMock) {
                            appendLog(
                                LogCategory.COMMAND,
                                "P6 shutdown frame sent",
                                "Waiting briefly for firmware ACK before closing RFCOMM."
                            )
                            val acknowledged = withTimeoutOrNull(220L) {
                                shutdownAck?.await()
                                true
                            } ?: false
                            appendLog(
                                if (acknowledged) LogCategory.PROTOCOL else LogCategory.SAFETY,
                                if (acknowledged) "P6 shutdown acknowledged" else "P6 shutdown ACK timeout",
                                if (acknowledged) "Firmware returned ACK,0 before RFCOMM closed."
                                else "No ACK,0 within 220 ms; closing Bluetooth. The firmware watchdog remains the fallback."
                            )
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    appendLog(LogCategory.ERROR, "STOP write failed before disconnect", error.message)
                } finally {
                    if (pendingShutdownAck === shutdownAck) pendingShutdownAck = null
                }
            }

            transport.disconnect(
                if (transport.isMock) "Mock simulation stopped by operator" else "Disconnected by operator"
            )
        }
    }

    fun sendHeartbeat() {
        if (_uiState.value.connectionState != ConnectionState.CONNECTED) return
        if (transport.isMock) {
            val seq = nextSeq()
            appendLog(LogCategory.PROTOCOL, "Sent heartbeat PING #$seq")
            sendFrame(codec.encode(OutboundIntent.Ping(seq)))
        } else if (_uiState.value.isProtocolReady) {
            sendV2SequencedFrame { seq -> OutboundIntent.Ping(seq) }
        }
    }

    private fun startV2NegotiationTimeout() {
        negotiationTimeoutJob?.cancel()
        negotiationTimeoutJob = viewModelScope.launch {
            delay(2500)
            if (_uiState.value.connectionState == ConnectionState.CONNECTED &&
                !_uiState.value.isProtocolReady
            ) {
                _uiState.update {
                    it.copy(diagnostics = it.diagnostics.copy(
                        firmwareLabel = "ROBOCAR v2 · no READY",
                        watchdogState = "NOT READY"
                    ))
                }
                appendLog(
                    LogCategory.ERROR,
                    "No READY v2 response",
                    "Bluetooth stays connected, but drive commands remain locked. Confirm the matching P6 firmware is installed."
                )
            }
        }
    }

    private fun startV2Heartbeat() {
        heartbeatJob?.cancel()
        batteryPollJob?.cancel()
        distancePollJob?.cancel()
        lastV2ResponseAtMs = System.currentTimeMillis()
        heartbeatJob = viewModelScope.launch {
            var lastPingAtMs = 0L
            while (_uiState.value.connectionState == ConnectionState.CONNECTED &&
                _uiState.value.isProtocolReady
            ) {
                delay(80L)
                if (_uiState.value.connectionState != ConnectionState.CONNECTED ||
                    !_uiState.value.isProtocolReady
                ) break

                val nowMs = System.currentTimeMillis()
                if (nowMs - lastV2ResponseAtMs > 1700L) {
                    _uiState.update { it.copy(isProtocolReady = false, isEmergencyStopped = true) }
                    driveGeneration += 1L
                    clearPendingDriveCommands()
                    hornPulseJob?.cancel()
                    _uiState.update {
                        it.copy(diagnostics = it.diagnostics.copy(
                            firmwareLabel = "ROBOCAR v2 · response timeout",
                            watchdogState = "TIMEOUT"
                        ))
                    }
                    appendLog(
                        LogCategory.SAFETY,
                        "P6 response timeout · drive locked",
                        "PONG/ACK timeout. The app sends STOP; no previous drive command is restored."
                    )
                    requestV2Stop("heartbeat response timeout", alert = true)
                    break
                }

                // Heartbeat is the highest-priority periodic frame.
                if (nowMs - lastPingAtMs >= V2_HEARTBEAT_INTERVAL_MS) {
                    lastPingAtMs = nowMs
                    runCatching {
                        writeV2Frame(requireProtocolReady = true, expectedGeneration = connectionGeneration) {
                            v2Codec.encode(OutboundIntent.Ping(nextSeq()))
                        }
                    }.onSuccess { frame -> if (frame != null) recordV2FrameSent() }
                        .onFailure { err -> appendLog(LogCategory.ERROR, "P6 heartbeat write failed", err.message) }
                }

                val pollNowMs = System.currentTimeMillis()
                if (_uiState.value.isBatteryVoltageSupported &&
                    pollNowMs - lastBatteryPollAtMs >= BATTERY_VOLTAGE_POLL_INTERVAL_MS &&
                    batteryPollJob?.isActive != true
                ) {
                    lastBatteryPollAtMs = pollNowMs
                    val generation = connectionGeneration
                    batteryPollJob = viewModelScope.launch {
                        runCatching {
                            writeV2Frame(
                                requireProtocolReady = true,
                                expectedGeneration = generation,
                                deferIfDrivePending = true
                            ) { v2Codec.encode(OutboundIntent.VoltageRequest) }
                        }.onSuccess { frame -> if (frame != null) recordV2FrameSent() }
                            .onFailure { err -> appendLog(LogCategory.ERROR, "Battery voltage request failed", err.message) }
                    }
                }
                if (_uiState.value.isDistanceSensorSupported &&
                    pollNowMs - lastDistancePollAtMs >= DISTANCE_POLL_INTERVAL_MS &&
                    distancePollJob?.isActive != true
                ) {
                    lastDistancePollAtMs = pollNowMs
                    val generation = connectionGeneration
                    distancePollJob = viewModelScope.launch {
                        runCatching {
                            writeV2Frame(
                                requireProtocolReady = true,
                                expectedGeneration = generation,
                                deferIfDrivePending = false
                            ) { v2Codec.encode(OutboundIntent.DistanceRequest) }
                        }.onSuccess { frame -> if (frame != null) recordV2FrameSent() }
                            .onFailure { err -> appendLog(LogCategory.ERROR, "Distance sensor request failed", err.message) }
                    }
                }
            }
            batteryPollJob?.cancel()
            distancePollJob?.cancel()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startLatestDriveWriter() {
        driveWriterJob = viewModelScope.launch {
            for (pending in latestDriveCommands) {
                try {
                    if (pending.connectionGeneration != connectionGeneration ||
                        pending.driveGeneration != driveGeneration
                    ) continue
                    val state = _uiState.value
                    if (state.connectionState != ConnectionState.CONNECTED || !state.isProtocolReady) continue
                    runCatching { writeLatestDriveCommand(pending) }
                        .onSuccess { frame -> if (frame != null) recordV2FrameSent() }
                        .onFailure { err -> appendLog(LogCategory.ERROR, "P6 drive write failed", err.message) }
                } finally {
                    // Keep the pending flag coherent with queue operations under one lock.
                    refreshDriveCommandPending()
                }
            }
        }
    }

    private fun enqueueDriveCommand(command: DifferentialCommand, connection: Long) {
        synchronized(driveQueueLock) {
            // Invalidate any movement target already waiting for the UART write interval.
            driveGeneration += 1L
            latestDriveCommands.trySend(
                PendingDriveCommand(command, connection, driveGeneration)
            )
            driveCommandPending = true
        }
    }

    private fun clearPendingDriveCommands() {
        synchronized(driveQueueLock) {
            while (latestDriveCommands.tryReceive().isSuccess) {
                // Drain every queued press/release edge before clearing the session.
            }
            driveCommandPending = false
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun refreshDriveCommandPending() {
        synchronized(driveQueueLock) {
            driveCommandPending = !latestDriveCommands.isEmpty
        }
    }

    private fun canAdjustLiveSpeed(): Boolean = true

    fun runMotorGroupTest(group: String) {
        if (_uiState.value.connectionState != ConnectionState.CONNECTED) return
        if (!transport.isMock) {
            appendLog(
                LogCategory.SAFETY,
                "Live motor pulse test disabled",
                "The controller does not issue automatic motor-test pulses to real hardware."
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
            if (transport.isMock) "Simulated speed cap updated" else "P6 PWM command level updated"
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

    fun setObstacleSafetyEnabled(enabled: Boolean) {
        val before = _uiState.value
        if (before.settings.obstacleSafetyEnabled == enabled) return

        _uiState.update {
            it.copy(
                settings = it.settings.copy(obstacleSafetyEnabled = enabled),
                isObstacleDetected = if (enabled) it.isObstacleDetected else false
            )
        }
        appendLog(
            LogCategory.SAFETY,
            if (enabled) "Automatic obstacle interlock enabled" else "Automatic obstacle interlock disabled",
            if (enabled) "P6 will block forward drive at 25 cm or less. Reverse remains available."
            else "P6 clears the forward lock immediately; motors remain stopped until a fresh drive command is issued."
        )

        if (!transport.isMock &&
            before.connectionState == ConnectionState.CONNECTED &&
            before.isProtocolReady &&
            before.isObstacleSafetySupported
        ) {
            sendV2Frame(v2Codec.encode(OutboundIntent.ObstacleSafety(enabled)))
        }
    }

    fun updateLanguage(language: AppLanguage) {
        _uiState.update {
            it.copy(settings = it.settings.copy(language = language))
        }
    }



    fun resetSettings() {
        val before = _uiState.value
        val defaults = DriveSettings()
        _uiState.update {
            it.copy(settings = defaults, isObstacleDetected = false)
        }
        if (!transport.isMock && before.settings.obstacleSafetyEnabled &&
            before.connectionState == ConnectionState.CONNECTED &&
            before.isProtocolReady && before.isObstacleSafetySupported
        ) {
            sendV2Frame(v2Codec.encode(OutboundIntent.ObstacleSafety(false)))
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
    private fun sendV2Frame(frame: String) {
        val generation = connectionGeneration
        viewModelScope.launch {
            runCatching {
                writeV2Frame(expectedGeneration = generation) { frame }
            }.onSuccess { sentFrame ->
                if (sentFrame != null) recordV2FrameSent()
            }.onFailure { err ->
                appendLog(LogCategory.ERROR, "P6 write failed", err.message)
            }
        }
    }

    private fun sendV2SequencedFrame(
        deferIfDrivePending: Boolean = false,
        intentFactory: (Int) -> OutboundIntent
    ) {
        val generation = connectionGeneration
        viewModelScope.launch {
            runCatching {
                writeV2Frame(
                    requireProtocolReady = true,
                    expectedGeneration = generation,
                    deferIfDrivePending = deferIfDrivePending
                ) {
                    v2Codec.encode(intentFactory(nextSeq()))
                }
            }.onSuccess { sentFrame ->
                if (sentFrame != null) recordV2FrameSent()
            }.onFailure { err ->
                appendLog(LogCategory.ERROR, "P6 write failed", err.message)
            }
        }
    }

    /**
     * SoftwareSerial is half-duplex. Keep a quiet interval between every
     * host frame (CMD, PING, HELLO or STOP), not just non-zero drive updates,
     * so the UNO can finish its ACK/PONG before the next host bytes arrive.
     * Sequence allocation and the physical write share the same mutex.
     */
    private suspend fun writeV2Frame(
        requireProtocolReady: Boolean = false,
        expectedGeneration: Long? = null,
        expectedDriveGeneration: Long? = null,
        deferIfDrivePending: Boolean = false,
        frameFactory: () -> String
    ): String? {
        while (true) {
            if (deferIfDrivePending && driveCommandPending) {
                delay(8L)
                continue
            }

            var retryAfterMs: Long? = null
            var invalidated = false
            val sentFrame = transportWriteMutex.withLock {
                if (expectedGeneration != null && (expectedGeneration != connectionGeneration ||
                        _uiState.value.connectionState != ConnectionState.CONNECTED)
                ) {
                    invalidated = true
                    return@withLock null
                }
                if (expectedDriveGeneration != null && expectedDriveGeneration != driveGeneration) {
                    invalidated = true
                    return@withLock null
                }
                if (requireProtocolReady &&
                    (_uiState.value.connectionState != ConnectionState.CONNECTED ||
                        !_uiState.value.isProtocolReady)
                ) {
                    invalidated = true
                    return@withLock null
                }
                if (deferIfDrivePending && driveCommandPending) {
                    retryAfterMs = 8L
                    return@withLock null
                }

                val nowMs = System.nanoTime() / 1_000_000L
                val waitMs = v2FrameWritePacer.delayBeforeNextWriteMs(nowMs)
                if (waitMs > 0L) {
                    retryAfterMs = waitMs
                    return@withLock null
                }

                val frame = frameFactory()
                transport.send(frame)
                v2FrameWritePacer.markSent(System.nanoTime() / 1_000_000L)
                frame
            }

            if (sentFrame != null) return sentFrame
            if (invalidated) return null
            delay(retryAfterMs ?: 1L)
        }
    }

    private suspend fun writeLatestDriveCommand(initial: PendingDriveCommand): String? {
        var pending = initial
        fun isCurrent(item: PendingDriveCommand): Boolean =
            item.connectionGeneration == connectionGeneration &&
                item.driveGeneration == driveGeneration &&
                _uiState.value.connectionState == ConnectionState.CONNECTED &&
                _uiState.value.isProtocolReady

        while (true) {
            var retryAfterMs: Long? = null
            var invalidated = false
            val sentFrame = transportWriteMutex.withLock {
                if (!isCurrent(pending)) {
                    invalidated = true
                    return@withLock null
                }

                val waitMs = v2FrameWritePacer.delayBeforeNextWriteMs(System.nanoTime() / 1_000_000L)
                if (waitMs > 0L) {
                    retryAfterMs = waitMs
                    return@withLock null
                }

                if (!isCurrent(pending)) {
                    invalidated = true
                    return@withLock null
                }

                val frame = v2Codec.encode(OutboundIntent.Drive(nextSeq(), pending.command))
                transport.send(frame)
                lastP6DriveCommand = pending.command
                lastP6DriveSentAtMs = System.currentTimeMillis()
                v2FrameWritePacer.markSent(System.nanoTime() / 1_000_000L)
                frame
            }

            if (sentFrame != null) return sentFrame
            if (invalidated) return null
            delay(retryAfterMs ?: 1L)
        }
    }

    private fun recordV2FrameSent() {
        _uiState.update {
            it.copy(diagnostics = it.diagnostics.copy(
                framesSent = it.diagnostics.framesSent + 1
            ))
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
        batteryPollJob?.cancel()
        distancePollJob?.cancel()
        autoReconnectJob?.cancel()
        negotiationTimeoutJob?.cancel()
        hornPulseJob?.cancel()
        driveWriterJob?.cancel()
        latestDriveCommands.close()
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
