package com.morsefarsi

/**
 * Resolved colors for one complete application theme.
 * Keeping the palette independent from Android views makes contrast rules testable.
 */
internal data class MorseThemePalette(
    val background: Int,
    val surface: Int,
    val surfaceInput: Int,
    val primary: Int,
    val onPrimary: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val outline: Int,
    val success: Int,
    val error: Int
)

internal object MorseThemePalettes {
    fun light(): MorseThemePalette = MorseThemePalette(
        background = 0xFFF3F7F9.toInt(),
        surface = 0xFFFFFFFF.toInt(),
        surfaceInput = 0xFFEAF1F4.toInt(),
        primary = 0xFF087F73.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        textPrimary = 0xFF17232D.toInt(),
        textSecondary = 0xFF4C5C68.toInt(),
        textMuted = 0xFF71808C.toInt(),
        outline = 0xFFD2DDE3.toInt(),
        success = 0xFF16865D.toInt(),
        error = 0xFFC83D4A.toInt()
    )
}
