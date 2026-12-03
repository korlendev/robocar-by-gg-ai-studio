package com.robocar.controller

import com.robocar.controller.domain.model.DriveButton
import com.robocar.controller.domain.model.DriveButtonVector
import com.robocar.controller.domain.model.DriveVector
import org.junit.Assert.assertEquals
import org.junit.Test

class FourDirectionDriveButtonsTest {

    @Test
    fun eachButtonMapsToItsOwnDirection() {
        assertEquals(DriveVector(0f, 1f), DriveButtonVector.fromPressed(setOf(DriveButton.FORWARD)))
        assertEquals(DriveVector(0f, -1f), DriveButtonVector.fromPressed(setOf(DriveButton.REVERSE)))
        assertEquals(DriveVector(-1f, 0f), DriveButtonVector.fromPressed(setOf(DriveButton.LEFT)))
        assertEquals(DriveVector(1f, 0f), DriveButtonVector.fromPressed(setOf(DriveButton.RIGHT)))
    }

    @Test
    fun perpendicularButtonsCanBePressedTogether() {
        assertEquals(
            DriveVector(-1f, 1f),
            DriveButtonVector.fromPressed(setOf(DriveButton.FORWARD, DriveButton.LEFT))
        )
    }

    @Test
    fun releasingOneButtonKeepsTheOtherPressedDirection() {
        val stillPressed = setOf(DriveButton.FORWARD)
        assertEquals(
            DriveVector(0f, 1f),
            DriveButtonVector.fromPressed(stillPressed)
        )
    }

    @Test
    fun opposingButtonsCancelOnTheirAxis() {
        assertEquals(
            DriveVector(0f, 0f),
            DriveButtonVector.fromPressed(setOf(DriveButton.FORWARD, DriveButton.REVERSE))
        )
    }
}
