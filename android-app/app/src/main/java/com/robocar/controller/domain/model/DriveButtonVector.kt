package com.robocar.controller.domain.model

enum class DriveButton {
    FORWARD,
    REVERSE,
    LEFT,
    RIGHT
}

object DriveButtonVector {
    fun fromPressed(pressed: Set<DriveButton>): DriveVector {
        val x = (if (DriveButton.RIGHT in pressed) 1f else 0f) -
            (if (DriveButton.LEFT in pressed) 1f else 0f)
        val y = (if (DriveButton.FORWARD in pressed) 1f else 0f) -
            (if (DriveButton.REVERSE in pressed) 1f else 0f)
        return DriveVector(
            x = x.coerceIn(-1f, 1f),
            y = y.coerceIn(-1f, 1f)
        )
    }
}
