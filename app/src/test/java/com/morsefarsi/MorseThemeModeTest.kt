package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseThemeModeTest {
    @Test
    fun defaultsToDarkWhenPreferenceIsMissing() {
        assertEquals(MorseThemeMode.DARK, MorseThemeMode.fromPreference(null))
    }

    @Test
    fun restoresLightModeFromPreference() {
        assertEquals(MorseThemeMode.LIGHT, MorseThemeMode.fromPreference("light"))
    }

    @Test
    fun unknownPreferenceFallsBackToDark() {
        assertEquals(MorseThemeMode.DARK, MorseThemeMode.fromPreference("unknown"))
    }

    @Test
    fun bothModesHaveStablePreferenceValues() {
        assertEquals("dark", MorseThemeMode.DARK.preferenceValue)
        assertEquals("light", MorseThemeMode.LIGHT.preferenceValue)
    }
}
