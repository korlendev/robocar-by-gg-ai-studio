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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

/**
 * Native Android Bluetooth Classic RFCOMM/SPP transport for HC-05 modules.
 * Socket lifecycle operations and frame writes are serialized so rapid taps,
 * reconnects and reader shutdown cannot race over the active socket.
 */
class AndroidClassicBluetoothTransport(
    private val context: Context
) : BluetoothTransport {

    companion object {
        // Well-known Bluetooth Serial Port Profile (SPP) UUID
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val CONNECTION_TIMEOUT_MS = 15_000L
        private const val MAX_INBOUND_LINE_LENGTH = 79
    }

    override val transportName: String = "Android Bluetooth Classic (RFCOMM/SPP)"
    override val isMock: Boolean = false

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var closed = false
    private val socketOperationMutex = Mutex()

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
        if (closed) return@withContext emptyList()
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
        // Reserve and publish the candidate socket under the mutex, but never hold
        // the mutex during BluetoothSocket.connect(): disconnect() must be able
        // to close a pending socket and cancel a stalled RFCOMM attempt.
        val (rfcommSocket, info) = socketOperationMutex.withLock {
            check(!closed) { "Bluetooth transport is closed." }
            check(
                _connectionState.value != ConnectionState.CONNECTING &&
                    _connectionState.value != ConnectionState.CONNECTED
            ) { "A Bluetooth connection is already active or connecting." }

            if (!hasConnectPermission()) {
                throw SecurityException("BLUETOOTH_CONNECT permission is required.")
            }
            val btAdapter = adapter ?: throw IllegalStateException("Bluetooth not supported")
            if (!btAdapter.isEnabled) {
                throw IllegalStateException("Bluetooth adapter is turned off")
            }

            // A previous ERROR state may leave no live socket; clear any stale
            // references before starting a fresh attempt.
            cleanupSocketLocked()

            val remoteDevice = btAdapter.getRemoteDevice(deviceAddress)
            val deviceInfo = BluetoothDeviceInfo(
                id = remoteDevice.address,
                name = remoteDevice.name ?: remoteDevice.address,
                address = remoteDevice.address
            )
            val candidateSocket = remoteDevice.createRfcommSocketToServiceRecord(SPP_UUID)

            socket = candidateSocket
            outputStream = null
            _connectionState.value = ConnectionState.CONNECTING
            _connectedDevice.value = deviceInfo
            _events.emit(
                TransportEvent.StateChanged(
                    ConnectionState.CONNECTING,
                    deviceInfo,
                    "Connecting RFCOMM SPP socket..."
                )
            )
            candidateSocket to deviceInfo
        }

        // Android's blocking connect() has no timeout parameter. A separate
        // watchdog closes the candidate socket after 15 seconds, which unblocks
        // connect() and leaves the transport in a visible ERROR state.
        val timeoutJob = scope.launch {
            delay(CONNECTION_TIMEOUT_MS)
            socketOperationMutex.withLock {
                if (socket === rfcommSocket &&
                    _connectionState.value == ConnectionState.CONNECTING
                ) {
                    cleanupSocketLocked(expectedSocket = rfcommSocket)
                    _connectionState.value = ConnectionState.ERROR
                    _connectedDevice.value = null
                    val message = "RFCOMM connection timed out after ${CONNECTION_TIMEOUT_MS / 1000} seconds."
                    _events.emit(
                        TransportEvent.StateChanged(ConnectionState.ERROR, info, message)
                    )
                }
            }
        }

        try {
            // Intentionally outside socketOperationMutex so user cancellation,
            // Activity teardown, and the timeout watchdog can close this socket.
            rfcommSocket.connect()

            socketOperationMutex.withLock {
                // A disconnect or timeout may have invalidated this attempt
                // while the blocking connect call was returning.
                if (closed || socket !== rfcommSocket ||
                    _connectionState.value != ConnectionState.CONNECTING
                ) {
                    throw CancellationException("Bluetooth connection attempt was cancelled.")
                }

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
            }
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                socketOperationMutex.withLock {
                    if (socket === rfcommSocket) {
                        cleanupSocketLocked(expectedSocket = rfcommSocket)
                        if (_connectionState.value == ConnectionState.CONNECTING) {
                            _connectionState.value = ConnectionState.DISCONNECTED
                            _connectedDevice.value = null
                            _events.emit(
                                TransportEvent.StateChanged(
                                    ConnectionState.DISCONNECTED,
                                    info,
                                    "Connection attempt cancelled"
                                )
                            )
                        }
                    }
                }
            }
            throw cancelled
        } catch (error: Exception) {
            val stateAfterFailure = socketOperationMutex.withLock {
                if (socket === rfcommSocket) {
                    cleanupSocketLocked(expectedSocket = rfcommSocket)
                    if (_connectionState.value == ConnectionState.CONNECTING) {
                        _connectionState.value = ConnectionState.ERROR
                        _connectedDevice.value = null
                        val message = error.message ?: "RFCOMM connect failed"
                        _events.emit(
                            TransportEvent.StateChanged(ConnectionState.ERROR, info, message)
                        )
                    }
                }
                _connectionState.value
            }

            // A deliberate disconnect closes the pending socket. Treat its
            // resulting IOException as cancellation, not as a connection fault.
            if (closed || stateAfterFailure == ConnectionState.DISCONNECTED) {
                throw CancellationException("Bluetooth connection attempt was cancelled.")
            }
            throw error
        } finally {
            timeoutJob.cancel()
        }
    }

    private fun startReaderLoop(activeSocket: BluetoothSocket, info: BluetoothDeviceInfo) {
        readerJob?.cancel()
        readerJob = scope.launch {
            // Read bytes directly instead of InputStreamReader's replacement
            // behavior: P6 protocol frames are printable ASCII only.
            val lineBuffer = ByteArray(MAX_INBOUND_LINE_LENGTH)
            var lineLength = 0
            var droppingLine = false
            var firstInvalidByte = -1
            var readFailure: String? = null

            try {
                val input = activeSocket.inputStream
                while (isActive) {
                    val next = input.read()
                    if (next < 0) break

                    when (next) {
                        '\r'.code -> Unit
                        '\n'.code -> {
                            if (droppingLine) {
                                val reason = if (firstInvalidByte >= 0) {
                                    "Discarded non-ASCII RFCOMM frame (first invalid byte 0x${firstInvalidByte.toString(16).uppercase().padStart(2, '0')})."
                                } else {
                                    "Discarded overlong RFCOMM frame (maximum $MAX_INBOUND_LINE_LENGTH ASCII bytes)."
                                }
                                _events.emit(TransportEvent.Error(reason))
                            } else if (lineLength > 0) {
                                val line = String(lineBuffer, 0, lineLength, Charsets.US_ASCII)
                                _events.emit(TransportEvent.LineReceived("$line\n"))
                            }
                            lineLength = 0
                            droppingLine = false
                            firstInvalidByte = -1
                        }
                        else -> {
                            if (droppingLine) continue
                            if (next !in 0x20..0x7E) {
                                droppingLine = true
                                firstInvalidByte = next
                            } else if (lineLength >= lineBuffer.size) {
                                droppingLine = true
                                firstInvalidByte = -1
                            } else {
                                lineBuffer[lineLength++] = next.toByte()
                            }
                        }
                    }
                }
            } catch (e: IOException) {
                if (isActive) readFailure = e.message ?: "stream interrupted"
            } finally {
                // Publish one terminal event with the real socket failure reason.
                // Emitting both Error and StateChanged created duplicate log rows.
                if (isActive) {
                    socketOperationMutex.withLock {
                        if (socket === activeSocket &&
                            _connectionState.value == ConnectionState.CONNECTED
                        ) {
                            cleanupSocketLocked(expectedSocket = activeSocket, cancelReader = false)
                            val terminalState = if (readFailure == null) {
                                ConnectionState.DISCONNECTED
                            } else {
                                ConnectionState.ERROR
                            }
                            _connectionState.value = terminalState
                            _connectedDevice.value = null
                            _events.emit(
                                TransportEvent.StateChanged(
                                    terminalState,
                                    info,
                                    readFailure?.let { "RFCOMM read failed: $it" }
                                        ?: "Remote HC-05 closed the RFCOMM stream"
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    override suspend fun disconnect(reason: String) = withContext(Dispatchers.IO) {
        socketOperationMutex.withLock {
            val previous = _connectedDevice.value
            cleanupSocketLocked()
            _connectionState.value = ConnectionState.DISCONNECTED
            _connectedDevice.value = null
            _events.emit(
                TransportEvent.StateChanged(ConnectionState.DISCONNECTED, previous, reason)
            )
        }
    }

    override suspend fun send(frame: String) = withContext(Dispatchers.IO) {
        require(V2FrameValidator.isValid(frame)) {
            "Rejected outbound frame: expected one printable-ASCII line ending in LF"
        }

        val writeFailure: IOException? = socketOperationMutex.withLock {
            val activeSocket = socket
            val stream = outputStream
            if (activeSocket == null || !activeSocket.isConnected || stream == null) {
                throw IllegalStateException("Cannot write: RFCOMM socket is not connected")
            }
            try {
                // P6 is ASCII-only; never pass a UTF-8 multi-byte character to SoftwareSerial.
                stream.write(frame.toByteArray(Charsets.US_ASCII))
                stream.flush()
                null
            } catch (error: IOException) {
                error
            }
        }

        if (writeFailure != null) {
            _events.emit(TransportEvent.Error(writeFailure.message ?: "RFCOMM write failed"))
            disconnect("Write failure")
            throw writeFailure
        }
    }

    /** Must be called while socketOperationMutex is held, except during final close(). */
    private fun cleanupSocketLocked(
        expectedSocket: BluetoothSocket? = null,
        cancelReader: Boolean = true
    ) {
        val active = socket
        if (expectedSocket != null && active !== expectedSocket) return

        val activeReader = readerJob
        readerJob = null
        if (cancelReader) activeReader?.cancel()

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
        // close() is synchronous and may run while connect() is blocked. Close
        // the published candidate without waiting for its operation mutex.
        closed = true
        scope.cancel()
        readerJob?.cancel()
        readerJob = null

        val activeOutput = outputStream
        val activeSocket = socket
        outputStream = null
        socket = null

        try {
            activeOutput?.close()
        } catch (_: IOException) {
        }
        try {
            activeSocket?.close()
        } catch (_: IOException) {
        }
    }
}
