package com.example.model

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Filters phantom/ghost touches inside the SAFE zone without blocking real user taps:
 * 1) Ignores touches that last less than [MIN_TAP_DURATION_MS] (80ms)
 * 2) Ignores bursts repeating faster than [MAX_TAPS_PER_SECOND] (5 times/second)
 */
class SafeZoneTouchFilter(
    private val minDurationMs: Long = MIN_TAP_DURATION_MS,
    private val maxTapsPerSecond: Int = MAX_TAPS_PER_SECOND,
    private val windowMs: Long = 1_000L
) {
    private val activeDownTimes = mutableMapOf<Long, Long>()
    private val recentTapTimestamps = ArrayDeque<Long>()

    var filteredCount: Int = 0
        private set
    var acceptedCount: Int = 0
        private set

    fun onPointerDown(pointerId: Long, timeMs: Long) {
        activeDownTimes[pointerId] = timeMs
    }

    /**
     * Evaluates a completed touch on release. Returns true if it is a valid human tap,
     * or false if it was filtered as a ghost touch (<80ms or >5 taps/second).
     */
    fun onPointerUp(pointerId: Long, upTimeMs: Long): FilterDecision {
        val downTimeMs = activeDownTimes.remove(pointerId) ?: upTimeMs
        val durationMs = (upTimeMs - downTimeMs).coerceAtLeast(0L)

        if (durationMs < minDurationMs) {
            filteredCount++
            return FilterDecision.IgnoredTooShort(durationMs)
        }

        pruneWindow(upTimeMs)
        if (recentTapTimestamps.size >= maxTapsPerSecond) {
            filteredCount++
            return FilterDecision.IgnoredTooFast(recentTapTimestamps.size + 1)
        }

        recentTapTimestamps.addLast(upTimeMs)
        acceptedCount++
        return FilterDecision.Accepted(durationMs)
    }

    fun onPointerCancel(pointerId: Long) {
        activeDownTimes.remove(pointerId)
    }

    fun reset() {
        activeDownTimes.clear()
        recentTapTimestamps.clear()
        filteredCount = 0
        acceptedCount = 0
    }

    private fun pruneWindow(nowMs: Long) {
        val cutoff = nowMs - windowMs
        while (recentTapTimestamps.isNotEmpty() && recentTapTimestamps.first() <= cutoff) {
            recentTapTimestamps.removeFirst()
        }
    }

    companion object {
        const val MIN_TAP_DURATION_MS = 80L
        const val MAX_TAPS_PER_SECOND = 5
    }
}

sealed interface FilterDecision {
    data class Accepted(val durationMs: Long) : FilterDecision
    data class IgnoredTooShort(val durationMs: Long) : FilterDecision
    data class IgnoredTooFast(val tapsInLastSecond: Int) : FilterDecision
}

/**
 * Intercepts pointer events in the Initial pass for components placed inside or covering
 * the SAFE zone, consuming touches shorter than 80ms or exceeding 5 repeats/second.
 */
fun Modifier.filterSafeZoneTouches(
    filter: SafeZoneTouchFilter,
    enabled: Boolean = true,
    onDecision: (FilterDecision) -> Unit = {}
): Modifier = if (!enabled) {
    this
} else {
    this.pointerInput(filter) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                when (event.type) {
                    PointerEventType.Press -> {
                        event.changes.forEach { change ->
                            filter.onPointerDown(change.id.value, change.uptimeMillis)
                        }
                    }

                    PointerEventType.Release -> {
                        event.changes.forEach { change ->
                            val decision = filter.onPointerUp(change.id.value, change.uptimeMillis)
                            onDecision(decision)
                            if (decision !is FilterDecision.Accepted) {
                                change.consume()
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
