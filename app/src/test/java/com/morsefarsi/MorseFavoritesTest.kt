package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseFavoritesTest {
    private val favorites = MorseFavorites()
    private val item = MorseMessageHistory.Entry("دریافتی", "SOS", "... --- ...", 100L)

    @Test fun addsAndRemovesFavoriteWithToggle() {
        val added = favorites.toggle(emptyList(), item)
        assertEquals(listOf(item), added)
        assertEquals(emptyList<MorseMessageHistory.Entry>(), favorites.toggle(added, item))
    }

    @Test fun keepsNewestFavoritesWithinLimit() {
        var entries = emptyList<MorseMessageHistory.Entry>()
        repeat(60) { i ->
            entries = favorites.toggle(entries, MorseMessageHistory.Entry("ارسالی", "msg$i", ".", i.toLong()))
        }
        assertEquals(MorseFavorites.MAX_ENTRIES, entries.size)
        assertEquals("msg59", entries.first().text)
    }

    @Test fun doesNotTreatDifferentDirectionAsSameFavorite() {
        val sent = item.copy(direction = "ارسالی")
        assertEquals(2, favorites.toggle(listOf(item), sent).size)
    }
}
