package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SessionTest {
    @Test
    fun lifecycleAndOwnership() {
        val trip = Trip(100.0)
        val engine = trip.engine
        assertEquals(RouteError.ACTIVE_SESSION, engine.selectRoute("x", emptyList(), Destination.TARGET))
        assertEquals(Reject.INACTIVE, trip.send(0, Command.Start).error)
        val ended = trip.send(0, Command.Stop).snapshot
        assertSame(ended, trip.send(SECOND, Command.Timer(0)).snapshot)
        assertSame(ended, SessionEngine.restore(ended, false).accept(Input("run", 9, SECOND, Command.Timer(0))).snapshot)
        val next = engine.prepare("new", Timing(1, 2))
        assertEquals(Phase.READY, next.phase)
        assertSame(next, engine.accept(Input("new", 1, 0, Command.Stop)).snapshot)
        assertNull(engine.selectRoute("b", listOf(SegmentInput("NONE", 20.0)), Destination.TARGET))
    }

    @Test
    fun noBridgeAcrossGapAtCorrection() {
        val trip = Trip(200.0, timing = Timing(SECOND, 2 * SECOND))
        trip.speed(0, 0.0)
        trip.send(SECOND, Command.Reanchor(100.0))
        val gap = trip.speed(2 * SECOND + 1, 20.0).snapshot
        assertEquals(100.0, gap.progress.positionM)
        assertEquals(Guidance.UNCERTAIN, gap.progress.quality)
        assertFalse(gap.path.complete)
        assertTrue(gap.path.connected)
        assertEquals(Reject.TIME, trip.send(3 * SECOND, Command.Measure(Observation.Speed(-1, 0.0, "a", 0))).error)
    }

    @Test
    fun counterCannotSplitAnUnmeasuredInterval() {
        val trip = Trip(800.0)

        fun sample(
            t: Long,
            m: Double,
        ) = trip.send(t, Command.Measure(Observation.Counter(t, m, "car", 1, true)))
        sample(0, 10.0)
        trip.send(SECOND, Command.Reanchor(200.0))
        val sample = sample(2 * SECOND, 80.0)
        assertEquals(70.0, sample.snapshot.path.rawM)
        assertEquals(Guidance.UNCERTAIN, sample.snapshot.progress.quality)
        assertEquals(200.0, sample.snapshot.progress.positionM)
        assertNull(sample.voice)
    }

    @Test
    fun correctionWhenFirstSampleIsLate() {
        val trip = Trip(900.0)
        trip.speed(0, 10.0)
        trip.send(2 * SECOND, Command.Reanchor(100.0))
        trip.send(2 * SECOND, Command.Measure(Observation.Speed(SECOND, 10.0, "speed", 0)))
        assertEquals(100.0, trip.state.progress.positionM)
        trip.speed(3 * SECOND, 10.0)
        assertEquals(110.0, trip.state.progress.positionM)
        assertEquals(30.0, trip.state.path.physicalM)
    }

    @Test
    fun manualFixNeedsNewEvidenceAfterDisconnect() {
        val trip = Trip(3100.0)
        trip.speed(0, 10.0)
        trip.send(SECOND, Command.Disconnect)
        trip.send(SECOND, Command.Reanchor(1000.0))
        assertEquals(Guidance.UNCERTAIN, trip.state.progress.quality)
        trip.speed(2 * SECOND, 10.0, epoch = 1)
        assertEquals(Guidance.TRACKING, trip.state.progress.quality)
        assertEquals(1000.0, trip.state.progress.positionM)
        trip.send(2 * SECOND, Command.OffRoute)
        assertNull(trip.speed(3 * SECOND, 200.0).voice)
        assertEquals(Guidance.UNCERTAIN, trip.state.progress.quality)
    }

    @Test
    fun syntheticThresholdJumpWithExplicitTiming() {
        val trip = Trip(2100.0, timing = Timing(90 * SECOND, 90 * SECOND))
        trip.speed(0, 20.0)
        val result = trip.speed(85 * SECOND, 20.0)
        assertEquals(listOf(2000, 1000, 500), result.events.map { it.thresholdM })
        assertEquals(result.events.last(), result.voice)
        assertEquals(400.0, result.snapshot.progress.remainingM(result.snapshot.route))
    }

    @Test
    fun rejectUnrepresentableDistanceAndMixedEpochs() {
        val trip = Trip(800.0)
        trip.speed(0, Double.MAX_VALUE)
        val invalid = trip.speed(2 * SECOND, Double.MAX_VALUE)
        assertEquals(Reject.VALUE, invalid.error)
        assertEquals(0.0, invalid.snapshot.path.rawM)
        trip.send(3 * SECOND, Command.Measure(Observation.Speed(3 * SECOND, 10.0, "speed", 1)))
        assertFalse(trip.state.path.complete)
        assertEquals(0.0, trip.state.path.physicalM)
    }
}
