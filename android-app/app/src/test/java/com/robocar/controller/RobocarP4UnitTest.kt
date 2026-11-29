package com.robocar.controller

import com.robocar.controller.domain.drive.DriveMixer
import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.domain.model.DpadDirection
import com.robocar.controller.domain.model.DriveVector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RobocarDriveMixerUnitTest {

    @Test
    fun idleAndDeadzoneInputsProduceZeroOutput() {
        val idle = DriveMixer.mix(
            DriveVector(0f, 0f),
            speedPercent = 50,
            profileCapPercent = 100,
            trimOffset = 0
        )
        assertEquals(DifferentialCommand(0, 0), idle)

        val deadzone = DriveMixer.applyDeadzone(DriveVector(0.04f, 0.03f))
        assertEquals(0f, deadzone.x, 0.0001f)
        assertEquals(0f, deadzone.y, 0.0001f)
    }

    @Test
    fun forwardAndReverseCommandsHaveMatchingSigns() {
        val forward = DriveMixer.mix(
            DriveVector(0f, 1f),
            speedPercent = 100,
            profileCapPercent = 100,
            trimOffset = 0
        )
        val reverse = DriveMixer.mix(
            DriveVector(0f, -1f),
            speedPercent = 100,
            profileCapPercent = 100,
            trimOffset = 0
        )

        assertEquals(DifferentialCommand(255, 255), forward)
        assertEquals(DifferentialCommand(-255, -255), reverse)
    }

    @Test
    fun steeringProducesDifferentialLeftAndRightCommands() {
        val right = DriveMixer.mix(
            DriveVector(1f, 0f),
            speedPercent = 100,
            profileCapPercent = 100,
            trimOffset = 0
        )
        val left = DriveMixer.mix(
            DriveVector(-1f, 0f),
            speedPercent = 100,
            profileCapPercent = 100,
            trimOffset = 0
        )

        assertEquals(DifferentialCommand(255, -255), right)
        assertEquals(DifferentialCommand(-255, 255), left)
    }

    @Test
    fun driveOutputIsClampedToFirmwarePwmRange() {
        val command = DriveMixer.mix(
            DriveVector(1f, 1f),
            speedPercent = 250,
            profileCapPercent = 150,
            trimOffset = 30
        )

        assertTrue(command.left in -255..255)
        assertTrue(command.right in -255..255)
        assertTrue(command.left > 0)
        assertTrue(command.right >= 0)
    }

    @Test
    fun directionVectorsMapForwardBackwardAndIdle() {
        assertEquals(DriveVector(0f, 1f), DriveMixer.directionToVector(DpadDirection.FORWARD))
        assertEquals(DriveVector(0f, -1f), DriveMixer.directionToVector(DpadDirection.BACKWARD))
        assertEquals(DriveVector(0f, 0f), DriveMixer.directionToVector(DpadDirection.IDLE))
    }
}
