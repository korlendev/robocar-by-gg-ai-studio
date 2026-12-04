package com.robocar.controller

import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.protocol.InboundMessage
import com.robocar.controller.protocol.OutboundIntent
import com.robocar.controller.protocol.RobocarV2ProtocolCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RobocarV2ProtocolTest {
    private val codec = RobocarV2ProtocolCodec()

    @Test
    fun encodesVersionedLowercaseFramesThatCannotMatchLegacyUppercaseCommands() {
        val frames = listOf(
            codec.encode(OutboundIntent.Handshake(2)),
            codec.encode(OutboundIntent.Drive(7, DifferentialCommand(120, -80))),
            codec.encode(OutboundIntent.Ping(8)),
            codec.encode(OutboundIntent.VoltageRequest),
            codec.encode(OutboundIntent.DistanceRequest),
            codec.encode(OutboundIntent.ObstacleSafety(true)),
            codec.encode(OutboundIntent.ObstacleSafety(false)),
            codec.encode(OutboundIntent.Stop),
            codec.encode(OutboundIntent.AlertStop),
            codec.encode(OutboundIntent.Horn(true)),
            codec.encode(OutboundIntent.Horn(false)),
            codec.encode(OutboundIntent.Disconnect)
        )
        assertEquals(
            listOf(
                "rb2,hello,2\n",
                "rb2,cmd,7,120,-80\n",
                "rb2,ping,8\n",
                "rb2,voltage\n",
                "rb2,distance\n",
                "rb2,safety,on\n",
                "rb2,safety,off\n",
                "rb2,stop\n",
                "rb2,stop,alert\n",
                "rb2,horn,on\n",
                "rb2,horn,off\n",
                "rb2,bye\n"
            ),
            frames
        )
        frames.forEach { frame -> assertFalse(frame.any { it in "FBLRGIHJS" }) }
    }

    @Test
    fun encodesDriveValuesWithinFirmwareRange() {
        assertEquals(
            "rb2,cmd,65535,255,-255\n",
            codec.encode(OutboundIntent.Drive(70000, DifferentialCommand(999, -999)))
        )
    }

    @Test
    fun decodesReadyAckPongAndWatchdogStatus() {
        assertEquals(InboundMessage.Ready("ROBOCAR-UNO", 2), codec.decodeLine("rb2,ready,ROBOCAR-UNO,2"))
        assertEquals(
            InboundMessage.Ready("ROBOCAR-UNO", 2, setOf("buzzer")),
            codec.decodeLine("rb2,ready,ROBOCAR-UNO,2,buzzer")
        )
        assertEquals(
            InboundMessage.Ready("ROBOCAR-UNO", 2, setOf("buzzer", "bye")),
            codec.decodeLine("rb2,ready,ROBOCAR-UNO,2,buzzer+bye")
        )
        assertEquals(
            InboundMessage.Ready("ROBOCAR-UNO", 2, setOf("bye")),
            codec.decodeLine("rb2,ready,ROBOCAR-UNO,2,bye")
        )
        assertEquals(
            InboundMessage.Ready("ROBOCAR-UNO", 2, setOf("bye", "voltage")),
            codec.decodeLine("rb2,ready,ROBOCAR-UNO,2,bye+voltage")
        )
        assertEquals(
            InboundMessage.Ready("ROBOCAR-UNO", 2, setOf("bye", "distance", "safety", "voltage")),
            codec.decodeLine("rb2,ready,ROBOCAR-UNO,2,bye+distance+safety+voltage")
        )
        assertEquals(InboundMessage.Ack(42), codec.decodeLine("rb2,ack,42"))
        assertEquals(InboundMessage.Pong(43), codec.decodeLine("rb2,pong,43"))
        assertEquals(InboundMessage.Voltage(8400), codec.decodeLine("rb2,voltage,8400"))
        assertEquals(
            InboundMessage.Voltage(8120, 7980),
            codec.decodeLine("rb2,voltage,8120,7980")
        )
        assertEquals(
            InboundMessage.Distance(125, false),
            codec.decodeLine("rb2,distance,125,0")
        )
        assertEquals(
            InboundMessage.Distance(18, true),
            codec.decodeLine("rb2,distance,18,1")
        )
        assertEquals(
            InboundMessage.Distance(null, false),
            codec.decodeLine("rb2,distance,0,0")
        )
        assertEquals(
            InboundMessage.Status("ROBOCAR-P6", 0, 0, false),
            codec.decodeLine("rb2,status,ROBOCAR-P6,0,0,tripped")
        )
    }

    @Test
    fun rejectsWrongVersionAndMalformedOrOutOfRangeFrames() {
        assertEquals(InboundMessage.Error("INCOMPATIBLE_FIRMWARE"), codec.decodeLine("rb2,ready,ROBOCAR-UNO,1"))
        assertEquals(InboundMessage.Error("MALFORMED_ACK"), codec.decodeLine("rb2,ack,0,extra"))
        assertEquals(InboundMessage.Error("MALFORMED_STATUS"), codec.decodeLine("rb2,status,ROBOCAR-P6,256,0,ok"))
        assertEquals(InboundMessage.Error("MALFORMED_VOLTAGE"), codec.decodeLine("rb2,voltage,-1"))
        assertEquals(InboundMessage.Error("MALFORMED_VOLTAGE"), codec.decodeLine("rb2,voltage,25000"))
        assertEquals(InboundMessage.Error("MALFORMED_VOLTAGE"), codec.decodeLine("rb2,voltage,8120,broken"))
        assertEquals(InboundMessage.Error("MALFORMED_VOLTAGE"), codec.decodeLine("rb2,voltage,8120,25000"))
        assertEquals(InboundMessage.Error("MALFORMED_DISTANCE"), codec.decodeLine("rb2,distance,401,0"))
        assertEquals(InboundMessage.Error("MALFORMED_DISTANCE"), codec.decodeLine("rb2,distance,25,2"))
        assertTrue(codec.decodeLine("not-rb2,ready,ROBOCAR-UNO,2") is InboundMessage.Unknown)
    }
}
