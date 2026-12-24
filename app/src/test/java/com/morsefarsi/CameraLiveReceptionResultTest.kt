package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraLiveReceptionResultTest {
    @Test
    fun showsWaitingMessageWhenNothingHasBeenReceived() {
        assertEquals(
            "در انتظار دریافت نور مورس…",
            CameraLiveReceptionResult.format("", "")
        )
    }

    @Test
    fun showsLiveMorseWhileDecodedLetterIsNotComplete() {
        assertEquals(
            "در حال دریافت پیام…\nکد مورس:\n.-",
            CameraLiveReceptionResult.format(".-", "")
        )
    }

    @Test
    fun showsDecodedTextAndItsMorseCodeTogether() {
        assertEquals(
            "متن دریافت‌شده:\nET\n\nکد مورس دریافتی:\n. -",
            CameraLiveReceptionResult.format(". -", "ET")
        )
    }

    @Test
    fun trimsUnnecessaryWhitespaceFromLiveValues() {
        assertEquals(
            "متن دریافت‌شده:\nE\n\nکد مورس دریافتی:\n.",
            CameraLiveReceptionResult.format(" . ", " E ")
        )
    }
}