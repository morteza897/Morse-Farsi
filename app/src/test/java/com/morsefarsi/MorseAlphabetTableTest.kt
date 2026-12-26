package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseAlphabetTableTest {
    @Test fun includesAllLettersDigitsAndPunctuationFromEncoder() {
        val rendered = MorseAlphabetTable.render()
        InternationalMorse.allCodes().forEach { (character, code) ->
            assertTrue("Missing $character", rendered.contains(character.toString()))
            assertTrue("Missing code for $character", rendered.contains(code))
        }
        assertEquals(InternationalMorse.allCodes().size, MorseAlphabetTable.symbolCount())
    }

    @Test fun groupsLettersAndDigits() {
        val rendered = MorseAlphabetTable.render()
        assertTrue(rendered.contains("حروف انگلیسی"))
        assertTrue(rendered.contains("اعداد"))
    }

    @Test fun searchesBySymbolOrMorsePattern() {
        assertTrue(MorseAlphabetTable.render("A").contains("A    .-"))
        assertTrue(MorseAlphabetTable.render("..---").contains("2    ..---"))
    }

    @Test fun emptySearchShowsHelpfulMessage() {
        assertEquals("موردی با این جست‌وجو پیدا نشد.", MorseAlphabetTable.render("NOT_A_CODE"))
    }
}
