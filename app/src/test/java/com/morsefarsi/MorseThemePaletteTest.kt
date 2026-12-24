package com.morsefarsi

import org.junit.Assert.assertTrue
import org.junit.Test

class MorseThemePaletteTest {
    @Test
    fun lightThemeUsesReadableTextOnMainSurfaces() {
        val palette = MorseThemePalettes.light()

        assertTrue(contrastRatio(palette.textPrimary, palette.background) >= 4.5)
        assertTrue(contrastRatio(palette.textPrimary, palette.surface) >= 4.5)
        assertTrue(contrastRatio(palette.textSecondary, palette.surface) >= 4.5)
    }

    @Test
    fun lightThemePrimaryButtonHasAccessibleForegroundContrast() {
        val palette = MorseThemePalettes.light()

        assertTrue(contrastRatio(palette.onPrimary, palette.primary) >= 4.5)
    }

    @Test
    fun lightThemeHasDistinctBackgroundAndInputSurfaces() {
        val palette = MorseThemePalettes.light()

        assertTrue(palette.background != palette.surface)
        assertTrue(palette.surface != palette.surfaceInput)
    }

    private fun contrastRatio(first: Int, second: Int): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        return (maxOf(firstLuminance, secondLuminance) + 0.05) /
            (minOf(firstLuminance, secondLuminance) + 0.05)
    }

    private fun relativeLuminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92
            else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
