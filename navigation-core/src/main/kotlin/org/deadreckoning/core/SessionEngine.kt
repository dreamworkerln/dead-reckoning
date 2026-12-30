package org.deadreckoning.core

enum class Phase { READY, ACTIVE, ENDED }

sealed interface Command {
    data object Start : Command

    data object Stop : Command

    data object Disconnect : Command

    data object TimebaseBreak : Command

    data object OffRoute : Command

    data class Timer(
        val generation: Long,
    ) : Command

    data class Measure(
        val observation: Observation,
    ) : Command

    data class Reanchor(
        val positionM: Double,
    ) : Command

    data class Calibrate(
        val referenceM: Double,
    ) : Command
}

data class Input(
    val sessionId: String,
    val sequence: Long,
    val nowNs: Long,
    val command: Command,
)

data class Snapshot(
    val sessionId: String,
    val route: Route,
    val timing: Timing,
    val sequence: Long = -1,
    val nowNs: Long = 0,
    val lifetime: MeasurementLifetime = MeasurementLifetime(),
    val phase: Phase = Phase.READY,
    val path: PathState = PathState(),
    val progress: Progress = Progress(),
)

data class Response(
    val snapshot: Snapshot,
    val error: Reject? = null,
    val events: List<AlertId> = emptyList(),
    val voice: AlertId? = null,
)

class SessionEngine {
    var route: Route? = null
        private set

    private var current: Snapshot? = null

    fun prepare(
        sessionId: String,
        timing: Timing,
    ): Snapshot {
        require(sessionId.isNotBlank())
        check(current?.phase != Phase.ACTIVE)
        val state = Snapshot(sessionId, checkNotNull(route), timing)
        current = state
        return state
    }

    fun accept(input: Input): Response {
        val state = checkNotNull(current)
        val result = state.process(input)
        current = result.snapshot
        return result
    }

    companion object {
        fun restore(
            checkpoint: Snapshot,
            continuous: Boolean,
        ): SessionEngine {
            val engine = SessionEngine()
            engine.route = checkpoint.route
            engine.current =
                if (continuous || checkpoint.phase != Phase.ACTIVE) checkpoint else checkpoint.breakSource(false)
            return engine
        }
    }

    fun selectRoute(
        id: String,
        inputs: List<SegmentInput>,
        destination: Destination,
    ): RouteError? =
        when {
            current?.phase == Phase.ACTIVE -> RouteError.ACTIVE_SESSION
            id.isBlank() -> RouteError.EMPTY_ID
            inputs.isEmpty() -> RouteError.EMPTY_ROUTE
            else -> buildRoute(id, inputs, destination)
        }

    private fun buildRoute(
        id: String,
        inputs: List<SegmentInput>,
        destination: Destination,
    ): RouteError? {
        val segments = mutableListOf<Segment>()
        var startM = 0.0
        for (input in inputs) {
            val error = appendSegment(input, startM, segments)
            if (error != null) return error
            startM += segments.last().distanceM
        }
        current = null
        route = Route(id, segments, startM, destination)
        return null
    }

    private fun appendSegment(
        input: SegmentInput,
        startM: Double,
        segments: MutableList<Segment>,
    ): RouteError? {
        val maneuver = Maneuver.entries.find { it.name == input.maneuver }
        val lengthM = input.distanceM
        return when {
            maneuver == null -> RouteError.INVALID_MANEUVER

            lengthM == null || !lengthM.isFinite() || lengthM <= 0.0 -> RouteError.INVALID_DISTANCE
            !(startM + lengthM).isFinite() || startM + lengthM <= startM -> RouteError.UNREPRESENTABLE_END
            else -> {
                segments.add(Segment(startM, maneuver, lengthM))
                null
            }
        }
    }
}
