# Morse Farsi 32-bit (Huawei)

This isolated Android project reuses the app UI and feature sources while using
application ID `com.morsefarsi32` and ABI `armeabi-v7a`.

## Translation engine

The 32-bit project has its own SlimT native engine, built from
`DavidVentura/slimt-sys` for Android ARMv7. It packages the Persian-to-English
Firefox translation model files as app assets. At runtime the app copies those
assets into its private app directory and invokes the native engine. It does
not download models or send translation text over the network.

The shared Foxlet adapter is excluded from this project's source set and
replaced by the ARMv7-specific adapter. The original 64-bit project and its
Foxlet/Marian engine remain unchanged.

## Build checks

The dedicated workflow builds SlimT for `armeabi-v7a`, prepares the model
assets, runs unit tests and compiles Kotlin/Java sources. It does not package an
APK. APK creation remains deferred until the whole project is complete.

The upstream `slimt-sys` crate declares MIT licensing. The model pack is
maintained by the Offline Translator project; its upstream pack index lists
the Persian-to-English model, vocabulary and shortlist. Review model terms
before final distribution.
