package org.deadreckoning.core

private const val EARLY_M = 2000
private const val APPROACH_M = 1000
private const val NEAR_M = 500
private val thresholdsM = listOf(EARLY_M, APPROACH_M, NEAR_M)

enum class Guidance { TRACKING, UNCERTAIN, TARGET_REACHED }

enum class Notice { START, CROSSING, REACHED }

data class AlertId(
    val sessionId: String,
    val routeId: String,
    val cycle: Long,
    val target: Int,
    val thresholdM: Int,
    val notice: Notice,
)

data class GuidanceStep(
    val state: Progress,
    val events: List<AlertId> = emptyList(),
    val voice: AlertId? = null,
)

data class Progress(
    val positionM: Double = 0.0,
    val cycle: Long = 0,
    val quality: Guidance = Guidance.TRACKING,
    val markNs: Long? = null,
    val ledger: Set<AlertId> = emptySet(),
) {
    fun target(route: Route): Int {
        val index = route.segments.binarySearchBy(positionM) { it.startM }
        return if (index >= 0) index + 1 else -index - 1
    }

    fun remainingM(route: Route): Double = route.boundary(target(route)) - positionM

    fun overshootM(route: Route): Double = (positionM - route.totalM).coerceAtLeast(0.0)
}

private fun Route.boundary(index: Int): Double = segments.getOrNull(index)?.startM ?: totalM

internal class GuidancePlan(
    private val session: String,
    private val route: Route,
) {
    private fun Progress.alert(
        index: Int,
        threshold: Int,
        kind: Notice,
    ) = AlertId(session, route.id, cycle, index, threshold, kind)

    private fun Progress.publish(
        alerts: List<AlertId>,
        audible: Boolean,
    ): GuidanceStep {
        val fresh = alerts.filterNot { it in ledger }
        val voice = fresh.lastOrNull { it.target == target(route) && audible }
        return GuidanceStep(copy(ledger = java.util.Set.copyOf(ledger + fresh)), java.util.List.copyOf(fresh), voice)
    }

    fun initial(
        state: Progress,
        audible: Boolean,
    ): GuidanceStep {
        val warning = thresholdsM.lastOrNull { it >= state.remainingM(route) }
        if (warning == null || state.positionM >= route.totalM) return GuidanceStep(state)
        return state.publish(listOf(state.alert(state.target(route), warning, Notice.START)), audible)
    }

    fun correct(
        old: Progress,
        positionM: Double,
        timeNs: Long,
        path: PathState,
    ): GuidanceStep {
        if (positionM == old.positionM && old.quality != Guidance.UNCERTAIN) return GuidanceStep(old)
        val state =
            old.copy(
                positionM = positionM,
                cycle = if (positionM < old.positionM) old.cycle + 1 else old.cycle,
                quality =
                    when {
                        positionM == route.totalM -> Guidance.TARGET_REACHED
                        path.freshness == Freshness.FRESH -> Guidance.TRACKING
                        else -> Guidance.UNCERTAIN
                    },
                markNs = timeNs,
            )
        return if (positionM > old.positionM) initial(state, path.freshness == Freshness.FRESH) else GuidanceStep(state)
    }

    fun move(
        old: Progress,
        distanceM: Double,
        audible: Boolean,
    ): GuidanceStep {
        val position = old.positionM + distanceM
        val updated = old.copy(positionM = position, markNs = null)
        if (old.quality != Guidance.TRACKING) return GuidanceStep(updated)
        val reached = position >= route.totalM
        val state = if (reached) updated.copy(quality = Guidance.TARGET_REACHED) else updated
        val events = mutableListOf<AlertId>()
        for (index in old.target(route)..state.target(route)) {
            val end = route.boundary(index)
            for (threshold in thresholdsM) {
                if (end - old.positionM > threshold &&
                    end - position <= threshold &&
                    end - threshold > route.segments[index - 1].startM
                ) {
                    events.add(state.alert(index, threshold, Notice.CROSSING))
                }
            }
            if (position >= end) events.add(state.alert(index, 0, Notice.REACHED))
        }
        return state.publish(events, audible)
    }
}
