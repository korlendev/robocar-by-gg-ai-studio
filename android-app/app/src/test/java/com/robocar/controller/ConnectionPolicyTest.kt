package com.robocar.controller

import com.robocar.controller.bluetooth.ConnectionPolicy
import com.robocar.controller.domain.model.ConnectionState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionPolicyTest {
    @Test
    fun connectionCanStartOnlyWhenNoSocketTransitionIsActive() {
        assertTrue(ConnectionPolicy.canStartConnection(ConnectionState.DISCONNECTED))
        assertTrue(ConnectionPolicy.canStartConnection(ConnectionState.ERROR))
        assertFalse(ConnectionPolicy.canStartConnection(ConnectionState.CONNECTING))
        assertFalse(ConnectionPolicy.canStartConnection(ConnectionState.CONNECTED))
    }

    @Test
    fun connectingDeviceCanBeCancelledButOtherDevicesCannotBeSelected() {
        assertFalse(ConnectionPolicy.canStartConnection(ConnectionState.CONNECTING))
        assertTrue(
            ConnectionPolicy.isCurrentDevice(
                ConnectionState.CONNECTING,
                "00:11:22:33:44:55",
                "00:11:22:33:44:55"
            )
        )
        assertFalse(
            ConnectionPolicy.isCurrentDevice(
                ConnectionState.CONNECTING,
                "00:11:22:33:44:55",
                "AA:BB:CC:DD:EE:FF"
            )
        )
    }

    @Test
    fun activeDeviceGetsDisconnectActionOrConnectCancellationAction() {
        assertTrue(
            ConnectionPolicy.isCurrentDevice(
                ConnectionState.CONNECTED,
                "00:11:22:33:44:55",
                "00:11:22:33:44:55"
            )
        )
        assertFalse(
            ConnectionPolicy.isCurrentDevice(
                ConnectionState.CONNECTED,
                "00:11:22:33:44:55",
                "AA:BB:CC:DD:EE:FF"
            )
        )
        assertTrue(
            ConnectionPolicy.isCurrentDevice(
                ConnectionState.CONNECTING,
                "00:11:22:33:44:55",
                "00:11:22:33:44:55"
            )
        )
    }
}
