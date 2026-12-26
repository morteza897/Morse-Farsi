package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseSensitivityTest {
    @Test
    fun thresholdsDecreaseAsSensitivityIncreases() {
        assertTrue(MorseSensitivity.minimumRms(1) > MorseSensitivity.minimumRms(10))
        assertTrue(MorseSensitivity.minimumToneRatio(1) > MorseSensitivity.minimumToneRatio(10))
    }

    @Test
    fun defaultLevelUsesImprovedQuietToneDetectionThresholds() {
        assertEquals(7, MorseSensitivity.DEFAULT_LEVEL)
        assertEquals(260, MorseSensitivity.minimumRms(MorseSensitivity.DEFAULT_LEVEL))
        assertEquals(0.25, MorseSensitivity.minimumToneRatio(MorseSensitivity.DEFAULT_LEVEL), 0.000001)
    }

    @Test
    fun levelsAreClampedToSupportedRange() {
        assertEquals(MorseSensitivity.minimumRms(1), MorseSensitivity.minimumRms(-20))
        assertEquals(MorseSensitivity.minimumRms(10), MorseSensitivity.minimumRms(100))
        assertEquals(MorseSensitivity.minimumToneRatio(1), MorseSensitivity.minimumToneRatio(0), 0.0)
        assertEquals(MorseSensitivity.minimumToneRatio(10), MorseSensitivity.minimumToneRatio(11), 0.0)
    }
}
