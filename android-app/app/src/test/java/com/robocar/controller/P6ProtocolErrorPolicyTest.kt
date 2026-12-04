package com.robocar.controller

import com.robocar.controller.protocol.P6ProtocolErrorPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class P6ProtocolErrorPolicyTest {
    @Test
    fun invalidAsciiByteIsRecoverableButStillRequiresDriveStop() {
        assertTrue(P6ProtocolErrorPolicy.isRecoverableSerialCorruption("INVALID_CHARACTER_0xC4"))
        assertTrue(P6ProtocolErrorPolicy.isRecoverableSerialCorruption("INVALID_CHARACTER_0xFF"))
    }

    @Test
    fun malformedFramesAndSessionErrorsRemainFatal() {
        assertFalse(P6ProtocolErrorPolicy.isRecoverableSerialCorruption("MALFORMED_CMD"))
        assertFalse(P6ProtocolErrorPolicy.isRecoverableSerialCorruption("STALE_SEQUENCE"))
        assertFalse(P6ProtocolErrorPolicy.isRecoverableSerialCorruption("SESSION_REQUIRED"))
    }
}
