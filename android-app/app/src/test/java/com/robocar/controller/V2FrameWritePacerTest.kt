package com.robocar.controller

import com.robocar.controller.protocol.V2FrameWritePacer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V2FrameWritePacerTest {

    @Test
    fun firstFrameCanBeSentImmediately() {
        val pacer = V2FrameWritePacer()
        assertEquals(0L, pacer.delayBeforeNextWriteMs(1_000L))
    }

    @Test
    fun everyFollowingFrameWaitsForTheQuietInterval() {
        val pacer = V2FrameWritePacer()
        pacer.markSent(1_000L)

        assertEquals(100L, pacer.delayBeforeNextWriteMs(1_000L))
        assertEquals(60L, pacer.delayBeforeNextWriteMs(1_040L))
        assertEquals(1L, pacer.delayBeforeNextWriteMs(1_099L))
        assertEquals(0L, pacer.delayBeforeNextWriteMs(1_100L))
    }

    @Test
    fun frameTypeDoesNotChangeTheRequiredGap() {
        // The pacer is frame-agnostic: CMD, STOP and PING share the same gap.
        val pacer = V2FrameWritePacer()
        pacer.markSent(2_000L)
        assertTrue(pacer.delayBeforeNextWriteMs(2_025L) > 0L)
        assertEquals(0L, pacer.delayBeforeNextWriteMs(2_100L))
    }

    @Test
    fun resetAllowsImmediateWriteForANewConnection() {
        val pacer = V2FrameWritePacer()
        pacer.markSent(3_000L)
        pacer.reset()
        assertEquals(0L, pacer.delayBeforeNextWriteMs(3_001L))
    }
}
