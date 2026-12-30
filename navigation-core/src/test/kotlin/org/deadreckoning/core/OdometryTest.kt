package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

internal const val SECOND = 1_000_000_000L

internal class Trip(
    vararg lengths: Double,
    timing: Timing = Timing(10 * SECOND, 10 * SECOND),
) {
    var engine = SessionEngine()
    private var seq = 0L
    val start: Response
    val state get() = startOrLatest.snapshot
    private lateinit var startOrLatest: Response

    init {
        val inputs = lengths.map { SegmentInput("LEFT", it) }
        check(engine.selectRoute("trip", inputs, Destination.TARGET) == null)
        engine.prepare("run", timing)
        start = send(0, Command.Start)
    }

    fun send(
        time: Long,
        command: Command,
    ): Response {
        val result = engine.accept(Input("run", seq++, time, command))
        startOrLatest = result
        return result
    }

    fun speed(
        time: Long,
        value: Double,
        epoch: Long = 0,
    ) = send(time, Command.Measure(Observation.Speed(time, value, "speed", epoch)))
}

class OdometryTest {
    @Test
    fun linearProfiles() {
        for (pieces in listOf(1, 2, 10, 100)) {
            for ((initial, final, expected) in listOf(Triple(10.0, 10.0, 100.0), Triple(0.0, 10.0, 50.0), Triple(0.0, 0.0, 0.0))) {
                val trip = Trip(1000.0)
                for (i in 0..pieces) {
                    trip.speed(10 * SECOND * i / pieces, initial + (final - initial) * i / pieces)
                }
                assertEquals(expected, trip.state.path.rawM, 0.001)
                assertEquals(expected, trip.state.progress.positionM, 0.001)
                assertTrue(trip.state.path.complete)
            }
        }
    }

    @Test
    fun countersRequireEvidence() {
        val trip = Trip(500.0)

        fun counter(
            sec: Long,
            meters: Double,
            proof: Boolean = true,
        ) = trip.send(sec * SECOND, Command.Measure(Observation.Counter(sec * SECOND, meters, "wheel", 0, proof)))
        counter(0, 100.0)
        counter(1, 110.0)
        counter(2, 0.0)
        counter(3, 10.0)
        counter(4, 50.0, false)
        trip.speed(5 * SECOND, 10.0)
        trip.speed(6 * SECOND, 10.0)
        assertEquals(30.0, trip.state.path.rawM)
        assertFalse(trip.state.path.complete)
        assertEquals(Guidance.UNCERTAIN, trip.state.progress.quality)
    }

    @Test
    fun calibrationOnlyChangesFutureIntervals() {
        val trip = Trip(20000.0, timing = Timing(1000 * SECOND, 1000 * SECOND))

        fun calibrate(distance: Double) = trip.send(980 * SECOND, Command.Calibrate(distance))
        trip.speed(0, 10.0)
        trip.speed(980 * SECOND, 10.0)
        repeat(2) {
            assertNull(calibrate(10000.0).error)
            assertEquals(10.0 / 9.8, trip.state.path.factor, 0.000001)
            assertEquals(9800.0, trip.state.path.physicalM)
        }
        val old = trip.state
        assertEquals(Reject.CALIBRATION, calibrate(0.0).error)
        assertSame(old, trip.state)
        trip.speed(1078 * SECOND, 10.0)
        assertEquals(10800.0, trip.state.path.physicalM, 0.001)
        trip.send(1078 * SECOND, Command.Disconnect)
        assertEquals(Reject.CALIBRATION, trip.send(1078 * SECOND, Command.Calibrate(10.0)).error)
        assertEquals(old.path.factor, trip.state.path.factor)
    }

    @Test
    fun invalidInputAndOrdering() {
        val trip = Trip(200.0)
        assertEquals(Reject.CALIBRATION, trip.send(0, Command.Calibrate(1.0)).error)
        trip.speed(0, 3.0)
        assertEquals(Reject.ORDER, trip.speed(0, 5.0).error)
        assertEquals(Reject.VALUE, trip.speed(1, Double.NaN).error)
        assertEquals(Reject.TIME, trip.send(1, Command.Measure(Observation.Speed(2, 1.0, "x", 0))).error)
        assertEquals(Reject.SOURCE, trip.send(1, Command.Measure(Observation.Speed(1, 1.0, "", 0))).error)
        assertEquals(Reject.ORDER, trip.speed(0, 0.0).error)
        assertEquals(Reject.SESSION, trip.engine.accept(Input("other", 99, 2, Command.Stop)).error)
        assertEquals(Reject.ORDER, trip.engine.accept(Input("run", 0, 2, Command.Stop)).error)
        trip.speed(SECOND, 3.0)
        assertEquals(3.0, trip.state.path.rawM)
    }
}
