package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseQuickConverterTest {
    @Test
    fun convertsEnglishLettersNumbersAndWordsImmediately() {
        val result = MorseQuickConverter.convert("SOS 2")

        assertEquals("... --- ... / ..---", result.morse)
        assertEquals(4, result.supportedCharacters)
        assertEquals(0, result.ignoredCharacters)
        assertTrue(result.hasOutput)
    }

    @Test
    fun preservesSupportedPunctuationAndNormalizesCase() {
        val result = MorseQuickConverter.convert("Hello!")

        assertEquals(".... . .-.. .-.. --- -.-.--", result.morse)
        assertEquals(6, result.supportedCharacters)
        assertEquals(0, result.ignoredCharacters)
    }

    @Test
    fun reportsUnsupportedCharactersWithoutSendingAnythingOnline() {
        val result = MorseQuickConverter.convert("HI🙂")

        assertEquals(".... ..", result.morse)
        assertEquals(2, result.supportedCharacters)
        assertEquals(1, result.ignoredCharacters)
    }

    @Test
    fun emptyAndWhitespaceOnlyInputHasNoOutput() {
        assertFalse(MorseQuickConverter.convert("  \n ").hasOutput)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInputLongerThanLimit() {
        MorseQuickConverter.convert("A".repeat(MorseQuickConverter.MAX_INPUT_LENGTH + 1))
    }
}
