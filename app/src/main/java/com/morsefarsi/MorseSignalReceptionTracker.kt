package com.morsefarsi

/**
 * Converts a noisy on/off signal into Morse pulses and separators.
 *
 * Both edges are debounced, but pulse and gap durations are measured from the
 * first observed edge rather than from the later confirmation frame. This
 * prevents detector latency from stealing time from letter/word gaps.
 */
internal class MorseSignalReceptionTracker(
    private val edgeDebounceMs: Long = 24L
) {
    data class Event(
        val symbol: MorsePulseClassifier.Symbol? = null,
        val gap: MorseGapClassifier.Gap? = null
    )

    private var stableOn: Boolean? = null
    private var candidateOn: Boolean? = null
    private var candidateSinceMs: Long? = null
    private var pulseStartedAtMs: Long? = null
    private var gapStartedAtMs: Long? = null
    private var emittedGapLevel = 0

    fun update(
        signalOn: Boolean,
        timestampMs: Long,
        unitMs: Int = MorseSoundPattern.DEFAULT_UNIT_MS
    ): List<Event> {
        if (timestampMs < 0L || unitMs !in 1..1000) return emptyList()
        val events = mutableListOf<Event>()

        if (stableOn == null) {
            stableOn = signalOn
            if (signalOn) pulseStartedAtMs = timestampMs else gapStartedAtMs = timestampMs
            return events
        }

        if (signalOn == stableOn) {
            candidateOn = null
            candidateSinceMs = null
            if (!signalOn) appendGapEvent(timestampMs, unitMs, events)
            return events
        }

        if (candidateOn != signalOn) {
            candidateOn = signalOn
            candidateSinceMs = timestampMs
        }

        val edgeAt = candidateSinceMs ?: timestampMs
        if (timestampMs - edgeAt < edgeDebounceMs) {
            if (stableOn == false) appendGapEvent(timestampMs, unitMs, events)
            return events
        }

        stableOn = signalOn
        candidateOn = null
        candidateSinceMs = null

        if (signalOn) {
            appendGapEvent(edgeAt, unitMs, events)
            pulseStartedAtMs = edgeAt
            gapStartedAtMs = null
            emittedGapLevel = 0
        } else {
            val pulseStart = pulseStartedAtMs
            if (pulseStart != null && edgeAt >= pulseStart) {
                val duration = (edgeAt - pulseStart).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val symbol = MorsePulseClassifier.classify(duration, unitMs)
                if (symbol != null) events += Event(symbol = symbol)
            }
            pulseStartedAtMs = null
            gapStartedAtMs = edgeAt
            emittedGapLevel = 0
        }

        if (!signalOn) appendGapEvent(timestampMs, unitMs, events)
        return events
    }

    private fun appendGapEvent(
        timestampMs: Long,
        unitMs: Int,
        events: MutableList<Event>
    ) {
        val start = gapStartedAtMs ?: return
        val duration = (timestampMs - start).coerceAtLeast(0L)
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val gap = MorseGapClassifier.classify(duration, unitMs) ?: return
        val level = if (gap == MorseGapClassifier.Gap.WORD) 2 else 1
        if (level > emittedGapLevel) {
            events += Event(gap = gap)
            emittedGapLevel = level
        }
    }

    fun reset() {
        stableOn = null
        candidateOn = null
        candidateSinceMs = null
        pulseStartedAtMs = null
        gapStartedAtMs = null
        emittedGapLevel = 0
    }
}
