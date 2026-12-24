package com.morsefarsi

enum class MorseThemeMode(val preferenceValue: String) {
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromPreference(value: String?): MorseThemeMode =
            values().firstOrNull { it.preferenceValue == value } ?: DARK
    }
}
