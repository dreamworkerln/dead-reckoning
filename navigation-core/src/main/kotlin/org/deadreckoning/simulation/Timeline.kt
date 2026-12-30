package org.deadreckoning.simulation

import org.deadreckoning.core.Command
import org.deadreckoning.core.Observation
import org.deadreckoning.core.PathState
import java.util.PriorityQueue

enum class Stage { CONTROL, LINK, SAMPLE, DELIVERY, TIMER, END }

data class Tick(
    val timeNs: Long,
    val stage: Stage,
    val command: Command? = null,
    val index: Long? = null,
)

private data class Packet(
    val dueNs: Long,
    val index: Long,
    val observation: Observation.Speed,
)

private class Windows(
    private val windows: List<Fault>,
) {
    private var cursor = 0

    fun active(timeMs: Long): Fault? {
        while (cursor < windows.size && windows[cursor].toMs <= timeMs) cursor++
        return windows.getOrNull(cursor)?.takeIf { it.fromMs <= timeMs }
    }
}

/** Streaming scheduler. Only two freshness deadlines can be live at once. */
class Timeline(
    private val scenario: Scenario,
) {
    private val pending = PriorityQueue(compareBy(Packet::dueNs, Packet::index))
    private val drops = Windows(scenario.windows[FaultType.DROP].orEmpty())
    private val delays = Windows(scenario.windows[FaultType.DELAY].orEmpty())
    private val links = scenario.windows[FaultType.DISCONNECT].orEmpty()
    private val random = Jitter(scenario.seed)
    private var linkIndex = 0
    private var epoch = 0L
    private var deadline = Long.MAX_VALUE
    private var generation = 0L
    private var gap = Long.MAX_VALUE
    private var currentNs = 0L
    private val end = scenario.durationMs * MS_NS
    var online = true
        private set
    var scheduled = 0L
        private set
    var cancelled = 0L
        private set
    var dropped = 0L
        private set
    var finished = false
        private set

    private fun boundary(): Long {
        val window = links.getOrNull(linkIndex) ?: return Long.MAX_VALUE
        return (if (online) window.fromMs else window.toMs) * MS_NS
    }

    private fun pollTime(): Long {
        if (scheduled >= scenario.scheduledCount) return Long.MAX_VALUE
        return scheduled * scenario.sampling.periodMs * MS_NS
    }

    fun nextNs(): Long {
        check(!finished)
        val acquisition = pollTime()
        val delivery = pending.peek()?.dueNs ?: Long.MAX_VALUE
        val horizon = if (acquisition == Long.MAX_VALUE && pending.isEmpty()) maxOf(currentNs, end) else Long.MAX_VALUE
        return minOf(boundary(), acquisition, delivery, deadline, horizon)
    }

    fun step(): Tick {
        val now = nextNs()
        currentNs = now
        return when (now) {
            boundary() -> link(now)
            pollTime() -> acquire(now)
            pending.peek()?.dueNs -> {
                val packet = pending.remove()
                Tick(now, Stage.DELIVERY, Command.Measure(packet.observation), packet.index)
            }
            deadline -> {
                deadline = gap
                gap = Long.MAX_VALUE
                Tick(now, Stage.TIMER, Command.Timer(generation))
            }
            else -> {
                cancel()
                Tick(now, Stage.END)
            }
        }
    }

    fun synchronize(path: PathState) {
        val sample = path.baseline
        if (sample == null) {
            deadline = Long.MAX_VALUE
            gap = Long.MAX_VALUE
        } else if (path.generation != generation) {
            generation = path.generation
            deadline = sample.observedNs + scenario.timing.staleNs
            gap = sample.observedNs + scenario.timing.gapNs + 1
        }
    }

    private fun link(now: Long): Tick {
        online = !online
        if (online) {
            epoch++
            linkIndex++
        } else {
            clearQueue()
        }
        return Tick(now, Stage.LINK, if (online) null else Command.Disconnect)
    }

    private fun acquire(now: Long): Tick {
        val ms = now / MS_NS
        val config = scenario.sampling
        val jitter = random.draw(config.jitterMs)
        val index = scheduled++
        if (!online || drops.active(ms) != null) {
            dropped++
        } else {
            val lag = config.latencyMs + jitter + (delays.active(ms)?.extraDelayMs ?: 0)
            val value = config.measure(scenario.profile.speedAt(ms))
            val speed = Observation.Speed(now, value, "sim.speed", epoch)
            pending.add(Packet(now + lag * MS_NS, index, speed))
        }
        return Tick(now, Stage.SAMPLE, index = index)
    }

    private fun clearQueue() {
        cancelled += pending.size
        pending.clear()
    }

    fun cancel() {
        clearQueue()
        finished = true
        deadline = Long.MAX_VALUE
        gap = Long.MAX_VALUE
    }
}
