package com.robocar.controller.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.robocar.controller.domain.model.BluetoothDeviceInfo
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.protocol.V2FrameValidator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID

/**
 * Native Android Bluetooth Classic RFCOMM/SPP transport for HC-05 modules.
 * All blocking socket operations execute strictly on Dispatchers.IO.
 */
class AndroidClassicBluetoothTransport(
    private val context: Context
) : BluetoothTransport {

    companion object {
        // Well-known Bluetooth Serial Port Profile (SPP) UUID
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    override val transportName: String = "Android Bluetooth Classic (RFCOMM/SPP)"
    override val isMock: Boolean = false

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BluetoothDeviceInfo?>(null)
    override val connectedDevice: StateFlow<BluetoothDeviceInfo?> = _connectedDevice.asStateFlow()

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 64)
    override val events: Flow<TransportEvent> = _events.asSharedFlow()

    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var outputStream: OutputStream? = null
    private var readerJob: Job? = null

    private fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun getPairedDevices(): List<BluetoothDeviceInfo> = withContext(Dispatchers.IO) {
        val btAdapter = adapter ?: return@withContext emptyList()
        if (!btAdapter.isEnabled || !hasConnectPermission()) {
            return@withContext emptyList()
        }
        btAdapter.bondedDevices
            ?.filter { it.type != BluetoothDevice.DEVICE_TYPE_LE }
            ?.map { device ->
                BluetoothDeviceInfo(
                    id = device.address,
                    name = device.name ?: "Unnamed Classic BT",
                    address = device.address,
                    bonded = true,
                    sppSupported = true
                )
            }
            ?.sortedBy { it.name }
            ?: emptyList()
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(deviceAddress: String) = withContext(Dispatchers.IO) {
        if (!hasConnectPermission()) {
            val message = "BLUETOOTH_CONNECT permission is required."
            _events.emit(TransportEvent.Error(message))
            throw SecurityException(message)
        }
        val btAdapter = adapter ?: throw IllegalStateException("Bluetooth not supported")
        if (!btAdapter.isEnabled) {
            throw IllegalStateException("Bluetooth adapter is turned off")
        }

        cleanupSocket()

        val remoteDevice = btAdapter.getRemoteDevice(deviceAddress)
        val info = BluetoothDeviceInfo(
            id = remoteDevice.address,
            name = remoteDevice.name ?: remoteDevice.address,
            address = remoteDevice.address
        )

        _connectionState.value = ConnectionState.CONNECTING
        _connectedDevice.value = info
        _events.emit(
            TransportEvent.StateChanged(
                ConnectionState.CONNECTING,
                info,
                "Connecting RFCOMM SPP socket..."
            )
        )

        try {
            // Paired-device SPP only; this app does not initiate discovery scans.
            val rfcommSocket = remoteDevice.createRfcommSocketToServiceRecord(SPP_UUID)
            rfcommSocket.connect()

            socket = rfcommSocket
            outputStream = rfcommSocket.outputStream

            _connectionState.value = ConnectionState.CONNECTED
            _connectedDevice.value = info
            _events.emit(
                TransportEvent.StateChanged(
                    ConnectionState.CONNECTED,
                    info,
                    "RFCOMM SPP connected (${info.address})"
                )
            )

            startReaderLoop(rfcommSocket, info)
        } catch (e: IOException) {
            cleanupSocket()
            _connectionState.value = ConnectionState.ERROR
            _connectedDevice.value = null
            val message = e.message ?: "RFCOMM connect failed"
            _events.emit(TransportEvent.Error(message))
            _events.emit(
                TransportEvent.StateChanged(ConnectionState.DISCONNECTED, info, message)
            )
            throw e
        }
    }

    private fun startReaderLoop(activeSocket: BluetoothSocket, info: BluetoothDeviceInfo) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(activeSocket.inputStream))
                while (isActive && activeSocket.isConnected) {
                    val line = reader.readLine() ?: break
                    _events.emit(TransportEvent.LineReceived("$line\n"))
                }
            } catch (e: IOException) {
                if (isActive) {
                    _events.emit(
                        TransportEvent.Error(e.message ?: "RFCOMM read stream interrupted")
                    )
                }
            } finally {
                // Prevent an old reader from closing a newer socket after a rapid reconnect.
                if (socket === activeSocket &&
                    _connectionState.value == ConnectionState.CONNECTED
                ) {
                    cleanupSocket(expectedSocket = activeSocket)
                    _connectionState.value = ConnectionState.DISCONNECTED
                    _connectedDevice.value = null
                    _events.emit(
                        TransportEvent.StateChanged(
                            ConnectionState.DISCONNECTED,
                            info,
                            "RFCOMM link closed"
                        )
                    )
                }
            }
        }
    }

    override suspend fun disconnect(reason: String) = withContext(Dispatchers.IO) {
        val previous = _connectedDevice.value
        cleanupSocket()
        _connectionState.value = ConnectionState.DISCONNECTED
        _connectedDevice.value = null
        _events.emit(
            TransportEvent.StateChanged(ConnectionState.DISCONNECTED, previous, reason)
        )
    }

    override suspend fun send(frame: String) = withContext(Dispatchers.IO) {
        require(V2FrameValidator.isValid(frame)) {
            "Rejected outbound frame: expected one printable-ASCII line ending in LF"
        }
        val stream = outputStream
            ?: throw IllegalStateException("Cannot write: RFCOMM socket is not connected")
        try {
            // P6 is ASCII-only; never pass a UTF-8 multi-byte character to SoftwareSerial.
            stream.write(frame.toByteArray(Charsets.US_ASCII))
            stream.flush()
        } catch (e: IOException) {
            _events.emit(TransportEvent.Error(e.message ?: "RFCOMM write failed"))
            disconnect("Write failure")
            throw e
        }
    }

    private fun cleanupSocket(expectedSocket: BluetoothSocket? = null) {
        val active = socket
        if (expectedSocket != null && active !== expectedSocket) return

        readerJob?.cancel()
        readerJob = null
        try {
            outputStream?.close()
        } catch (_: IOException) {
        }
        outputStream = null
        try {
            active?.close()
        } catch (_: IOException) {
        }
        if (socket === active) socket = null
    }

    override fun close() {
        cleanupSocket()
        scope.cancel()
    }
}
