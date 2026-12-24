package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseRepeatSettingsTest {
    @Test
    fun usesSevenUnitPauseBetweenRepeatedMessages() {
        assertEquals(1260, MorseRepeatSettings.messageGapMs(180))
        assertEquals(1750, MorseRepeatSettings.messageGapMs(250))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroUnitDuration() {
        MorseRepeatSettings.messageGapMs(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnitDurationAboveSupportedRange() {
        MorseRepeatSettings.messageGapMs(1001)
    }
}
