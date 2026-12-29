package org.deadreckoning.core

enum class Maneuver {
    DEPART,
    STRAIGHT,
    LEFT,
    RIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    SHARP_LEFT,
    SHARP_RIGHT,
    U_TURN,
    ENTER_ROUNDABOUT,
    LEAVE_ROUNDABOUT,
    EXIT_LEFT,
    EXIT_RIGHT,
    NONE,
}

enum class Destination {
    ARRIVE,
    TARGET,
}

data class SegmentInput(
    val maneuver: String,
    val distanceM: Double?,
)

data class Segment(
    val startM: Double,
    val maneuver: Maneuver,
    val distanceM: Double,
)

class Route internal constructor(
    val id: String,
    segments: List<Segment>,
    val totalM: Double,
    val destination: Destination,
) {
    val segments: List<Segment> = java.util.List.copyOf(segments)
}

enum class RouteError {
    EMPTY_ID,
    EMPTY_ROUTE,
    INVALID_MANEUVER,
    INVALID_DISTANCE,
    UNREPRESENTABLE_END,
}

class SessionEngine {
    var route: Route? = null
        private set

    fun selectRoute(
        id: String,
        inputs: List<SegmentInput>,
        destination: Destination,
    ): RouteError? {
        if (id.isBlank()) return RouteError.EMPTY_ID
        if (inputs.isEmpty()) return RouteError.EMPTY_ROUTE
        val segments = mutableListOf<Segment>()
        var startM = 0.0
        for (input in inputs) {
            val maneuver = Maneuver.entries.find { it.name == input.maneuver }
                ?: return RouteError.INVALID_MANEUVER
            val lengthM = input.distanceM ?: return RouteError.INVALID_DISTANCE
            if (!lengthM.isFinite() || lengthM <= 0.0) return RouteError.INVALID_DISTANCE
            val endM = startM + lengthM
            if (!endM.isFinite() || endM <= startM) return RouteError.UNREPRESENTABLE_END
            segments.add(Segment(startM, maneuver, lengthM))
            startM = endM
        }
        route = Route(id, segments, startM, destination)
        return null
    }
}
