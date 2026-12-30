package org.deadreckoning.host

import org.deadreckoning.core.Route
import org.deadreckoning.simulation.GENERATOR_VERSION
import org.deadreckoning.simulation.RunState
import org.deadreckoning.simulation.Scenario
import org.deadreckoning.simulation.Simulation
import org.deadreckoning.simulation.Stage
import java.io.IOException
import java.nio.file.Path

private const val NS_PER_MS = 1_000_000L

internal class EventWriteFailure(
    cause: IOException,
) : IOException(cause.message, cause)

internal class SimulationHost(
    private val emit: (String) -> Unit,
) {
    private var scenario: Scenario? = null
    private var route: Route? = null
    private var sessionNumber = 0L
    private var eventSeq = 0L
    private val pacing = Pacing()
    var simulation: Simulation? = null
        private set
    var closing = false
        private set

    private val active get() = simulation?.takeUnless { it.state == RunState.STOPPED }

    fun execute(
        command: String,
        args: Fields,
    ): Fields =
        when (command) {
            "hello", "status" -> {
                args.only()
                status()
            }
            "sim.load", "route.select" -> select(command, args)
            "sim.start" -> start(args)
            "shutdown" -> {
                args.only()
                stop()
                closing = true
                status()
            }
            else -> control(command, args)
        }

    private fun select(
        command: String,
        args: Fields,
    ): Fields {
        args.only("path")
        verify(active == null, "INVALID_STATE")
        val file = Path.of(args.string("path"))
        if (command == "sim.load") scenario = loadScenario(file) else route = loadRoute(file)
        simulation = null
        return status()
    }

    private fun start(args: Fields): Fields {
        args.only("rate", "mode")
        verify("mode" !in args || args["mode"] == "SIM", "UNSUPPORTED_MODE")
        verify(active == null, "INVALID_STATE")
        val profile = scenario ?: throw ProtocolFailure("INVALID_STATE")
        val plan = route ?: throw ProtocolFailure("INVALID_STATE")
        val rate = if ("rate" in args) args.rate() else 1.0
        val run = Simulation(profile, plan, "sim-" + (++sessionNumber))
        simulation = run
        pacing.newSession(rate)
        event("session.started")
        publish(run.start)
        event("sim.state", status())
        return status()
    }

    private fun control(
        command: String,
        args: Fields,
    ): Fields {
        val run = active ?: throw ProtocolFailure("INVALID_STATE")
        when (command) {
            "sim.setRate" -> {
                args.only("rate")
                check(run.state != RunState.FINISHED)
                pacing.reset(args.rate())
            }
            "nav.reanchor" -> {
                val previous = run.snapshot.progress.target(run.snapshot.route)
                val frame = run.reanchor(run.snapshot.route.anchor(args))
                verify(frame.response?.error == null, "INVALID_ANCHOR")
                event("navigation.reanchored", mapOf("positionM" to run.snapshot.progress.positionM))
                publish(frame)
                targetChanged(run, previous)
            }
            else -> {
                args.only()
                changeState(run, command)
            }
        }
        return status()
    }

    private fun changeState(
        run: Simulation,
        command: String,
    ) {
        when (command) {
            "sim.pause" -> {
                run.pause()
                pacing.freeze()
            }
            "sim.resume" -> {
                run.resume()
                pacing.resume()
            }
            "sim.step" -> {
                check(run.state == RunState.PAUSED)
                advance()
                pacing.reset(pacing.rate)
                return
            }
            "sim.stop" -> {
                stop()
                return
            }
            else -> throw ProtocolFailure("UNKNOWN_COMMAND")
        }
        event("sim.state", mapOf("simState" to run.state))
    }

    fun stop(announce: Boolean = true) {
        if (!announce) closing = true
        val run = active ?: return
        run.stop()
        if (announce) event("session.ended", status())
    }

    fun waitNs(): Long {
        val run = simulation
        return if (run != null && run.state == RunState.RUNNING) {
            pacing.waitNs(run.nextNs - run.nowNs)
        } else {
            Long.MAX_VALUE
        }
    }

    fun advance() {
        val run = checkNotNull(simulation)
        val old = run.snapshot
        val previousNs = run.nowNs
        val frame = run.step()
        pacing.consumed(run.nowNs - previousNs)
        if (old.path.freshness != run.snapshot.path.freshness || frame.tick.stage == Stage.LINK) {
            event("measurement.qualityChanged", quality(run))
        }
        publish(frame)
        targetChanged(run, old.progress.target(old.route))
        if (run.state == RunState.FINISHED) event("sim.finished", status())
    }

    internal fun event(
        name: String,
        data: Fields = emptyMap(),
    ) {
        val run = checkNotNull(simulation)
        val line =
            json(
                mapOf(
                    "v" to 1,
                    "type" to "event",
                    "eventSeq" to ++eventSeq,
                    "event" to name,
                    "sessionId" to run.sessionId,
                    "logicalTimeNs" to run.nowNs.toString(),
                    "payload" to data,
                ),
            )
        try {
            emit(line)
        } catch (problem: IOException) {
            stop(announce = false)
            throw EventWriteFailure(problem)
        }
    }

    fun status(): Fields =
        mapOf(
            "apiVersion" to 1,
            "source" to "SYNTHETIC",
            "modes" to listOf("SIM"),
            "scenarioVersions" to listOf(1),
            "routeVersions" to listOf(1),
            "generatorVersion" to GENERATOR_VERSION,
            "limits" to limits,
            "scenarioId" to scenario?.id,
            "durationMs" to scenario?.durationMs,
            "seed" to scenario?.seed?.toString(),
            "routeId" to route?.id,
            "distanceM" to route?.totalM,
            "staleMs" to scenario?.timing?.staleNs?.div(NS_PER_MS),
            "gapMs" to scenario?.timing?.gapNs?.div(NS_PER_MS),
            "rate" to if (pacing.rate == null) "max" else pacing.rate,
        ) + (simulation?.let { details(it) } ?: mapOf("simState" to "IDLE", "quality" to null, "progress" to null))
}
