package com.robocar.controller

import com.robocar.controller.domain.drive.DriveMixer
import com.robocar.controller.domain.model.DpadDirection
import com.robocar.controller.domain.model.DriveVector
import com.robocar.controller.protocol.InboundMessage
import com.robocar.controller.protocol.LegacyFirmwareCommandAdapter
import com.robocar.controller.protocol.LegacyFirmwareReference
import com.robocar.controller.protocol.OutboundIntent
import com.robocar.controller.protocol.SharedDraftProtocolCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RobocarP4UnitTest {

    @Test
    fun driveMixerProducesSymmetricForwardAndZeroIdle() {
        val idle = DriveMixer.mix(DriveVector(0f, 0f), speedPercent = 50, profileCapPercent = 100, trimOffset = 0)
        assertEquals(0, idle.left)
        assertEquals(0, idle.right)

        val forward = DriveMixer.mix(DriveVector(0f, 1f), speedPercent = 100, profileCapPercent = 100, trimOffset = 0)
        assertEquals(255, forward.left)
        assertEquals(255, forward.right)
    }

    @Test
    fun legacyAdapterEncodesAllNineExactOneByteCommands() {
        val expected = mapOf(
            DpadDirection.FORWARD to "F",
            DpadDirection.BACKWARD to "B",
            DpadDirection.LEFT to "L",
            DpadDirection.RIGHT to "R",
            DpadDirection.FORWARD_LEFT to "G",
            DpadDirection.FORWARD_RIGHT to "I",
            DpadDirection.BACKWARD_LEFT to "H",
            DpadDirection.BACKWARD_RIGHT to "J",
            DpadDirection.IDLE to "S"
        )
        expected.forEach { (direction, command) ->
            val encoded = LegacyFirmwareCommandAdapter.encode(direction)
            assertEquals(command, encoded)
            assertEquals(1, encoded.length)
        }
    }

    @Test
    fun legacyAdapterMapsStickVectorsToEightWayDirectionsAndDeadzoneStop() {
        assertEquals(DpadDirection.IDLE, LegacyFirmwareCommandAdapter.directionFor(DriveVector(0.1f, -0.1f)))
        assertEquals(DpadDirection.FORWARD, LegacyFirmwareCommandAdapter.directionFor(DriveVector(0f, 1f)))
        assertEquals(DpadDirection.RIGHT, LegacyFirmwareCommandAdapter.directionFor(DriveVector(1f, 0f)))
        assertEquals(DpadDirection.FORWARD_LEFT, LegacyFirmwareCommandAdapter.directionFor(DriveVector(-0.8f, 0.7f)))
        assertEquals(DpadDirection.BACKWARD_RIGHT, LegacyFirmwareCommandAdapter.directionFor(DriveVector(0.8f, -0.7f)))
    }

    @Test
    fun draftProtocolCodecRemainsDraftAndNotLegacyCompatible() {
        val codec = SharedDraftProtocolCodec()
        assertEquals("HELLO,1\n", codec.encode(OutboundIntent.Handshake(1)))
        assertEquals("STOP\n", codec.encode(OutboundIntent.Stop))

        val ready = codec.decodeLine("READY,ROBOCAR,1")
        assertTrue(ready is InboundMessage.Ready)

        assertFalse(LegacyFirmwareReference.IS_COMPATIBLE_WITH_SHARED_DRAFT_V1)
        assertEquals(150, LegacyFirmwareReference.FIXED_PWM_DUTY)
        assertEquals(listOf("F", "B", "L", "R", "I", "G", "J", "H", "S"), LegacyFirmwareReference.LEGACY_COMMAND_CHARS)
    }
}
