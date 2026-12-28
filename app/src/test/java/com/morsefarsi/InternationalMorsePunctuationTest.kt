package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InternationalMorsePunctuationTest {
    @Test
    fun encodesStandardPunctuation() {
        assertEquals(
            ".-.-.- --..-- ..--.. .----. -.-.-- -..-. -.--.- .-... ---... -.-.-. -...- .-.-. -....- ..--.- .-..-. ...-..- .--.-.",
            InternationalMorse.encode(".,?'!/( & :;=+-_\"$@".replace(" ", ""))
        )
    }

    @Test
    fun punctuationIsIncludedInSupportedCharacters() {
        val punctuation = setOf('.', ',', '?', '\'', '!', '/', '(', ')', '&', ':', ';',
            '=', '+', '-', '_', '"', '$', '@')
        assertTrue(InternationalMorse.supportedCharacters().containsAll(punctuation))
    }

    @Test
    fun normalizesTypographicPunctuation() {
        assertEquals(
            InternationalMorse.encode(".,?!:;"),
            InternationalMorse.encode("。，？！：；")
        )
    }
}
