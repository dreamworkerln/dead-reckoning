package org.deadreckoning.core

/**
 * Normalize observation times to the session clock before submission.
 * The adapter increments its source epoch on reconnect or timebase reset.
 * A freshness timeout drops the baseline but does not retire the source.
 */
data class MeasurementLifetime(
    val sinceNs: Long = 0,
    val epochs: Map<String, Long> = emptyMap(),
    val retired: Map<String, Long> = emptyMap(),
) {
    internal fun validate(sample: Observation): Reject? {
        val epoch = epochs[sample.source]
        return when {
            sample.observedNs < sinceNs -> Reject.TIME
            epoch != null && sample.epoch < epoch -> Reject.SOURCE
            retired[sample.source] == sample.epoch -> Reject.SOURCE
            else -> null
        }
    }

    internal fun accepted(sample: Observation): MeasurementLifetime {
        if (epochs[sample.source] == sample.epoch) return this
        val updated = epochs + (sample.source to sample.epoch)
        return copy(epochs = java.util.Map.copyOf(updated))
    }
}

internal fun Snapshot.breakSource(online: Boolean): Snapshot =
    lost(online).copy(lifetime = MeasurementLifetime(nowNs, lifetime.epochs, lifetime.epochs))
