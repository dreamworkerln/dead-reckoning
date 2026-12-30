package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LifetimeTest {
    @Test
    fun breakRetiresAnEpochEvenWhenBaselineExpires() {
        for (command in listOf(Command.Disconnect, Command.TimebaseBreak)) {
            val trip = Trip(800.0, timing = Timing(SECOND, 2 * SECOND))
            trip.speed(0, 10.0)
            val split = 3 * SECOND
            val checkpoint = trip.send(split, command).snapshot
            val engine = SessionEngine.restore(checkpoint, true)

            fun accept(
                sequence: Long,
                time: Long,
                epoch: Long,
            ) = engine.accept(Input("run", sequence, time, Command.Measure(Observation.Speed(time, 10.0, "speed", epoch))))
            val old = accept(3, split, 0)
            assertEquals(Reject.SOURCE, old.error)
            assertNull(old.snapshot.path.baseline)
            assertEquals(checkpoint.path.connected, old.snapshot.path.connected)
            val fresh = accept(4, split, 1)
            assertNull(fresh.error)
            assertTrue(fresh.snapshot.path.connected)
            assertEquals(0.0, fresh.snapshot.path.rawM)
            assertEquals(Reject.SOURCE, accept(5, split + 1, 0).error)
            assertEquals(10.0, accept(6, split + SECOND, 1).snapshot.path.rawM)
        }
    }

    @Test
    fun reanchorCannotRepairCalibrationReference() {
        val trip = Trip(1000.0)
        trip.speed(0, 10.0)
        trip.speed(SECOND, 10.0)
        trip.send(SECOND, Command.Calibrate(15.0))
        trip.send(SECOND, Command.OffRoute)
        trip.send(SECOND, Command.Reanchor(100.0))
        trip.speed(2 * SECOND, 10.0)
        assertTrue(trip.state.path.complete)
        assertEquals(Guidance.TRACKING, trip.state.progress.quality)
        assertEquals(Reject.CALIBRATION, trip.send(2 * SECOND, Command.Calibrate(40.0)).error)
        assertEquals(1.5, trip.state.path.factor)
        trip.send(2 * SECOND, Command.Stop)
        trip.engine.prepare("new", Timing(SECOND, SECOND))
        assertTrue(
            trip.engine
                .accept(Input("new", 0, 0, Command.Start))
                .snapshot.path.referenceValid,
        )
    }

    @Test
    fun overflowOnlyAdvancesLogicalTime() {
        val trip = Trip(Double.MAX_VALUE, timing = Timing(SECOND, 2 * SECOND))
        trip.speed(0, 1.0e307)
        trip.send(0, Command.Reanchor(1.7e308))
        val before = trip.state
        val rejected = trip.speed(SECOND, 1.0e307)
        val expected =
            before.copy(
                sequence = before.sequence + 1,
                nowNs = SECOND,
                path = before.path.copy(freshness = Freshness.STALE),
            )
        assertEquals(Reject.VALUE, rejected.error)
        assertEquals(expected, rejected.snapshot)
        assertTrue(rejected.events.isEmpty())
        assertNull(rejected.voice)
        val retry =
            SessionEngine.restore(before, true).accept(
                Input("run", before.sequence + 1, SECOND, Command.Measure(Observation.Speed(SECOND, 1.0e307, "speed", 0))),
            )
        assertEquals(rejected, retry)
        val valid = trip.speed(SECOND, 0.0)
        assertNull(valid.error)
        assertEquals(5.0e306, valid.snapshot.path.rawM)
        assertEquals(1.75e308, valid.snapshot.progress.positionM)
        assertFalse(
            valid.snapshot.progress.positionM
                .isInfinite(),
        )
    }

    @Test
    fun delayedNewEpochStillNeedsPostBreakTime() {
        val trip = Trip(1500.0)
        trip.speed(0, 10.0)
        trip.send(SECOND, Command.Disconnect)
        val delayed = Observation.Speed(SECOND - 1, 10.0, "speed", 1)
        assertEquals(Reject.TIME, trip.send(SECOND, Command.Measure(delayed)).error)
        assertFalse(trip.state.path.connected)
        assertNull(trip.speed(SECOND, 10.0, epoch = 1).error)
        val duplicate = trip.speed(SECOND + 1, 10.0, epoch = 0)
        assertEquals(Reject.SOURCE, duplicate.error)
        assertEquals(
            10.0,
            trip
                .speed(2 * SECOND, 10.0, epoch = 1)
                .snapshot.path.rawM,
        )
    }

    @Test
    fun manualPositionChangeAloneInvalidatesReference() {
        val trip = Trip(500.0)
        trip.speed(0, 10.0)
        trip.speed(SECOND, 10.0)
        trip.send(SECOND, Command.Reanchor(20.0))
        assertTrue(trip.state.path.complete)
        assertFalse(trip.state.path.referenceValid)
        assertEquals(Reject.CALIBRATION, trip.send(SECOND, Command.Calibrate(20.0)).error)
    }
}
