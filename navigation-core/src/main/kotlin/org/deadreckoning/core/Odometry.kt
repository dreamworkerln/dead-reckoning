package org.deadreckoning.core

private const val NS_PER_SECOND = 1_000_000_000.0

data class Timing(
    val staleNs: Long,
    val gapNs: Long,
) {
    init {
        require(staleNs > 0 && staleNs <= gapNs)
    }
}

enum class Freshness { EMPTY, FRESH, STALE, GAP }

enum class Reject {
    SESSION,
    ORDER,
    SOURCE,
    TIME,
    VALUE,
    DELAYED,
    INACTIVE,
    CALIBRATION,
}

sealed interface Observation {
    val observedNs: Long
    val source: String
    val epoch: Long
    val value: Double

    data class Speed(
        override val observedNs: Long,
        override val value: Double,
        override val source: String,
        override val epoch: Long,
    ) : Observation

    data class Counter(
        override val observedNs: Long,
        override val value: Double,
        override val source: String,
        override val epoch: Long,
        val continuous: Boolean,
    ) : Observation
}

data class PathState(
    val referenceValid: Boolean = true,
    val rawM: Double = 0.0,
    val physicalM: Double = 0.0,
    val factor: Double = 1.0,
    val complete: Boolean = true,
    val baseline: Observation? = null,
    val freshness: Freshness = Freshness.EMPTY,
    val connected: Boolean = false,
    val generation: Long = 0,
) {
    fun ageNs(nowNs: Long): Long? = baseline?.let { nowNs - it.observedNs }

    fun advance(
        nowNs: Long,
        timing: Timing,
    ): PathState {
        val age = ageNs(nowNs) ?: return this
        return when {
            age > timing.gapNs -> interrupted(connected)
            age >= timing.staleNs -> copy(freshness = Freshness.STALE)
            else -> this
        }
    }

    fun interrupted(online: Boolean) =
        copy(
            baseline = null,
            complete = false,
            freshness = Freshness.GAP,
            connected = online,
        )

    fun calibrate(referenceM: Double): PathState? {
        val ratio = referenceM / rawM
        if (!referenceValid || !complete || rawM <= 0) return null
        return if (ratio.isFinite() && ratio > 0) copy(factor = ratio) else null
    }
}

internal data class Interval(
    val from: Observation,
    val to: Observation,
) {
    fun distanceAfter(markNs: Long): Double {
        val startNs = maxOf(markNs, from.observedNs)
        val durationNs = to.observedNs - from.observedNs
        val remainingNs = to.observedNs - startNs
        val fraction = remainingNs.toDouble() / durationNs
        if (to is Observation.Counter) return (to.value - from.value) * fraction
        val startSpeed = from.value + (to.value - from.value) * ((startNs - from.observedNs).toDouble() / durationNs)
        return (startSpeed / 2 + to.value / 2) * (remainingNs / NS_PER_SECOND)
    }
}

internal fun Observation.validate(
    nowNs: Long,
    timing: Timing,
    previous: Observation?,
): Reject? =
    when {
        source.isBlank() || epoch < 0 -> Reject.SOURCE
        observedNs < 0 || observedNs > nowNs -> Reject.TIME
        !value.isFinite() || value < 0 -> Reject.VALUE
        nowNs - observedNs >= timing.staleNs -> Reject.DELAYED
        previous != null && observedNs <= previous.observedNs -> Reject.ORDER
        else -> null
    }

private fun Observation.Counter.validDelta(last: Observation.Counter) = continuous && value >= last.value

internal fun Observation.continues(previous: Observation): Boolean {
    if (source != previous.source || epoch != previous.epoch) return false
    return when (this) {
        is Observation.Speed -> previous is Observation.Speed
        is Observation.Counter -> previous is Observation.Counter && validDelta(previous)
    }
}
