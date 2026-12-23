package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class InternationalMorseSpacingTest {
    @Test
    fun separatesEveryEncodedCharacterWithExactlyOneSpace() {
        assertEquals(".- -... -.-.", InternationalMorse.encode("ABC"))
    }

    @Test
    fun separatesWordsWithSlashAndSingleSpacesAroundIt() {
        assertEquals(".- / -... / -.-.", InternationalMorse.encode("A B C"))
    }

    @Test
    fun collapsesRepeatedSpacesTabsAndLineBreaksIntoOneWordBoundary() {
        assertEquals(
            ".- / -... / -.-.",
            InternationalMorse.encode("  A   B\t\tC\n\r")
        )
    }

    @Test
    fun ignoresLeadingAndTrailingWhitespaceWithoutExtraSeparators() {
        assertEquals(".- -...", InternationalMorse.encode("\n  AB  \t"))
    }

    @Test
    fun keepsPunctuationAdjacentToTextAsSeparateEncodedCharacters() {
        assertEquals(
            ".- --..-- -... -.-.--",
            InternationalMorse.encode("A,B!")
        )
    }

    @Test
    fun preservesExplicitSpacesAroundPunctuationAsWordBoundaries() {
        assertEquals(
            ".- / --..-- / -...",
            InternationalMorse.encode("A , B")
        )
    }

    @Test
    fun returnsEmptyOutputForEmptyOrWhitespaceOnlyInput() {
        assertEquals("", InternationalMorse.encode(""))
        assertEquals("", InternationalMorse.encode("  \t\n\r "))
    }

    @Test
    fun doesNotCreateEmptyWordsWhenUnsupportedCharactersArePresent() {
        assertEquals(".- -...", InternationalMorse.encode("A🙂B"))
    }
}
