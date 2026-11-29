package com.robocar.controller.bluetooth

import com.robocar.controller.domain.model.BluetoothDeviceInfo
import com.robocar.controller.domain.model.ConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MockBluetoothTransport : BluetoothTransport {
    override val transportName: String = "MockTransport (HC-05 SPP Simulation)"
    override val isMock: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BluetoothDeviceInfo?>(null)
    override val connectedDevice: StateFlow<BluetoothDeviceInfo?> = _connectedDevice.asStateFlow()

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 64)
    override val events: Flow<TransportEvent> = _events.asSharedFlow()

    private val pairedDevices = listOf(
        BluetoothDeviceInfo(
            id = "demo-hc05-robocar",
            name = "DEMO HC-05-ROBOCAR (Simulated)",
            address = "98:D3:31:F6:42:1A",
            bonded = false,
            sppSupported = false,
            isDemo = true
        ),
        BluetoothDeviceInfo(
            id = "demo-hc05-bench",
            name = "DEMO HC-05-BENCH-02 (Simulated)",
            address = "00:21:13:05:B8:9C",
            bonded = false,
            sppSupported = false,
            isDemo = true
        ),
        BluetoothDeviceInfo(
            id = "demo-linvor-car",
            name = "DEMO LINVOR-CHASSIS (Simulated)",
            address = "20:16:08:12:7E:04",
            bonded = false,
            sppSupported = false,
            isDemo = true
        )
    )

    override suspend fun getPairedDevices(): List<BluetoothDeviceInfo> = pairedDevices

    override suspend fun connect(deviceAddress: String) {
        val target = pairedDevices.find { it.address == deviceAddress }
            ?: throw IllegalArgumentException("Demo device $deviceAddress not found")

        _connectionState.value = ConnectionState.CONNECTING
        _connectedDevice.value = target
        _events.emit(
            TransportEvent.StateChanged(
                ConnectionState.CONNECTING,
                target,
                "MOCK MODE: Starting simulated demo link (no real HC-05)..."
            )
        )

        delay(280)
        _connectionState.value = ConnectionState.CONNECTED
        _connectedDevice.value = target
        _events.emit(
            TransportEvent.StateChanged(
                ConnectionState.CONNECTED,
                target,
                "MOCK MODE: Demo preview link active (no real Bluetooth connection)"
            )
        )
    }

    override suspend fun disconnect(reason: String) {
        val previous = _connectedDevice.value
        _connectionState.value = ConnectionState.DISCONNECTED
        _connectedDevice.value = null
        _events.emit(
            TransportEvent.StateChanged(ConnectionState.DISCONNECTED, previous, reason)
        )
    }

    override suspend fun send(frame: String) {
        if (_connectionState.value != ConnectionState.CONNECTED) {
            throw IllegalStateException("Transport is disconnected")
        }
        val clean = frame.replace("\r", "").trim()
        val parts = clean.split(',')
        scope.launch {
            delay(if (parts[0] == "STOP") 10L else 22L)
            if (_connectionState.value != ConnectionState.CONNECTED) return@launch
            when (parts[0]) {
                "HELLO" -> _events.emit(TransportEvent.LineReceived("READY,ROBOCAR,1\n"))
                "CMD" -> parts.getOrNull(1)?.let { seq ->
                    _events.emit(TransportEvent.LineReceived("ACK,$seq\n"))
                }
                "PING" -> parts.getOrNull(1)?.let { seq ->
                    _events.emit(TransportEvent.LineReceived("PONG,$seq\n"))
                }
                "STOP" -> _events.emit(TransportEvent.LineReceived("STAT,mock-v0.3,0,0,OK\n"))
            }
        }
    }

    override fun close() {
        scope.cancel()
    }
}
