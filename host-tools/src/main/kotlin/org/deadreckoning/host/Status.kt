package org.deadreckoning.host

import org.deadreckoning.core.Route
import org.deadreckoning.simulation.Frame
import org.deadreckoning.simulation.RunState
import org.deadreckoning.simulation.Simulation
import kotlin.math.ceil

internal fun Fields.rate(): Double? {
    if (getValue("rate") == "max") return null
    val speed = number("rate")
    require(speed.isFinite() && speed > 0)
    return speed
}

internal fun Route.anchor(args: Fields): Double {
    if ("waypoint" in args) {
        args.only("waypoint")
        val index = Math.toIntExact(args.integer("waypoint"))
        require(index in 0..segments.size)
        return segments.getOrNull(index)?.startM ?: totalM
    }
    args.only("targetId", "remainingM")
    val id = args.string("targetId")
    val index = id.removePrefix("turn-").toInt()
    require(id == "turn-$index" && index in 1..segments.size)
    val length = segments[index - 1].distanceM
    val remaining = args.number("remainingM")
    require(remaining in 0.0..length)
    return (segments.getOrNull(index)?.startM ?: totalM) - remaining
}

internal fun quality(sim: Simulation): Fields =
    mapOf(
        "connected" to sim.connected,
        "freshness" to sim.snapshot.path.freshness,
        "complete" to sim.complete,
        "guidance" to sim.snapshot.progress.quality,
    )

internal fun details(sim: Simulation): Fields {
    val state = sim.snapshot
    val comparison = sim.comparison()
    val progress = state.progress
    return mapOf(
        "sessionId" to sim.sessionId,
        "simState" to sim.state,
        "lifecycle" to state.phase,
        "logicalTimeNs" to sim.nowNs.toString(),
        "finishedAtNs" to sim.nowNs.takeIf { sim.state == RunState.FINISHED }?.toString(),
        "quality" to quality(sim),
        "progress" to
            mapOf(
                "positionM" to progress.positionM,
                "targetId" to "turn-" + progress.target(state.route),
                "remainingM" to progress.remainingM(state.route),
                "overshootM" to progress.overshootM(state.route),
            ),
        "scheduled" to sim.scheduled,
        "accepted" to sim.accepted,
        "rejected" to sim.rejected,
        "dropped" to sim.dropped,
        "cancelled" to sim.cancelled,
        "physicalM" to state.path.physicalM,
        "truthM" to comparison.truthM,
        "firstObservedNs" to comparison.firstObservedNs?.toString(),
        "cutoffNs" to comparison.cutoffNs?.toString(),
        "cutoffTruthM" to comparison.cutoffTruthM,
        "tailM" to comparison.tailM,
        "errorM" to comparison.errorM,
    )
}

/** Wall time controls waiting only. Step order and timestamps come from the virtual clock. */
internal class Pacing(
    private val clock: () -> Long = System::nanoTime,
) {
    var rate: Double? = null
        private set
    private var startNs = clock()
    private var consumedNs = 0L
    private var pausedAt: Long? = null

    fun newSession(value: Double?) {
        pausedAt = null
        reset(value)
    }

    fun reset(value: Double?) {
        rate = value
        startNs = clock()
        consumedNs = 0
        if (pausedAt != null) pausedAt = startNs
    }

    fun freeze() {
        pausedAt = clock()
    }

    fun resume() {
        startNs += clock() - checkNotNull(pausedAt)
        pausedAt = null
    }

    fun waitNs(deltaNs: Long): Long {
        val scale = rate ?: return 0
        val budget = ceil((deltaNs + consumedNs) / scale).toLong()
        val elapsed = (pausedAt ?: clock()) - startNs
        return (budget - elapsed).coerceAtLeast(0)
    }

    fun consumed(deltaNs: Long) {
        consumedNs += deltaNs
    }
}

internal fun SimulationHost.publish(frame: Frame) {
    val result = frame.response ?: return
    for (alert in result.events) {
        val name = if (alert.thresholdM == 0) "navigation.targetReached" else "navigation.crossing"
        val payload =
            mapOf(
                "targetId" to "turn-" + alert.target,
                "cycle" to alert.cycle,
                "remainingM" to
                    (
                        (
                            result.snapshot.route.segments
                                .getOrNull(alert.target)
                                ?.startM ?: result.snapshot.route.totalM
                        ) -
                            result.snapshot.progress.positionM
                    ),
                "thresholdM" to alert.thresholdM,
                "notice" to alert.notice,
                "coreSequence" to result.snapshot.sequence.toString(),
                "voice" to (alert == result.voice),
            )
        event(name, payload)
    }
}

internal fun SimulationHost.targetChanged(
    run: Simulation,
    previous: Int,
) {
    val target = run.snapshot.progress.target(run.snapshot.route)
    if (previous != target) event("navigation.targetChanged", mapOf("targetId" to "turn-$target"))
}
