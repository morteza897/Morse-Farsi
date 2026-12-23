package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class InternationalMorseAlphabetTest {
    @Test
    fun encodesEveryInternationalLatinLetterInOrder() {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val expected = ".- -... -.-. -.. . ..-. --. .... .. .--- -.- .-.. -- -. --- .--. --.- .-. ... - ..- ...- .-- -..- -.-- --.."

        assertEquals(expected, InternationalMorse.encode(alphabet))
    }

    @Test
    fun encodesLowercaseLettersAsUppercaseMorse() {
        assertEquals(
            InternationalMorse.encode("ABCDEFGHIJKLMNOPQRSTUVWXYZ"),
            InternationalMorse.encode("abcdefghijklmnopqrstuvwxyz")
        )
    }

    @Test
    fun exposesAllTwentySixLatinLetters() {
        val letters = ('A'..'Z').toSet()
        assertEquals(letters, InternationalMorse.supportedCharacters().intersect(letters))
    }
}
