package com.example

import com.example.model.FilterDecision
import com.example.model.SafeZoneTouchFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeZoneTouchFilterTest {

    @Test
    fun `ignores phantom touches shorter than 80ms`() {
        val filter = SafeZoneTouchFilter()
        filter.onPointerDown(1L, 1_000L)
        val decision = filter.onPointerUp(1L, 1_045L) // 45ms
        assertTrue(decision is FilterDecision.IgnoredTooShort)
        assertEquals(1, filter.filteredCount)
        assertEquals(0, filter.acceptedCount)
    }

    @Test
    fun `accepts normal human tap of 80ms or longer`() {
        val filter = SafeZoneTouchFilter()
        filter.onPointerDown(1L, 1_000L)
        val decision = filter.onPointerUp(1L, 1_120L) // 120ms
        assertTrue(decision is FilterDecision.Accepted)
        assertEquals(1, filter.acceptedCount)
        assertEquals(0, filter.filteredCount)
    }

    @Test
    fun `ignores taps repeating faster than 5 per second`() {
        val filter = SafeZoneTouchFilter()
        var t = 10_000L
        repeat(5) {
            filter.onPointerDown(1L, t)
            val d = filter.onPointerUp(1L, t + 90L)
            assertTrue(d is FilterDecision.Accepted)
            t += 120L // 5 taps within 600ms
        }
        // 6th tap within 1 second must be filtered
        filter.onPointerDown(1L, t)
        val sixth = filter.onPointerUp(1L, t + 90L)
        assertTrue(sixth is FilterDecision.IgnoredTooFast)
        assertEquals(5, filter.acceptedCount)
        assertEquals(1, filter.filteredCount)

        // After 1000ms window expires, normal tap succeeds again
        val later = t + 1_100L
        filter.onPointerDown(1L, later)
        val resumed = filter.onPointerUp(1L, later + 100L)
        assertTrue(resumed is FilterDecision.Accepted)
    }
}
