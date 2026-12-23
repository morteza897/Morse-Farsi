package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InternationalMorseNumbersTest {
    @Test
    fun encodesAllDigitsZeroThroughNineInOrder() {
        val expected = "----- .---- ..--- ...-- ....- ..... -.... --... ---.. ----."

        assertEquals(expected, InternationalMorse.encode("0123456789"))
    }

    @Test
    fun encodesEachDigitWithItsInternationalMorsePattern() {
        val expected = mapOf(
            '0' to "-----",
            '1' to ".----",
            '2' to "..---",
            '3' to "...--",
            '4' to "....-",
            '5' to ".....",
            '6' to "-....",
            '7' to "--...",
            '8' to "---..",
            '9' to "----."
        )

        expected.forEach { (digit, code) ->
            assertEquals("Incorrect Morse code for $digit", code, InternationalMorse.encode(digit.toString()))
        }
    }

    @Test
    fun supportsEveryDecimalDigit() {
        assertTrue(InternationalMorse.supportedCharacters().containsAll('0'..'9'))
    }

    @Test
    fun encodesNumbersMixedWithLettersAndWords() {
        assertEquals(".... . .-.. .-.. --- / .---- ..--- ...--", InternationalMorse.encode("HELLO 123"))
    }
}
