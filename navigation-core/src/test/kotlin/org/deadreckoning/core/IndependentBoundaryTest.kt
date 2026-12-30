package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IndependentBoundaryTest {
    @Test
    fun disconnectDoesNotAcceptPreBreakSampleAsNewBaseline() {
        val trip = Trip(1000.0, timing = Timing(SECOND, 2 * SECOND))
        trip.speed(0, 10.0)
        trip.send(SECOND, Command.Disconnect)
        val delayed = trip.send(SECOND + 100_000_000L, Command.Measure(Observation.Speed(900_000_000L, 10.0, "speed", 0)))
        val next = trip.send(SECOND + 200_000_000L, Command.Measure(Observation.Speed(SECOND + 200_000_000L, 10.0, "speed", 0)))
        assertNotNull(delayed.error, "Pre-disconnect callback was accepted")
        assertFalse(delayed.snapshot.path.connected)
        assertEquals(0.0, next.snapshot.path.rawM)
    }

    @Test
    fun noCalibrationWithKnownOffRoute() {
        val trip = Trip(20000.0)
        trip.speed(0, 10.0)
        trip.speed(SECOND, 10.0)
        trip.send(SECOND, Command.OffRoute)
        val result = trip.send(SECOND, Command.Calibrate(20.0))
        assertEquals(Reject.CALIBRATION, result.error)
        assertEquals(1.0, result.snapshot.path.factor)
    }

    @Test
    fun rejectedOverflowDoesNotConsumePhysicalMeasurement() {
        val trip = Trip(Double.MAX_VALUE)
        trip.speed(0, 1.0e307)
        trip.send(0, Command.Reanchor(1.7e308))
        val before = trip.state
        val result = trip.speed(SECOND, 1.0e307)
        assertEquals(Reject.VALUE, result.error)
        assertEquals(before.path.rawM, result.snapshot.path.rawM)
        assertEquals(before.path.baseline, result.snapshot.path.baseline)
    }

    @Test
    fun delayedPreStartSampleDoesNotCountBeforeSessionStart() {
        val engine = SessionEngine()
        check(engine.selectRoute("trip", listOf(SegmentInput("NONE", 1000.0)), Destination.TARGET) == null)
        engine.prepare("run", Timing(SECOND, 2 * SECOND))
        engine.accept(Input("run", 0, 10 * SECOND, Command.Start))
        val first =
            engine.accept(
                Input(
                    "run",
                    1,
                    10 * SECOND + 100_000_000L,
                    Command.Measure(Observation.Speed(9 * SECOND + 500_000_000L, 10.0, "speed", 0)),
                ),
            )
        val second =
            engine.accept(
                Input(
                    "run",
                    2,
                    10 * SECOND + 500_000_000L,
                    Command.Measure(Observation.Speed(10 * SECOND + 500_000_000L, 10.0, "speed", 0)),
                ),
            )
        assertTrue(second.snapshot.path.rawM <= 5.0, "Counts distance before session start")
    }
}
