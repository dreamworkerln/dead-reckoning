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

    override fun equals(other: Any?): Boolean =
        other is Route &&
            id == other.id &&
            segments == other.segments &&
            totalM == other.totalM &&
            destination == other.destination

    override fun hashCode(): Int = java.util.Objects.hash(id, segments, totalM, destination)
}

enum class RouteError {
    ACTIVE_SESSION,
    EMPTY_ID,
    EMPTY_ROUTE,
    INVALID_MANEUVER,
    INVALID_DISTANCE,
    UNREPRESENTABLE_END,
}
