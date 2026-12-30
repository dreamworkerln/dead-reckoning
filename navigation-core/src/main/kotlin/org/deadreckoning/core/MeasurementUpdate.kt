package org.deadreckoning.core

internal fun Snapshot.measure(sample: Observation): Response {
    val last = path.baseline
    val error = sample.validate(nowNs, timing, last) ?: lifetime.validate(sample)
    if (error != null) return Response(this, error)
    val candidate = copy(lifetime = lifetime.accepted(sample))
    val fresh =
        path.copy(
            baseline = sample,
            connected = true,
            freshness = Freshness.FRESH,
            generation = path.generation + 1,
        )
    val result = candidate.updatePath(sample, last, fresh)
    return if (result.error == null) result else Response(this, result.error)
}

private fun Snapshot.updatePath(
    sample: Observation,
    last: Observation?,
    fresh: PathState,
): Response =
    when {
        last == null -> Response(copy(path = fresh, progress = resumeAnchor(sample)))
        !sample.continues(last) -> Response(lost(true).copy(path = fresh.copy(complete = false)))
        else -> integrate(Interval(last, sample), fresh)
    }

private fun Snapshot.resumeAnchor(sample: Observation): Progress {
    val mark = progress.markNs ?: return progress
    return if (sample.observedNs >= mark && progress.quality == Guidance.UNCERTAIN) {
        progress.copy(quality = Guidance.TRACKING, markNs = null)
    } else {
        progress
    }
}

private fun Snapshot.integrate(
    interval: Interval,
    fresh: PathState,
): Response {
    val last = interval.from
    val distance = interval.distanceAfter(last.observedNs)
    val raw = path.rawM + distance
    val corrected = path.physicalM + distance * path.factor
    if (!raw.isFinite() || !corrected.isFinite()) return Response(this, Reject.VALUE)
    val updated = fresh.copy(rawM = raw, physicalM = corrected)
    return copy(path = updated).navigate(interval)
}

private fun Snapshot.navigate(interval: Interval): Response {
    val mark = progress.markNs ?: interval.from.observedNs
    return when {
        mark > interval.to.observedNs -> Response(this)
        mark > interval.from.observedNs && interval.to is Observation.Counter && mark < interval.to.observedNs -> {
            // An absolute counter cannot locate movement within the interval.
            Response(copy(progress = progress.copy(quality = Guidance.UNCERTAIN, markNs = null)))
        }
        else -> advanceGuidance(interval.distanceAfter(mark) * path.factor)
    }
}

private fun Snapshot.advanceGuidance(delta: Double): Response {
    if (!(progress.positionM + delta).isFinite()) return Response(this, Reject.VALUE)
    val active =
        if (progress.markNs != null && progress.quality == Guidance.UNCERTAIN) {
            progress.copy(quality = Guidance.TRACKING)
        } else {
            progress
        }
    return guided(GuidancePlan(sessionId, route).move(active, delta, active.quality == Guidance.TRACKING))
}
