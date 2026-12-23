package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseFlashPatternTest {
    @Test
    fun dotUsesOneUnitOfTorchOnTime() {
        assertEquals(
            listOf(MorseFlashPattern.Interval(true, 180)),
            MorseFlashPattern.fromMorse(".")
        )
    }

    @Test
    fun dashUsesThreeUnitsOfTorchOnTime() {
        assertEquals(
            listOf(MorseFlashPattern.Interval(true, 540)),
            MorseFlashPattern.fromMorse("-")
        )
    }

    @Test
    fun separatesElementsInsideOneLetterByOneUnit() {
        assertEquals(
            listOf(
                MorseFlashPattern.Interval(true, 180),
                MorseFlashPattern.Interval(false, 180),
                MorseFlashPattern.Interval(true, 540)
            ),
            MorseFlashPattern.fromMorse(".-")
        )
    }

    @Test
    fun separatesLettersByThreeUnits() {
        assertEquals(
            listOf(
                MorseFlashPattern.Interval(true, 180),
                MorseFlashPattern.Interval(false, 540),
                MorseFlashPattern.Interval(true, 540)
            ),
            MorseFlashPattern.fromMorse(". -")
        )
    }

    @Test
    fun separatesWordsBySevenUnits() {
        assertEquals(
            listOf(
                MorseFlashPattern.Interval(true, 180),
                MorseFlashPattern.Interval(false, 1260),
                MorseFlashPattern.Interval(true, 540)
            ),
            MorseFlashPattern.fromMorse(". / -")
        )
    }

    @Test
    fun trimsInputAndReturnsEmptyPatternForBlankText() {
        assertTrue(MorseFlashPattern.fromMorse("  \n ").isEmpty())
        assertEquals(
            MorseFlashPattern.fromMorse(".-"),
            MorseFlashPattern.fromMorse("  .-  ")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSymbolsInsteadOfSilentlySendingThem() {
        MorseFlashPattern.fromMorse(".x-")
    }
    @Test
    fun customUnitDurationChangesDotDashAndGapTiming() {
        assertEquals(listOf(MorseFlashPattern.Interval(true, 250), MorseFlashPattern.Interval(false, 250), MorseFlashPattern.Interval(true, 750)), MorseFlashPattern.fromMorse(".-", 250))
        assertEquals(listOf(MorseFlashPattern.Interval(true, 250), MorseFlashPattern.Interval(false, 750), MorseFlashPattern.Interval(true, 750)), MorseFlashPattern.fromMorse(". -", 250))
        assertEquals(listOf(MorseFlashPattern.Interval(true, 250), MorseFlashPattern.Interval(false, 1750), MorseFlashPattern.Interval(true, 750)), MorseFlashPattern.fromMorse(". / -", 250))
    }

    @Test
    fun acceptsMinimumAndMaximumSupportedUnitDurations() {
        assertEquals(50, MorseFlashPattern.fromMorse(".", 50).single().durationMs)
        assertEquals(1000, MorseFlashPattern.fromMorse(".", 1000).single().durationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnitDurationBelowSupportedRange() {
        MorseFlashPattern.fromMorse(".", 49)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnitDurationAboveSupportedRange() {
        MorseFlashPattern.fromMorse(".", 1001)
    }
}
