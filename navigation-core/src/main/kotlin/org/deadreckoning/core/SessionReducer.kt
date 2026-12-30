package org.deadreckoning.core

internal fun Snapshot.lost(connected: Boolean): Snapshot =
    copy(
        path = path.interrupted(connected),
        progress = progress.copy(quality = Guidance.UNCERTAIN, markNs = null),
    )

internal fun Snapshot.guided(step: GuidanceStep) =
    Response(
        copy(progress = step.state),
        events = step.events,
        voice = step.voice,
    )

private fun Snapshot.at(input: Input): Snapshot {
    val aged = path.advance(input.nowNs, timing)
    val advanced = copy(sequence = input.sequence, nowNs = input.nowNs, path = aged)
    return if (aged.freshness == Freshness.GAP && path.baseline != null) advanced.lost(aged.connected) else advanced
}

internal fun Snapshot.process(input: Input): Response {
    val command = input.command
    return when {
        input.sessionId != sessionId -> Response(this, Reject.SESSION)
        input.sequence <= sequence || input.nowNs < nowNs -> Response(this, Reject.ORDER)
        command == Command.Start && phase == Phase.READY ->
            copy(
                phase = Phase.ACTIVE,
                sequence = input.sequence,
                nowNs = input.nowNs,
                lifetime = MeasurementLifetime(input.nowNs),
            ).guided(GuidancePlan(sessionId, route).initial(progress, true))
        command is Command.Timer && (phase == Phase.ENDED || command.generation != path.generation) -> Response(this)
        phase != Phase.ACTIVE -> Response(this, Reject.INACTIVE)
        else -> handle(input, command)
    }
}

private fun Snapshot.handle(
    input: Input,
    command: Command,
): Response {
    val next = at(input)
    val result = next.applyCommand(command)
    return if (result.error != null && command !is Command.Measure) Response(this, result.error) else result
}

private fun Snapshot.applyCommand(command: Command): Response =
    when (command) {
        Command.Start -> Response(this, Reject.INACTIVE)
        Command.Stop -> Response(copy(phase = Phase.ENDED))
        Command.Disconnect -> Response(breakSource(false))
        Command.TimebaseBreak -> Response(breakSource(path.connected))
        Command.OffRoute ->
            Response(
                copy(
                    path = path.copy(referenceValid = false),
                    progress = progress.copy(quality = Guidance.UNCERTAIN, markNs = null),
                ),
            )
        is Command.Timer -> Response(this)
        is Command.Measure -> measure(command.observation)
        is Command.Calibrate -> {
            val calibrated = path.calibrate(command.referenceM)
            if (calibrated == null) Response(this, Reject.CALIBRATION) else Response(copy(path = calibrated))
        }
        is Command.Reanchor -> {
            if (command.positionM !in 0.0..route.totalM) {
                Response(this, Reject.VALUE)
            } else {
                val step = GuidancePlan(sessionId, route).correct(progress, command.positionM, nowNs, path)
                val eligible = path.referenceValid && command.positionM == progress.positionM
                copy(path = path.copy(referenceValid = eligible)).guided(step)
            }
        }
    }
