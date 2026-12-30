package org.deadreckoning.simulation

import org.deadreckoning.core.Command
import org.deadreckoning.core.Freshness
import org.deadreckoning.core.Reject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FaultTest {
    private val route = plan(600.0)

    @Test
    fun halfOpenDropAndGap() {
        val short = Simulation(constant(faults = listOf(Fault(FaultType.DROP, 200, 400))), route, "r")
        short.drain()
        assertEquals(1L, short.dropped)
        assertEquals(5L, short.accepted)
        assertTrue(short.snapshot.path.complete)
        assertEquals(10.0, short.snapshot.path.rawM)
        val trip = Simulation(constant(3000, faults = listOf(Fault(FaultType.DROP, 200, 2400))), route, "r")
        val frames = trip.drain()
        val timers = frames.filter { it.tick.stage == Stage.TIMER }
        assertEquals(listOf(1_000_000_000L, 2_000_000_001L), timers.map { it.tick.timeNs })
        assertEquals(
            Freshness.STALE,
            timers
                .first()
                .response
                ?.snapshot
                ?.path
                ?.freshness,
        )
        assertFalse(trip.snapshot.path.complete)
        assertEquals(6.0, trip.snapshot.path.rawM, 1e-8)
        assertNull(trip.comparison().errorM)
    }

    @Test
    fun epochAndQueueCancellation() {
        val faults =
            listOf(
                Fault(FaultType.DISCONNECT, 400, 600),
                Fault(FaultType.DISCONNECT, 600, 800),
                Fault(FaultType.DROP, 400, 800),
                Fault(FaultType.DELAY, 200, 600, 200),
            )
        val trip = Simulation(constant(1200, Sampling(200, 200), faults), route, "r")
        val frames = trip.drain()
        assertEquals(2, frames.count { it.tick.stage == Stage.LINK })
        assertEquals(1L, trip.cancelled)
        assertEquals(2L, trip.dropped)
        val speeds = frames.mapNotNull { (it.input?.command as? Command.Measure)?.observation }
        assertEquals(listOf(0L, 1L, 1L, 1L), speeds.map { it.epoch })
        assertEquals(4.0, trip.snapshot.path.physicalM)
        assertEquals(12.0, trip.comparison().truthM)
    }

    @Test
    fun reorderedDeliveryAndDeadlineTie() {
        val faults = listOf(Fault(FaultType.DELAY, 0, 100, 300))
        val trip = Simulation(constant(faults = faults), route, "r")
        val frames = trip.drain()
        val received = frames.filter { it.tick.stage == Stage.DELIVERY }
        assertEquals(listOf(1L, 0L), received.take(2).map { it.tick.index })
        assertEquals(Reject.ORDER, received[1].response?.error)
        assertEquals(200_000_000L, trip.comparison().firstObservedNs)
        assertFalse(trip.complete)
        assertNull(trip.comparison().errorM)
        assertEquals(1L, trip.rejected)
        assertEquals(8.0, trip.snapshot.path.rawM)
        val tie = Simulation(constant(2000, Sampling(1000)), route, "t")
        assertTrue(tie.drain().none { it.tick.stage == Stage.TIMER })
        assertTrue(tie.snapshot.path.complete)
    }

    @Test
    fun noUsableObservation() {
        val trip = Simulation(constant(sampling = Sampling(200, 1000)), route, "r")
        trip.drain()
        assertNull(trip.comparison().firstObservedNs)
        assertFalse(trip.complete)
        assertNull(trip.comparison().cutoffNs)
        assertNull(trip.comparison().errorM)
        assertEquals(6L, trip.rejected)
        assertEquals(10.5, trip.comparison().truthM)
        val pending = Simulation(constant(sampling = Sampling(200, 999)), route, "p")
        pending.step()
        pending.stop()
        assertEquals(1L, pending.cancelled)
    }

    @Test
    fun lostPrefixIsNotSpeedBias() {
        val lost = Fault(FaultType.DROP, 0, 1000)
        val trip = Simulation(constant(2000, faults = listOf(lost)), route, "p")
        trip.drain()
        val comparison = trip.comparison()
        assertEquals(1_000_000_000L, comparison.firstObservedNs)
        assertEquals(20.0, comparison.cutoffTruthM)
        assertEquals(10.0, trip.snapshot.path.physicalM)
        assertEquals(0.0, comparison.tailM)
        assertFalse(trip.complete)
        assertNull(comparison.errorM)
    }

    @Test
    fun deliveryTimeDoesNotDefineCoverage() {
        val trip = Simulation(constant(sampling = Sampling(200, 300)), route, "late")
        trip.drain()
        assertTrue(trip.complete)
        assertEquals(0L, trip.comparison().firstObservedNs)
        assertEquals(0.0, trip.comparison().errorM)
        assertEquals(0.5, trip.comparison().tailM)
    }

    @Test
    fun gridBounds() {
        assertEquals(MAX_COUNT.toLong(), constant(MAX_COUNT - 1L, Sampling(1)).scheduledCount)
        assertEquals(4321L, constant(MAX_DURATION_MS, Sampling(MAX_LAG_MS)).scheduledCount)
        constant(sampling = Sampling(1, MAX_PENDING - 1))
        assertThrows(IllegalArgumentException::class.java) { constant(sampling = Sampling(1, MAX_PENDING)) }
        assertThrows(IllegalArgumentException::class.java) { constant(MAX_COUNT.toLong(), Sampling(1)) }
        assertThrows(IllegalArgumentException::class.java) { constant(MAX_DURATION_MS + 1, Sampling(MAX_LAG_MS)) }
        assertThrows(IllegalArgumentException::class.java) { constant(sampling = Sampling(1, 0, 1)) }
        assertThrows(IllegalArgumentException::class.java) { constant(sampling = Sampling(0)) }
        assertThrows(IllegalArgumentException::class.java) { constant(sampling = Sampling(100, speedScale = Double.MAX_VALUE)) }
    }
}
