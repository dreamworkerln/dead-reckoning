package org.deadreckoning.simulation

import org.deadreckoning.core.Command
import org.deadreckoning.core.Input
import org.deadreckoning.core.Response
import org.deadreckoning.core.Route
import org.deadreckoning.core.Snapshot
import org.deadreckoning.core.process

enum class RunState { RUNNING, PAUSED, FINISHED, STOPPED }

data class Frame(
    val tick: Tick,
    val input: Input?,
    val response: Response?,
)

data class Comparison(
    val truthM: Double,
    val firstObservedNs: Long?,
    val cutoffNs: Long?,
    val cutoffTruthM: Double?,
    val tailM: Double?,
    val errorM: Double?,
)

class Simulation(
    val scenario: Scenario,
    route: Route,
    val sessionId: String,
) {
    private val clock = Timeline(scenario)
    private var sequence = 0L
    var state = RunState.RUNNING
        private set
    var nowNs = 0L
        private set
    var accepted = 0L
        private set
    var rejected = 0L
        private set
    var firstObservedNs: Long? = null
        private set
    val complete get() = firstObservedNs == 0L && snapshot.path.complete
    var cutoffNs: Long? = null
        private set
    var snapshot = Snapshot(sessionId, route, scenario.timing)
        private set

    init {
        require(sessionId.isNotBlank())
    }

    val start = submit(Command.Start)
    val scheduled get() = clock.scheduled
    val cancelled get() = clock.cancelled
    val dropped get() = clock.dropped
    val connected get() = clock.online && state != RunState.STOPPED
    val nextNs get() = clock.nextNs()

    private fun submit(command: Command): Frame {
        val input = Input(sessionId, sequence++, nowNs, command)
        val result = snapshot.process(input)
        snapshot = result.snapshot
        clock.synchronize(snapshot.path)
        if (command is Command.Measure) {
            if (result.error == null) {
                if (accepted == 0L) firstObservedNs = command.observation.observedNs
                cutoffNs = command.observation.observedNs
                accepted++
            } else {
                rejected++
            }
        }
        return Frame(Tick(nowNs, Stage.CONTROL, command), input, result)
    }

    fun step(): Frame {
        check(state == RunState.RUNNING || state == RunState.PAUSED)
        val tick = clock.step()
        nowNs = tick.timeNs
        if (clock.finished) state = RunState.FINISHED
        val command = tick.command ?: return Frame(tick, null, null)
        return submit(command).copy(tick = tick)
    }

    fun pause() {
        check(state == RunState.RUNNING)
        state = RunState.PAUSED
    }

    fun resume() {
        check(state == RunState.PAUSED)
        state = RunState.RUNNING
    }

    fun reanchor(positionM: Double): Frame {
        check(state != RunState.STOPPED)
        require(positionM in 0.0..snapshot.route.totalM)
        return submit(Command.Reanchor(positionM))
    }

    fun stop(): Frame {
        check(state != RunState.STOPPED)
        clock.cancel()
        state = RunState.STOPPED
        return submit(Command.Stop)
    }

    fun comparison(): Comparison {
        val truth = scenario.profile
        val reference = cutoffNs?.let { truth.distanceAt(it / MS_NS) }
        return Comparison(
            truth.totalM,
            firstObservedNs,
            cutoffNs,
            reference,
            reference?.let { truth.totalM - it },
            reference?.takeIf { complete }?.let { snapshot.path.physicalM - it },
        )
    }
}
