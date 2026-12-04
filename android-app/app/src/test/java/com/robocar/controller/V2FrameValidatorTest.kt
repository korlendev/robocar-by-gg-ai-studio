package com.robocar.controller

import com.robocar.controller.protocol.V2FrameValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V2FrameValidatorTest {
    @Test
    fun acceptsSinglePrintableAsciiFrameWithLf() {
        assertTrue(V2FrameValidator.isValid("rb2,cmd,1,100,100\n"))
        assertTrue(V2FrameValidator.isValid("rb2,stop\n"))
    }

    @Test
    fun rejectsNonAsciiControlAndMultiLineFrames() {
        assertFalse(V2FrameValidator.isValid("rb2,cmd,1,100,100\r\n"))
        assertFalse(V2FrameValidator.isValid("rb2,cmd,1,100,100\t\n"))
        assertFalse(V2FrameValidator.isValid("rb2,cmd,1,100,é\n"))
        assertFalse(V2FrameValidator.isValid("rb2,cmd,1,100,\u00C4\n"))
        assertFalse(V2FrameValidator.isValid("rb2,cmd,1,100,\u0110\n"))
        assertFalse(V2FrameValidator.isValid("rb2,stop\nrb2,stop\n"))
        assertFalse(V2FrameValidator.isValid("rb2,stop"))
        assertFalse(V2FrameValidator.isValid("\n"))
        assertFalse(V2FrameValidator.isValid("STOP\n"))
    }
}
