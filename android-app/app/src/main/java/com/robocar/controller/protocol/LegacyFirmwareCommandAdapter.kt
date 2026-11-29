package com.robocar.controller.protocol

import com.robocar.controller.domain.model.DpadDirection
import com.robocar.controller.domain.model.DriveVector
import kotlin.math.abs

/**
 * Exact one-character command adapter for the installed RC Man legacy sketch.
 * The sketch reads one byte from HC-05 SoftwareSerial at 9600 baud.
 * Never send Draft v1 frames, commas, sequence numbers or line endings here.
 */
object LegacyFirmwareCommandAdapter {
    const val LABEL = "Legacy RC Man · single-character commands"

    fun encode(direction: DpadDirection): String = when (direction) {
        DpadDirection.FORWARD -> "F"
        DpadDirection.BACKWARD -> "B"
        DpadDirection.LEFT -> "L"
        DpadDirection.RIGHT -> "R"
        DpadDirection.FORWARD_LEFT -> "G"   // tien_trai()
        DpadDirection.FORWARD_RIGHT -> "I"  // tien_phai()
        DpadDirection.BACKWARD_LEFT -> "H"  // lui_trai()
        DpadDirection.BACKWARD_RIGHT -> "J" // lui_phai()
        DpadDirection.IDLE -> "S"
    }

    /** Converts a two-axis stick to the firmware's eight directions plus stop. */
    fun directionFor(vector: DriveVector, deadzone: Float = 0.18f): DpadDirection {
        val safeDeadzone = deadzone.coerceIn(0f, 0.5f)
        val x = vector.x.coerceIn(-1f, 1f)
        val y = vector.y.coerceIn(-1f, 1f)
        val hasX = abs(x) > safeDeadzone
        val hasY = abs(y) > safeDeadzone

        return when {
            !hasX && !hasY -> DpadDirection.IDLE
            hasY && !hasX -> if (y > 0f) DpadDirection.FORWARD else DpadDirection.BACKWARD
            hasX && !hasY -> if (x > 0f) DpadDirection.RIGHT else DpadDirection.LEFT
            x < 0f && y > 0f -> DpadDirection.FORWARD_LEFT
            x > 0f && y > 0f -> DpadDirection.FORWARD_RIGHT
            x < 0f && y < 0f -> DpadDirection.BACKWARD_LEFT
            else -> DpadDirection.BACKWARD_RIGHT
        }
    }
}
