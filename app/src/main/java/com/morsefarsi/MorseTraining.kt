package com.morsefarsi

/** Offline, deterministic Morse learning cards and answer checking. */
internal object MorseTraining {
    data class Card(val character: Char, val code: String, val hint: String)

    private val cards = listOf(
        Card('E', ".", "یک نقطه کوتاه"),
        Card('T', "-", "یک خط بلند"),
        Card('I', "..", "دو نقطه کوتاه"),
        Card('M', "--", "دو خط بلند"),
        Card('A', ".-", "نقطه سپس خط"),
        Card('N', "-.", "خط سپس نقطه"),
        Card('S', "...", "سه نقطه کوتاه"),
        Card('O', "---", "سه خط بلند"),
        Card('R', ".-.", "نقطه، خط، نقطه"),
        Card('K', "-.-", "خط، نقطه، خط"),
        Card('1', ".----", "یک نقطه و چهار خط"),
        Card('2', "..---", "دو نقطه و سه خط"),
        Card('H', "....", "چهار نقطه کوتاه"),
        Card('L', ".-..", "نقطه، خط، دو نقطه")
    )

    fun card(index: Int): Card = cards[Math.floorMod(index, cards.size)]
    fun size(): Int = cards.size

    fun check(index: Int, answer: String): Boolean {
        val normalized = answer.trim().uppercase()
        return normalized.length == 1 && normalized[0] == card(index).character
    }

    fun lesson(index: Int): String {
        val item = card(index)
        return "نماد " + item.character + " در مورس: " + item.code + "\n" +
            item.hint + ". نقطه کوتاه و خط حدود سه برابر آن است."
    }
}
