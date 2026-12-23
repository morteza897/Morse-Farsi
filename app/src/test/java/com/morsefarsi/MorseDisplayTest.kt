package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseDisplayTest {
    @Test
    fun convertsDotsAndDashesToReadableGlyphs() {
        assertEquals("•━", MorseDisplay.format(".-"))
        assertEquals("━•••", MorseDisplay.format("-..."))
    }

    @Test
    fun preservesCharacterAndWordSeparators() {
        assertEquals("•━ ━••• / ━•", MorseDisplay.format(".- -... / -."))
    }

    @Test
    fun leavesEmptyAndSeparatorOnlyValuesUnchanged() {
        assertEquals("", MorseDisplay.format(""))
        assertEquals(" /  ", MorseDisplay.format(" /  "))
    }

    @Test
    fun doesNotChangeTheCanonicalMorseInput() {
        val canonical = ".- -... / -."
        MorseDisplay.format(canonical)
        assertEquals(".- -... / -.", canonical)
    }
}
