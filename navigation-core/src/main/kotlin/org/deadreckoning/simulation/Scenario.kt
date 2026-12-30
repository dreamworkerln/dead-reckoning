package org.deadreckoning.simulation

import org.deadreckoning.core.Timing
import kotlin.math.floor

private const val HALF_STEP = 0.5
private const val DEFAULT_STALE_MS = 1000L
private const val DEFAULT_GAP_MS = 2000L
internal const val MS_NS = 1_000_000L
internal const val MS_S = 1000.0
const val MAX_DURATION_MS = 259_200_000L
const val MAX_ENTRIES = 10_000
const val MAX_COUNT = 2_000_000
const val MAX_LAG_MS = 60_000
const val MAX_PENDING = 8192
const val GENERATOR_VERSION = 1

data class SpeedPoint(
    val timeMs: Long,
    val speedMps: Double,
)

enum class FaultType { DROP, DISCONNECT, DELAY }

data class Fault(
    val type: FaultType,
    val fromMs: Long,
    val toMs: Long,
    val extraDelayMs: Int = 0,
)

data class Sampling(
    val periodMs: Int,
    val latencyMs: Int = 0,
    val jitterMs: Int = 0,
    val speedScale: Double = 1.0,
    val quantizationStepMps: Double? = null,
) {
    internal fun checkBounds(extraMs: Int) {
        require(periodMs in 1..MAX_LAG_MS)
        require(latencyMs in 0..MAX_LAG_MS && jitterMs in 0..latencyMs)
        val lag = latencyMs + jitterMs + extraMs
        require(lag <= MAX_LAG_MS && lag / periodMs < MAX_PENDING)
        require(speedScale.isFinite() && speedScale > 0)
        val step = quantizationStepMps
        if (step != null) require(step.isFinite() && step > 0)
    }

    internal fun measure(speed: Double): Double {
        val scaled = speed * speedScale
        require(scaled.isFinite())
        val step = quantizationStepMps ?: return scaled
        val ratio = scaled / step
        require(ratio.isFinite())
        val units = floor(ratio)
        val result = (if (ratio - units >= HALF_STEP) units + 1 else units) * step
        require(result.isFinite())
        return result
    }
}

class Scenario(
    val id: String,
    points: List<SpeedPoint>,
    val sampling: Sampling,
    faults: List<Fault> = emptyList(),
    val seed: Long = 0,
    val timing: Timing = Timing(DEFAULT_STALE_MS * MS_NS, DEFAULT_GAP_MS * MS_NS),
) {
    val profile = TruthProfile(points)
    val durationMs = profile.durationMs
    val windows: Map<FaultType, List<Fault>>
    val scheduledCount: Long

    init {
        require(id.isNotBlank() && seed >= 0)
        require(faults.size <= MAX_ENTRIES)
        windows = java.util.Map.copyOf(faults.groupBy { it.type }.mapValues { normalize(it.value) })
        sampling.checkBounds(faults.maxOfOrNull { it.extraDelayMs } ?: 0)
        scheduledCount = durationMs / sampling.periodMs + 1
        require(scheduledCount <= MAX_COUNT)
        require(timing.gapNs < Long.MAX_VALUE - (durationMs + MAX_LAG_MS) * MS_NS)
        val peak = sampling.measure(points.maxOf { it.speedMps })
        require((peak * (durationMs / MS_S)).isFinite())
    }

    private fun normalize(windows: List<Fault>): List<Fault> {
        val result = mutableListOf<Fault>()
        for (window in windows.sortedBy { it.fromMs }) {
            require(window.fromMs >= 0 && window.fromMs < window.toMs && window.toMs <= durationMs)
            require(window.extraDelayMs in 0..MAX_LAG_MS)
            require(window.type == FaultType.DELAY || window.extraDelayMs == 0)
            val previous = result.lastOrNull()
            if (previous != null) require(previous.toMs <= window.fromMs)
            if (previous?.toMs == window.fromMs && window.type == FaultType.DISCONNECT) {
                result[result.lastIndex] = previous.copy(toMs = window.toMs)
            } else {
                result.add(window)
            }
        }
        return java.util.List.copyOf(result)
    }
}
