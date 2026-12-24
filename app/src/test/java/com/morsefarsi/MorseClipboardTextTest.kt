package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MorseClipboardTextTest {
    @Test
    fun trimsClipboardTextAndKeepsPersianAndEnglish() {
        assertEquals("سلام Hello", MorseClipboardText.prepare("  سلام Hello  "))
    }

    @Test
    fun rejectsEmptyClipboardText() {
        assertNull(MorseClipboardText.prepare(" \n\t "))
    }

    @Test
    fun removesNullCharacters() {
        assertEquals("HELLO", MorseClipboardText.prepare("HE\u0000LLO"))
    }

    @Test
    fun limitsClipboardTextToInputMaximum() {
        assertEquals("ABCDE", MorseClipboardText.prepare("ABCDEFGHI", 5))
    }

    @Test
    fun rejectsInvalidMaximumLength() {
        assertNull(MorseClipboardText.prepare("HELLO", 0))
    }
}
