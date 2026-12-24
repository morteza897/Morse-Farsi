package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseReceptionDecoderTest {
    @Test
    fun decodesOnlyLettersThatHaveReachedASpacingBoundary() {
        assertEquals("E", MorseReceptionDecoder.decodeCompleted(". "))
        assertEquals("", MorseReceptionDecoder.decodeCompleted("."))
        assertEquals("E", MorseReceptionDecoder.decodeCompleted(". -"))
    }

    @Test
    fun decodesCompletedWordAndKeepsWordBoundary() {
        assertEquals("ET", MorseReceptionDecoder.decodeCompleted(". - "))
        assertEquals("E T", MorseReceptionDecoder.decodeCompleted(". / - "))
    }

    @Test
    fun emptyAndWhitespaceInputProduceNoText() {
        assertEquals("", MorseReceptionDecoder.decodeCompleted(""))
        assertEquals("", MorseReceptionDecoder.decodeCompleted("   "))
    }
}
