package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreshnessTest {
    private val timing = Timing(SECOND, 2 * SECOND)

    @Test
    fun exactDeadlinesWithoutNewObservations() {
        for (limit in listOf(timing, Timing(SECOND, SECOND))) {
            for (offset in -1L..1L) {
                val trip = Trip(80.0, timing = limit)
                trip.speed(0, 10.0)
                val stale = trip.send(SECOND + offset, Command.Timer(1)).snapshot.path
                val expected =
                    when {
                        offset < 0 -> Freshness.FRESH
                        SECOND + offset > limit.gapNs -> Freshness.GAP
                        else -> Freshness.STALE
                    }
                assertEquals(expected, stale.freshness)
                assertEquals(0.0, stale.rawM)
                val gap = trip.send(limit.gapNs + offset, Command.Timer(1)).snapshot.path
                assertEquals(offset > 0, gap.freshness == Freshness.GAP)
                assertEquals(offset <= 0, gap.complete)
                assertTrue(gap.connected)
            }
        }
    }

    @Test
    fun equalTimestampRespectsAcceptedOrder() {
        val trip = Trip(600.0, timing = timing)
        trip.speed(0, 100.0)
        val stale = trip.send(SECOND, Command.Timer(1))
        assertEquals(Freshness.STALE, stale.snapshot.path.freshness)
        val measured = trip.speed(SECOND, 100.0)
        assertEquals(100.0, measured.snapshot.path.physicalM)
        assertEquals(Freshness.FRESH, measured.snapshot.path.freshness)
        val other = Trip(600.0, timing = timing)
        other.speed(0, 100.0)
        val first = other.speed(SECOND, 100.0)
        assertSame(first.snapshot, other.send(SECOND, Command.Timer(1)).snapshot)
        assertSame(first.snapshot, other.send(4 * SECOND, Command.Timer(1)).snapshot)
        assertEquals(0L, first.snapshot.path.ageNs(SECOND))
        assertEquals(1, first.events.size)
        assertEquals(first.events, measured.events)
    }

    @Test
    fun confirmedLossCannotBeRepairedByDelayedData() {
        val trip = Trip(1000.0, timing = timing)
        trip.speed(0, 10.0)
        val delayed = trip.send(SECOND, Command.Measure(Observation.Speed(0, 10.0, "speed", 0)))
        assertEquals(Reject.DELAYED, delayed.error)
        assertEquals(Freshness.STALE, delayed.snapshot.path.freshness)
        val now = 2 * SECOND + 1
        val fresh = trip.speed(now, 10.0).snapshot
        assertEquals(0.0, fresh.path.rawM)
        assertFalse(fresh.path.complete)
        assertEquals(Freshness.FRESH, fresh.path.freshness)
        assertEquals(Guidance.UNCERTAIN, fresh.progress.quality)
        val known = trip.speed(now + SECOND, 10.0)
        assertEquals(10.0, known.snapshot.path.rawM)
        assertNull(known.voice)
        assertTrue(known.events.isEmpty())
    }

    @Test
    fun discontinuitiesAndRecovery() {
        val trip = Trip(900.0, timing = timing)
        trip.speed(0, 10.0)
        trip.speed(2 * SECOND, 10.0)
        assertEquals(20.0, trip.state.path.rawM)
        val lost = trip.send(2 * SECOND, Command.Disconnect).snapshot
        assertFalse(lost.path.connected)
        assertNull(lost.path.ageNs(lost.nowNs))
        trip.speed(3 * SECOND, 10.0, epoch = 1)
        trip.send(3 * SECOND, Command.TimebaseBreak)
        trip.speed(4 * SECOND, 10.0, epoch = 2)
        trip.speed(5 * SECOND, 10.0, epoch = 2)
        assertEquals(30.0, trip.state.path.rawM)
        trip.send(5 * SECOND, Command.Reanchor(100.0))
        assertEquals(Guidance.TRACKING, trip.state.progress.quality)
        assertFalse(trip.state.path.complete)
        trip.send(5 * SECOND, Command.OffRoute)
        assertEquals(Guidance.UNCERTAIN, trip.state.progress.quality)
        assertTrue(trip.state.path.connected)
    }
}
