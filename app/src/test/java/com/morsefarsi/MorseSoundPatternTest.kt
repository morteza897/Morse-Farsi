package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseSoundPatternTest {
    @Test
    fun dotAndDashUseOneAndThreeToneUnits() {
        assertEquals(listOf(MorseSoundPattern.Segment(true, 180)), MorseSoundPattern.fromMorse("."))
        assertEquals(listOf(MorseSoundPattern.Segment(true, 540)), MorseSoundPattern.fromMorse("-"))
    }

    @Test
    fun separatesElementsWithinLetterByOneSilentUnit() {
        assertEquals(
            listOf(MorseSoundPattern.Segment(true, 180), MorseSoundPattern.Segment(false, 180), MorseSoundPattern.Segment(true, 540)),
            MorseSoundPattern.fromMorse(".-")
        )
    }

    @Test
    fun separatesLettersByThreeSilentUnits() {
        assertEquals(
            listOf(MorseSoundPattern.Segment(true, 180), MorseSoundPattern.Segment(false, 540), MorseSoundPattern.Segment(true, 540)),
            MorseSoundPattern.fromMorse(". -")
        )
    }

    @Test
    fun separatesWordsBySevenSilentUnits() {
        assertEquals(
            listOf(MorseSoundPattern.Segment(true, 180), MorseSoundPattern.Segment(false, 1260), MorseSoundPattern.Segment(true, 540)),
            MorseSoundPattern.fromMorse(". / -")
        )
    }

    @Test
    fun supportsCustomUnitAndEmptyInput() {
        assertEquals(listOf(MorseSoundPattern.Segment(true, 250)), MorseSoundPattern.fromMorse(".", 250))
        assertTrue(MorseSoundPattern.fromMorse("  ").isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSymbols() {
        MorseSoundPattern.fromMorse(".x-")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidUnitDuration() {
        MorseSoundPattern.fromMorse(".", 0)
    }
}
