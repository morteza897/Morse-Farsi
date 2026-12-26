package com.morsefarsi

/**
 * Converts a noisy on/off signal into Morse pulses and separators.
 *
 * Edge times are measured from the first observed transition, while a short
 * debounce rejects detector flicker. The timing unit is continuously adapted
 * from valid dot/dash durations so two phones do not need perfectly identical
 * clocks or audio paths.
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
    private var estimatedUnitMs: Double? = null
    private var lastTimestampMs = Long.MIN_VALUE

    fun update(
        signalOn: Boolean,
        timestampMs: Long,
        unitMs: Int = MorseSoundPattern.DEFAULT_UNIT_MS
    ): List<Event> {
        if (timestampMs < 0L || unitMs !in 1..1000 || timestampMs < lastTimestampMs) return emptyList()
        lastTimestampMs = timestampMs
        val events = mutableListOf<Event>()
        val effectiveUnitMs = (estimatedUnitMs ?: unitMs.toDouble()).toInt().coerceIn(1, 1000)

        if (stableOn == null) {
            stableOn = signalOn
            if (signalOn) pulseStartedAtMs = timestampMs else gapStartedAtMs = timestampMs
            return events
        }

        if (signalOn == stableOn) {
            candidateOn = null
            candidateSinceMs = null
            if (!signalOn) appendGapEvent(timestampMs, effectiveUnitMs, events)
            return events
        }

        if (candidateOn != signalOn) {
            candidateOn = signalOn
            candidateSinceMs = timestampMs
        }

        val edgeAt = candidateSinceMs ?: timestampMs
        if (timestampMs - edgeAt < edgeDebounceMs) {
            if (stableOn == false) appendGapEvent(timestampMs, effectiveUnitMs, events)
            return events
        }

        stableOn = signalOn
        candidateOn = null
        candidateSinceMs = null

        if (signalOn) {
            appendGapEvent(edgeAt, effectiveUnitMs, events)
            pulseStartedAtMs = edgeAt
            gapStartedAtMs = null
            emittedGapLevel = 0
        } else {
            val pulseStart = pulseStartedAtMs
            if (pulseStart != null && edgeAt >= pulseStart) {
                val duration = (edgeAt - pulseStart).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val unit = (estimatedUnitMs ?: unitMs.toDouble()).toInt().coerceIn(1, 1000)
                val symbol = MorsePulseClassifier.classify(duration, unit)
                if (symbol != null) {
                    events += Event(symbol = symbol)
                    adaptUnit(duration, symbol, unit)
                }
            }
            pulseStartedAtMs = null
            gapStartedAtMs = edgeAt
            emittedGapLevel = 0
        }

        if (!signalOn) {
            val unit = (estimatedUnitMs ?: unitMs.toDouble()).toInt().coerceIn(1, 1000)
            appendGapEvent(timestampMs, unit, events)
        }
        return events
    }

    private fun adaptUnit(
        pulseDurationMs: Int,
        symbol: MorsePulseClassifier.Symbol,
        currentUnitMs: Int
    ) {
        val measuredUnit = when (symbol) {
            MorsePulseClassifier.Symbol.DOT -> pulseDurationMs.toDouble()
            MorsePulseClassifier.Symbol.DASH -> pulseDurationMs / 3.0
        }
        // Reject implausible measurements caused by clipped/noisy pulses.
        if (measuredUnit !in 60.0..500.0) return
        if (measuredUnit < currentUnitMs * 0.55 || measuredUnit > currentUnitMs * 1.8) return
        val previous = estimatedUnitMs ?: currentUnitMs.toDouble()
        estimatedUnitMs = (previous * 0.25 + measuredUnit * 0.75).coerceIn(60.0, 500.0)
    }

    private fun appendGapEvent(
        timestampMs: Long,
        unitMs: Int,
        events: MutableList<Event>
    ) {
        val start = gapStartedAtMs ?: return
        val duration = (timestampMs - start).coerceAtLeast(0L)
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        // Real receivers lose a small amount of measured silence to sampling
        // and edge debounce. Use a modest timing tolerance so a nominal 3-unit
        // letter gap is not missed when the adaptive unit is fractionally high.
        val tolerantUnitMs = (unitMs * 0.9).toInt().coerceAtLeast(1)
        val gap = MorseGapClassifier.classify(duration, tolerantUnitMs) ?: return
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
        estimatedUnitMs = null
        lastTimestampMs = Long.MIN_VALUE
    }
}
