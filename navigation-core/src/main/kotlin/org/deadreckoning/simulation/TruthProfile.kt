package org.deadreckoning.simulation

/** Exact segment areas for the linear profile, independent of the observation grid. */
class TruthProfile(
    points: List<SpeedPoint>,
) {
    private val knots = java.util.List.copyOf(points)
    private val prefix: DoubleArray
    val durationMs: Long get() = knots.last().timeMs
    val totalM: Double get() = prefix.last()

    init {
        require(points.size in 2..MAX_ENTRIES)
        require(points.first().timeMs == 0L && durationMs in 1..MAX_DURATION_MS)
        prefix = DoubleArray(points.size)
        points.forEachIndexed { index, point ->
            require(point.speedMps.isFinite() && point.speedMps >= 0)
            if (index > 0) {
                val previous = knots[index - 1]
                require(point.timeMs > previous.timeMs)
                val mean = previous.speedMps / 2 + point.speedMps / 2
                prefix[index] = prefix[index - 1] + mean * ((point.timeMs - previous.timeMs) / MS_S)
                require(prefix[index].isFinite())
            }
        }
    }

    private fun left(ms: Long): Int {
        require(ms in 0..durationMs)
        val index = knots.binarySearchBy(ms) { it.timeMs }
        return if (index >= 0) index else -index - 2
    }

    fun speedAt(ms: Long): Double {
        val i = left(ms)
        val a = knots[i]
        if (ms == a.timeMs) return a.speedMps
        val b = knots[i + 1]
        val part = (ms - a.timeMs).toDouble() / (b.timeMs - a.timeMs)
        return a.speedMps + (b.speedMps - a.speedMps) * part
    }

    fun distanceAt(ms: Long): Double {
        val i = left(ms)
        val a = knots[i]
        val mean = a.speedMps / 2 + speedAt(ms) / 2
        return prefix[i] + mean * ((ms - a.timeMs) / MS_S)
    }
}

private const val FIRST_SHIFT = 30

private const val SECOND_SHIFT = 27

private const val FINAL_SHIFT = 31

private const val SIGN_BIT = 63

internal class Jitter(
    seed: Long,
) {
    private var state = seed.toULong()

    private fun next(): ULong {
        state += 0x9E3779B97F4A7C15uL
        var v = state
        v = (v xor (v shr FIRST_SHIFT)) * 0xBF58476D1CE4E5B9uL
        v = (v xor (v shr SECOND_SHIFT)) * 0x94D049BB133111EBuL
        return v xor (v shr FINAL_SHIFT)
    }

    fun draw(radius: Int): Int {
        val width = (radius * 2 + 1).toULong()
        val domain = 1uL shl SIGN_BIT
        val limit = domain - domain % width
        var value = next() shr 1
        while (value >= limit) value = next() shr 1
        return (value % width).toInt() - radius
    }
}
