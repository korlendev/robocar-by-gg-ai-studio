package com.robocar.controller

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LatestDriveCommandBufferTest {

    @Test
    fun releaseReplacesAnUnsentMovementCommand() = runBlocking {
        val queue = Channel<Pair<Int, Int>>(Channel.CONFLATED)
        queue.trySend(180 to 180)
        queue.trySend(0 to 0)

        assertEquals(0 to 0, queue.tryReceive().getOrThrow())
        assertTrue(queue.tryReceive().isFailure)
    }

    @Test
    fun onlyTheNewestDirectionWaitsForTheBluetoothWriteSlot() = runBlocking {
        val queue = Channel<String>(Channel.CONFLATED)
        queue.trySend("forward")
        queue.trySend("left")
        queue.trySend("reverse")

        assertEquals("reverse", queue.tryReceive().getOrThrow())
        assertTrue(queue.tryReceive().isFailure)
    }
}
