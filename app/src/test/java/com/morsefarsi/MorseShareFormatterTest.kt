package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseShareFormatterTest {
    @Test
    fun formatsTextAndMorseTogether() {
        assertEquals(
            "ارسالی\nمتن: HELLO\nکد مورس: .... . .-.. .-.. ---",
            MorseShareFormatter.format("ارسالی", " HELLO ", " .... . .-.. .-.. --- ")
        )
    }

    @Test
    fun supportsMorseOnlyMessages() {
        assertEquals("کد مورس: ... --- ...", MorseShareFormatter.format("", "", "... --- ..."))
    }

    @Test
    fun emptyMessageProducesNoSharePayload() {
        assertTrue(MorseShareFormatter.format("دریافتی", "  ", "  ").isEmpty())
    }
}
