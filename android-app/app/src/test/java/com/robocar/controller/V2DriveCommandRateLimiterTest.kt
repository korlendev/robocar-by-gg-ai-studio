package com.robocar.controller

import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.protocol.V2DriveCommandRateLimiter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V2DriveCommandRateLimiterTest {

    @Test
    fun sendsFirstCommandImmediatelyAndCapsSubsequentUpdatesAt10Hz() {
        val limiter = V2DriveCommandRateLimiter()
        assertTrue(limiter.shouldSend(DifferentialCommand(100, 100), 1_000L))
        assertFalse(limiter.shouldSend(DifferentialCommand(140, 140), 1_050L))
        assertTrue(limiter.shouldSend(DifferentialCommand(140, 140), 1_100L))
    }

    @Test
    fun zeroOutputBypassesPacingAndDuplicateFramesAreSuppressed() {
        val limiter = V2DriveCommandRateLimiter()
        assertTrue(limiter.shouldSend(DifferentialCommand(100, 100), 1_000L))
        assertTrue(limiter.shouldSend(DifferentialCommand(0, 0), 1_001L))
        assertFalse(limiter.shouldSend(DifferentialCommand(0, 0), 1_002L))
    }

    @Test
    fun rejectedIntermediateCommandDoesNotMoveRateLimitWindow() {
        val limiter = V2DriveCommandRateLimiter()
        assertTrue(limiter.shouldSend(DifferentialCommand(80, 80), 2_000L))
        assertFalse(limiter.shouldSend(DifferentialCommand(90, 90), 2_050L))
        assertTrue(limiter.shouldSend(DifferentialCommand(90, 90), 2_100L))
    }

    @Test
    fun resetAllowsImmediateCommandForANewSession() {
        val limiter = V2DriveCommandRateLimiter()
        assertTrue(limiter.shouldSend(DifferentialCommand(100, 100), 3_000L))
        limiter.reset()
        assertTrue(limiter.shouldSend(DifferentialCommand(100, 100), 3_001L))
    }
}
