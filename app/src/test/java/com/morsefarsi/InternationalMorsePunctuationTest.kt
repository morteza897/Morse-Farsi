package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InternationalMorsePunctuationTest {
    @Test
    fun encodesEverySupportedInternationalPunctuationMark() {
        val expected = mapOf(
            '.' to ".-.-.-",
            ',' to "--..--",
            ':' to "---...",
            '?' to "..--..",
            '\'' to ".----.",
            '!' to "-.-.--",
            '-' to "-....-",
            '/' to "-..-.",
            '(' to "-.--.-",
            ')' to "-.--.-",
            '"' to ".-..-.",
            '=' to "-...-",
            '+' to ".-.-.",
            '@' to ".--.-.",
            '&' to ".-...",
            '_' to "..--.-",
            '$' to "...-..-",
            ';' to "-.-.-."
        )

        expected.forEach { (mark, code) ->
            assertEquals("Incorrect Morse code for '$mark'", code, InternationalMorse.encode(mark.toString()))
        }
    }

    @Test
    fun reportsEverySupportedPunctuationMark() {
        val punctuation = setOf(
            '.', ',', ':', '?', '\'', '!', '-', '/', '(', ')', '"',
            '=', '+', '@', '&', '_', '$', ';'
        )
        assertTrue(InternationalMorse.supportedCharacters().containsAll(punctuation))
    }

    @Test
    fun encodesPunctuationInsideSentencesWithoutLosingWordBoundaries() {
        assertEquals(
            ".... . .-.. .-.. --- --..-- / .-- --- .-. .-.. -.. -.-.--",
            InternationalMorse.encode("HELLO, WORLD!")
        )
    }

    @Test
    fun normalizesTypographicPunctuationToInternationalAsciiForms() {
        assertEquals(".-.-.- --..-- ..--.. -.-.-- ---... -.-.-.", InternationalMorse.encode("。 ， ？ ！ ： ；"))
        assertEquals(".----. .----. .-..-. .-..-. -....-", InternationalMorse.encode("’ ‘ “ ” —"))
    }

    @Test
    fun normalizesFullWidthSlashAndBackslashToSlash() {
        assertEquals("-..-. -..-.", InternationalMorse.encode("／ \\"))
    }
}
