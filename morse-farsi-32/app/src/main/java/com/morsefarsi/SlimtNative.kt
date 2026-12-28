package com.morsefarsi

internal object SlimtNative {
    init {
        System.loadLibrary("morse_slimt")
    }

    @JvmStatic external fun nativeInitialize(
        modelPath: String,
        vocabularyPath: String,
        shortlistPath: String
    ): Boolean

    @JvmStatic external fun nativeTranslate(input: String): String?

    @JvmStatic external fun nativeInitializeEnglishToPersian(
        modelPath: String,
        vocabularyPath: String,
        shortlistPath: String
    ): Boolean

    @JvmStatic external fun nativeTranslateEnglishToPersian(input: String): String?
}
