package com.robocar.controller.domain.drive

import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.domain.model.DpadDirection
import com.robocar.controller.domain.model.DriveVector
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

object DriveMixer {
    const val MAX_COMMAND_MAGNITUDE = 255
    const val DEFAULT_DEADZONE = 0.08f

    fun applyDeadzone(
        vector: DriveVector,
        deadzone: Float = DEFAULT_DEADZONE
    ): DriveVector {
        val safeDeadzone = deadzone.coerceIn(0f, 0.5f)
        val magnitude = hypot(vector.x.toDouble(), vector.y.toDouble()).toFloat()
        if (magnitude <= safeDeadzone) {
            return DriveVector(0f, 0f)
        }
        if (magnitude > 1f) {
            return DriveVector(vector.x / magnitude, vector.y / magnitude)
        }
        val scaled = (magnitude - safeDeadzone) / (1f - safeDeadzone)
        val ratio = scaled / magnitude
        return DriveVector(
            x = (vector.x * ratio).coerceIn(-1f, 1f),
            y = (vector.y * ratio).coerceIn(-1f, 1f)
        )
    }

    fun directionToVector(direction: DpadDirection): DriveVector = when (direction) {
        DpadDirection.FORWARD -> DriveVector(0f, 1f)
        DpadDirection.BACKWARD -> DriveVector(0f, -1f)
        DpadDirection.LEFT -> DriveVector(-1f, 0f)
        DpadDirection.RIGHT -> DriveVector(1f, 0f)
        DpadDirection.FORWARD_LEFT -> DriveVector(-0.65f, 0.75f)
        DpadDirection.FORWARD_RIGHT -> DriveVector(0.65f, 0.75f)
        DpadDirection.BACKWARD_LEFT -> DriveVector(-0.65f, -0.75f)
        DpadDirection.BACKWARD_RIGHT -> DriveVector(0.65f, -0.75f)
        DpadDirection.IDLE -> DriveVector(0f, 0f)
    }

    fun mix(
        rawVector: DriveVector,
        speedPercent: Int,
        profileCapPercent: Int,
        trimOffset: Int,
        deadzone: Float = DEFAULT_DEADZONE
    ): DifferentialCommand {
        val vector = applyDeadzone(rawVector, deadzone)
        if (vector.x == 0f && vector.y == 0f) {
            return DifferentialCommand(0, 0)
        }

        val speedFactor = speedPercent.coerceIn(0, 100) / 100f
        val capFactor = profileCapPercent.coerceIn(10, 100) / 100f
        val effectiveScale = speedFactor * capFactor
        if (effectiveScale == 0f) {
            return DifferentialCommand(0, 0)
        }

        val rawLeft = (vector.y + vector.x).coerceIn(-1f, 1f)
        val rawRight = (vector.y - vector.x).coerceIn(-1f, 1f)

        val clampedTrim = trimOffset.coerceIn(-30, 30)
        val leftTrimScale = if (clampedTrim < 0) 1f - abs(clampedTrim) / 100f else 1f
        val rightTrimScale = if (clampedTrim > 0) 1f - clampedTrim / 100f else 1f

        val left = (rawLeft * effectiveScale * leftTrimScale * MAX_COMMAND_MAGNITUDE)
            .roundToInt()
            .coerceIn(-MAX_COMMAND_MAGNITUDE, MAX_COMMAND_MAGNITUDE)
        val right = (rawRight * effectiveScale * rightTrimScale * MAX_COMMAND_MAGNITUDE)
            .roundToInt()
            .coerceIn(-MAX_COMMAND_MAGNITUDE, MAX_COMMAND_MAGNITUDE)

        return DifferentialCommand(left = left, right = right)
    }
}
