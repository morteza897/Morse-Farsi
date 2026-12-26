package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class InternationalMorsePunctuationTest {
    @Test
    fun ignoresAsciiPunctuationWhenEncodingText() {
        assertEquals(".... . .-.. .-.. --- / .-- --- .-. .-.. -..", InternationalMorse.encode("HELLO, WORLD!"))
    }

    @Test
    fun punctuationIsNotPartOfTheSupportedMorseAlphabet() {
        val punctuation = setOf('.', ',', ':', '?', '\'', '!', '-', '/', '(', ')', '"',
            '=', '+', '@', '&', '_', '$', ';')
        punctuation.forEach { mark ->
            assertFalse("Punctuation '$mark' must not be supported", InternationalMorse.supportedCharacters().contains(mark))
        }
    }

    @Test
    fun ignoresTypographicPunctuationToo() {
        assertEquals("", InternationalMorse.encode("。，？！：；’‘“”—／\\"))
    }
}
