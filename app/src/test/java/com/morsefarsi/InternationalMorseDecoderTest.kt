package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class InternationalMorseDecoderTest {
    @Test
    fun decodesLettersAndDigits() {
        assertEquals("SOS 2026", InternationalMorseDecoder.decode("... --- ... / ..--- ----- ..--- -...."))
    }

    @Test
    fun decodesPunctuation() {
        assertEquals("HELLO, WORLD!", InternationalMorseDecoder.decode(".... . .-.. .-.. --- --..-- / .-- --- .-. .-.. -.. -.-.--"))
        assertEquals("WAIT?", InternationalMorseDecoder.decode(".-- .- .. - ..--.."))
    }

    @Test
    fun preservesWordBoundariesAndNormalizesRepeatedWhitespace() {
        assertEquals("A B C", InternationalMorseDecoder.decode(" .-   /   -... / -.-. "))
    }

    @Test
    fun acceptsReadableDisplayDotsAndDashes() {
        assertEquals("ABC", InternationalMorseDecoder.decode("•━ ━••• ━•━•"))
    }

    @Test
    fun marksUnknownMorseSequencesInsteadOfSilentlyDroppingThem() {
        assertEquals("A�B", InternationalMorseDecoder.decode(".- ......... -..."))
    }

    @Test
    fun returnsEmptyTextForEmptyInput() {
        assertEquals("", InternationalMorseDecoder.decode(""))
        assertEquals("", InternationalMorseDecoder.decode("   "))
    }

    @Test
    fun roundTripsSupportedUnambiguousText() {
        val original = "MORSE 123, TEST!"
        assertEquals(original, InternationalMorseDecoder.decode(InternationalMorse.encode(original)))
    }
}
