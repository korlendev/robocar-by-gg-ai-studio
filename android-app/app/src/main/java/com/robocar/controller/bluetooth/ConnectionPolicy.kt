package com.robocar.controller.bluetooth

import com.robocar.controller.domain.model.ConnectionState

/**
 * Single source of truth for the HC-05 picker connection rules. A live socket
 * must be explicitly disconnected before another device can be selected.
 */
object ConnectionPolicy {
    fun canStartConnection(state: ConnectionState): Boolean =
        state == ConnectionState.DISCONNECTED || state == ConnectionState.ERROR

    fun isCurrentDevice(
        state: ConnectionState,
        activeAddress: String?,
        candidateAddress: String
    ): Boolean =
        (state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING) &&
            activeAddress == candidateAddress
}
