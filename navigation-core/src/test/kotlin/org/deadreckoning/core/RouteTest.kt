package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class RouteTest {
    private val engine = SessionEngine()
    private val first = SegmentInput("DEPART", 16.0)

    @Test
    fun actionsBelongToSegmentStarts() {
        val inputs = mutableListOf(first, SegmentInput("LEFT", 168.0), SegmentInput("RIGHT", 261.0))
        assertNull(engine.selectRoute("trip", inputs, Destination.ARRIVE))
        inputs.clear()
        val route = requireNotNull(engine.route)
        assertEquals(listOf(0.0, 16.0, 184.0), route.segments.map { it.startM })
        assertEquals(listOf(Maneuver.DEPART, Maneuver.LEFT, Maneuver.RIGHT), route.segments.map { it.maneuver })
        assertEquals(445.0, route.totalM)
        assertEquals(Destination.ARRIVE, route.destination)
    }

    @Test
    fun rejectedReplacementPreservesSingleTarget() {
        assertNull(engine.selectRoute("single", listOf(first), Destination.TARGET))
        val active = requireNotNull(engine.route)
        assertEquals(16.0, active.totalM)
        assertEquals(Destination.TARGET, active.destination)

        fun reject(
            error: RouteError,
            inputs: List<SegmentInput>,
            id: String = "other",
        ) {
            assertEquals(error, engine.selectRoute(id, inputs, Destination.ARRIVE))
            assertSame(active, engine.route)
        }

        reject(RouteError.EMPTY_ID, listOf(first), " ")
        reject(RouteError.EMPTY_ROUTE, emptyList())
        for (type in listOf("UNKNOWN", "ARRIVE", "TARGET", "unsupported")) {
            reject(RouteError.INVALID_MANEUVER, listOf(first, SegmentInput(type, 1.0)))
        }
        for (value in listOf(null, 0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            reject(RouteError.INVALID_DISTANCE, listOf(first, SegmentInput("NONE", value)))
        }
        val huge = SegmentInput("NONE", Double.MAX_VALUE)
        reject(RouteError.UNREPRESENTABLE_END, listOf(huge, huge))
        reject(RouteError.UNREPRESENTABLE_END, listOf(huge, first))
    }
}
