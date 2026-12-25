# Morse Farsi 32-bit

This is an isolated second Android application project. It reuses the exact Java/Kotlin,
resources and offline translation model sources from the original app, while using a
separate application ID (`com.morsefarsi32`) and targeting only `armeabi-v7a`.
The original Xiaomi/64-bit app project is not modified.

## Build status and compatibility gate

The current Foxlet v0.5.0 AAR used by the original app is ARM64-only. Merely setting
`abiFilters` does not create a 32-bit native library. The dedicated workflow therefore
checks that the AAR contains `jni/armeabi-v7a` before compiling. It will stop at that
check until a genuine 32-bit engine is supplied. This prevents publishing an APK that
installs but crashes when offline translation is used.

The app source and UI are shared from `../app/src/main`, so visual and feature changes
remain aligned. The translation engine must be ported/built for ARMv7 and validated
against the existing Persian-to-English test set before this app can be considered ready.
