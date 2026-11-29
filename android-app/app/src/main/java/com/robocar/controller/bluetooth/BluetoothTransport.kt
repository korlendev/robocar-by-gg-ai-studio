package com.robocar.controller.bluetooth

import com.robocar.controller.domain.model.BluetoothDeviceInfo
import com.robocar.controller.domain.model.ConnectionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface TransportEvent {
    data class StateChanged(
        val state: ConnectionState,
        val device: BluetoothDeviceInfo?,
        val reason: String? = null
    ) : TransportEvent

    data class LineReceived(val line: String) : TransportEvent
    data class Error(val message: String) : TransportEvent
}

/**
 * Replaceable transport abstraction for ROBOCAR Controller.
 * Swap MockBluetoothTransport with AndroidClassicBluetoothTransport for HC-05 hardware.
 */
interface BluetoothTransport {
    val transportName: String
    val isMock: Boolean
    val connectionState: StateFlow<ConnectionState>
    val connectedDevice: StateFlow<BluetoothDeviceInfo?>
    val events: Flow<TransportEvent>

    suspend fun getPairedDevices(): List<BluetoothDeviceInfo>
    suspend fun connect(deviceAddress: String)
    suspend fun disconnect(reason: String = "Disconnected by user")
    suspend fun send(frame: String)
    fun close()
}
