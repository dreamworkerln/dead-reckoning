package org.deadreckoning.simulation

import org.deadreckoning.core.Destination
import org.deadreckoning.core.Phase
import org.deadreckoning.core.SegmentInput
import org.deadreckoning.core.SessionEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

internal fun plan(vararg lengths: Double): org.deadreckoning.core.Route {
    val engine = SessionEngine()
    check(engine.selectRoute("route", lengths.map { SegmentInput("LEFT", it) }, Destination.TARGET) == null)
    return checkNotNull(engine.route)
}

internal fun Simulation.drain(): List<Frame> =
    buildList {
        while (state == RunState.RUNNING || state == RunState.PAUSED) add(step())
    }

internal fun constant(
    durationMs: Long = 1050,
    sampling: Sampling = Sampling(200),
    faults: List<Fault> = emptyList(),
) = Scenario("steady", listOf(SpeedPoint(0, 10.0), SpeedPoint(durationMs, 10.0)), sampling, faults)

class SimulationTest {
    @Test
    fun urbanReference() {
        val points = listOf(0L, 10000, 40000, 50000, 80000, 90000, 150000, 160000, 220000)
        val speeds = listOf(0, 10, 10, 0, 0, 10, 10, 0, 0)
        val scenario = Scenario("urban", points.mapIndexed { i, t -> SpeedPoint(t, speeds[i].toDouble()) }, Sampling(200))
        val trip = Simulation(scenario, plan(400.0, 400.0, 300.0), "s")
        val frames = trip.drain()
        assertEquals(1101L, trip.scheduled)
        assertEquals(1101L, trip.accepted)
        assertEquals(1100.0, trip.comparison().truthM, 0.001)
        assertEquals(1100.0, trip.snapshot.path.physicalM, 0.001)
        assertEquals(3, frames.flatMap { it.response?.events.orEmpty() }.count { it.thresholdM == 0 })
        assertEquals(Phase.ACTIVE, trip.snapshot.phase)
        assertEquals(RunState.FINISHED, trip.state)
        assertEquals(
            Phase.ENDED,
            trip
                .stop()
                .response
                ?.snapshot
                ?.phase,
        )
    }

    @Test
    fun finiteDrainAndUnmeasuredTail() {
        val trip = Simulation(constant(sampling = Sampling(200, 300)), plan(9.0), "s")
        trip.drain()
        assertEquals(6L, trip.scheduled)
        assertEquals(1_300_000_000L, trip.nowNs)
        assertEquals(1_000_000_000L, trip.comparison().cutoffNs)
        assertEquals(10.0, trip.comparison().cutoffTruthM)
        assertEquals(0.5, trip.comparison().tailM)
        assertEquals(0.0, trip.comparison().errorM)
        assertEquals(1.0, trip.snapshot.progress.overshootM(trip.snapshot.route))
        assertThrows(IllegalStateException::class.java) { trip.step() }
    }

    @Test
    fun interpolationAndQuantization() {
        val truth = TruthProfile(listOf(SpeedPoint(0, 0.0), SpeedPoint(150, 6.0), SpeedPoint(600, 0.0)))
        assertEquals(3.0, truth.speedAt(75))
        assertEquals(0.45, truth.distanceAt(150), 1e-10)
        assertEquals(1.8, truth.totalM, 1e-10)
        assertEquals(6.0, Sampling(200, speedScale = 0.5, quantizationStepMps = 2.0).measure(10.0))
        val misaligned = Scenario("bend", listOf(SpeedPoint(0, 0.0), SpeedPoint(150, 6.0), SpeedPoint(600, 0.0)), Sampling(600))
        val sim = Simulation(misaligned, plan(10.0), "a")
        sim.drain()
        assertEquals(-1.8, sim.comparison().errorM!!, 1e-10)
    }

    @Test
    fun seedAndReplay() {
        val random = Jitter(12345)
        assertEquals(listOf(9, 14, -1, 16, -18), List(5) { random.draw(20) })
        val scenario = constant(sampling = Sampling(200, 80, 20))
        val route = plan(10.0)
        val sim = Simulation(scenario, route, "r")
        val expected = sim.drain()
        val manual = Simulation(scenario, route, "r")
        manual.pause()
        assertEquals(expected, List(expected.size) { manual.step() })
        assertEquals(expected.last().tick.timeNs, manual.nowNs)
    }

    @Test
    fun controls() {
        val trip = Simulation(constant(), plan(80.0), "session")
        trip.pause()
        trip.step()
        assertEquals(RunState.PAUSED, trip.state)
        trip.reanchor(30.0)
        trip.resume()
        trip.step()
        trip.stop()
        assertEquals(RunState.STOPPED, trip.state)
        assertFalse(trip.connected)
        assertThrows(IllegalStateException::class.java) { trip.step() }
    }
}
