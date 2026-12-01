package com.robocar.controller.protocol

/**
 * P6 frames are a strict, single-line printable-ASCII wire format.
 * Reject malformed payloads before they can reach Arduino SoftwareSerial.
 */
object V2FrameValidator {
    fun isValid(frame: String): Boolean {
        if (frame.length !in 6..80 || !frame.startsWith("rb2,") || !frame.endsWith('\n')) {
            return false
        }
        if (frame.count { it == '\n' } != 1) return false
        return frame.dropLast(1).all { it in ' '..'~' && it != '\r' }
    }
}
