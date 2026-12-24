package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseSoundSettingsTest {
    @Test
    fun mapsVolumePercentToPcmAmplitude() {
        assertEquals(0, MorseSoundSettings.amplitude(0))
        assertEquals(4500, MorseSoundSettings.amplitude(50))
        assertEquals(6300, MorseSoundSettings.amplitude(70))
        assertEquals(9000, MorseSoundSettings.amplitude(100))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsVolumeBelowRange() {
        MorseSoundSettings.amplitude(-1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsVolumeAboveRange() {
        MorseSoundSettings.amplitude(101)
    }

    @Test
    fun exposesSupportedFrequencyRange() {
        assertEquals(200, MorseSoundSettings.MIN_FREQUENCY_HZ)
        assertEquals(2000, MorseSoundSettings.MAX_FREQUENCY_HZ)
    }
}
