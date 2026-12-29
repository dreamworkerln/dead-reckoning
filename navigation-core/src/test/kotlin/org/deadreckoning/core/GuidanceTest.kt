package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GuidanceTest {
    @Test
    fun targetAndOvershoot() {
        val trip = Trip(10000.0)
        assertNull(trip.start.voice)
        trip.speed(0, 1000.0)
        val state = trip.speed(8_200_000_000L, 1000.0).snapshot
        assertEquals(1800.0, state.progress.remainingM(state.route), 0.001)
        val reached = trip.speed(10 * SECOND, 1000.0)
        assertEquals(Guidance.TARGET_REACHED, reached.snapshot.progress.quality)
        assertEquals(Notice.REACHED, reached.voice?.notice)
        val after = trip.speed(11 * SECOND, 1000.0)
        assertEquals(1000.0, after.snapshot.progress.overshootM(state.route))
        assertTrue(after.events.isEmpty())
        assertNull(after.voice)
        assertEquals(Phase.ACTIVE, after.snapshot.phase)
        assertEquals(Phase.ENDED, trip.send(11 * SECOND, Command.Stop).snapshot.phase)
        assertEquals(Reject.INACTIVE, trip.speed(12 * SECOND, 1.0).error)
    }

    @Test
    fun exactCrossingAndSingleIntent() {
        val trip = Trip(2100.0)
        trip.speed(0, 170.0)
        val step = trip.speed(10 * SECOND, 170.0)
        assertEquals(listOf(2000, 1000, 500), step.events.map { it.thresholdM })
        assertEquals(step.events.last(), step.voice)
        assertEquals(step.events.toSet(), step.snapshot.progress.ledger)
        assertTrue(trip.speed(10 * SECOND, 170.0).events.isEmpty())
        val short = Trip(800.0)
        assertEquals(Notice.START, short.start.voice?.notice)
        assertEquals(1000, short.start.voice?.thresholdM)
        short.speed(0, 600.0)
        val exact = short.speed(SECOND, 0.0)
        assertEquals(500, exact.events.single().thresholdM)
        assertNull(short.speed(2 * SECOND, 0.0).voice)
    }

    @Test
    fun severalTurnsInOneObservation() {
        val trip = Trip(16.0, 168.0, 261.0)
        trip.speed(0, 184.0)
        val result = trip.speed(SECOND, 184.0)
        assertEquals(listOf(1, 2), result.events.map { it.target })
        assertEquals(3, result.snapshot.progress.target(result.snapshot.route))
        assertEquals(261.0, result.snapshot.progress.remainingM(result.snapshot.route))
        assertNull(result.voice)
        assertEquals(
            3,
            trip
                .speed(3 * SECOND, 184.0)
                .events
                .single()
                .target,
        )
    }

    @Test
    fun correctionClipsOnlyTheNavigationInterval() {
        for ((time, expected) in listOf(0L to 120.0, SECOND to 115.0, 2 * SECOND to 100.0)) {
            val trip = Trip(3000.0)
            trip.speed(0, 0.0)
            val route = trip.state.route
            trip.send(time, Command.Reanchor(100.0))
            trip.speed(2 * SECOND, 20.0)
            assertEquals(20.0, trip.state.path.physicalM)
            assertEquals(expected, trip.state.progress.positionM)
            assertSame(route, trip.state.route)
        }
    }

    @Test
    fun correctionAndResume() {
        val trip = Trip(2100.0)
        trip.speed(0, 200.0)
        val original = trip.speed(SECOND, 200.0).events.single()
        val back = trip.send(SECOND, Command.Reanchor(0.0))
        assertTrue(back.events.isEmpty())
        assertEquals(1L, back.snapshot.progress.cycle)
        trip.send(SECOND, Command.Reanchor(0.0))
        trip.engine = SessionEngine.restore(trip.state, true)
        val repeated = trip.speed(2 * SECOND, 200.0).events.single()
        assertEquals(original.copy(cycle = 1), repeated)
        val forward = trip.send(2 * SECOND, Command.Reanchor(1800.0))
        assertEquals(Notice.START, forward.events.single().notice)
        assertEquals(
            1,
            forward.snapshot.progress.cycle
                .toInt(),
        )
        assertTrue(trip.send(2 * SECOND, Command.Reanchor(1800.0)).events.isEmpty())
        assertEquals(Reject.VALUE, trip.send(2 * SECOND, Command.Reanchor(Double.NaN)).error)
        trip.engine = SessionEngine.restore(trip.state, false)
        assertEquals(
            Guidance.UNCERTAIN,
            trip
                .speed(3 * SECOND, 0.0)
                .snapshot.progress.quality,
        )
    }

    @Test
    fun replayAndPartition() {
        fun replay(parts: Int): List<Response> {
            val trip = Trip(2100.0)
            return (0..parts).map { trip.speed(10 * SECOND * it / parts, 340.0 * it / parts) }
        }
        val trace = replay(10)
        assertEquals(trace, replay(10))
        assertEquals(trace.flatMap { it.events }, replay(1).flatMap { it.events })
        assertEquals(
            1700.0,
            trace
                .last()
                .snapshot.progress.positionM,
        )
        assertFalse(
            trace
                .last()
                .snapshot.progress.ledger
                .isEmpty(),
        )
    }
}
