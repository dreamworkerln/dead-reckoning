package org.deadreckoning.host

import org.deadreckoning.core.Destination
import org.deadreckoning.core.Route
import org.deadreckoning.core.SessionEngine
import org.deadreckoning.core.Timing
import org.deadreckoning.simulation.Fault
import org.deadreckoning.simulation.FaultType
import org.deadreckoning.simulation.MAX_ENTRIES
import org.deadreckoning.simulation.Sampling
import org.deadreckoning.simulation.Scenario
import org.deadreckoning.simulation.SpeedPoint
import java.nio.file.Files
import java.nio.file.Path

internal const val MIB = 1024 * 1024
internal const val SCENARIO_BYTES = 4 * MIB
internal const val ROUTE_BYTES = 16 * MIB
private const val MILLION = 1_000_000L
private const val DEFAULT_STALE_MS = 1000L
private const val DEFAULT_GAP_MS = 2000L

internal fun document(
    path: Path,
    limit: Int,
): Fields {
    require(Files.readAttributes(path, java.nio.file.attribute.BasicFileAttributes::class.java).isRegularFile)
    require(Files.size(path) <= limit)
    val bytes = Files.newInputStream(path).use { it.readNBytes(limit + 1) }
    require(bytes.size <= limit)
    val data = JsonInput(bytes.decodeToString(throwOnInvalidSequence = true)).parse()
    require(data.integer("schemaVersion") == 1L)
    require(data.string("id").toByteArray().size <= MAX_ENTRIES)
    return data
}

private fun Fields.optionalInt(key: String) = if (key in this) Math.toIntExact(integer(key)) else 0

internal fun Fields.entriesAt(key: String): List<Fields> {
    val items = getValue(key) as? List<*> ?: throw IllegalArgumentException(key)
    require(items.size <= MAX_ENTRIES)
    return items.map { it.fields() }
}

private fun Fields.sampling(): Sampling {
    only("periodMs", "latencyMs", "jitterMs", "speedScale", "quantizationStepMps")
    return Sampling(
        Math.toIntExact(integer("periodMs")),
        optionalInt("latencyMs"),
        optionalInt("jitterMs"),
        if ("speedScale" in this) number("speedScale") else 1.0,
        if ("quantizationStepMps" in this) number("quantizationStepMps") else null,
    )
}

private fun Fields.fault(): Fault {
    val kind = FaultType.valueOf(string("type"))
    if (kind == FaultType.DELAY) {
        only("type", "fromMs", "toMs", "extraDelayMs")
        require("extraDelayMs" in this)
    } else {
        only("type", "fromMs", "toMs")
    }
    return Fault(kind, integer("fromMs"), integer("toMs"), optionalInt("extraDelayMs"))
}

private fun Fields.timing(): Timing {
    only("staleMs", "gapMs")
    val stale = if ("staleMs" in this) integer("staleMs") else DEFAULT_STALE_MS
    val gap = if ("gapMs" in this) integer("gapMs") else DEFAULT_GAP_MS
    return Timing(Math.multiplyExact(stale, MILLION), Math.multiplyExact(gap, MILLION))
}

internal fun loadScenario(path: Path): Scenario {
    val root = document(path, SCENARIO_BYTES)
    root.only("schemaVersion", "id", "speedProfile", "sampling", "seed", "faults", "timing")
    val profile =
        root.entriesAt("speedProfile").map {
            it.only("timeMs", "speedMps")
            SpeedPoint(it.integer("timeMs"), it.number("speedMps"))
        }
    val seed = if ("seed" in root) root.string("seed") else "0"
    require(seed.all { it in '0'..'9' })
    val timing = if ("timing" in root) root.getValue("timing").fields() else emptyMap()
    return Scenario(
        root.string("id"),
        profile,
        root.getValue("sampling").fields().sampling(),
        if ("faults" in root) root.entriesAt("faults").map { it.fault() } else emptyList(),
        seed.toLong(),
        timing.timing(),
    )
}

internal fun loadRoute(path: Path): Route {
    val root = document(path, ROUTE_BYTES)
    root.only("schemaVersion", "id", "name", "source", "start", "destination", "segments", "geometry", "warnings")
    root.validateMetadata()
    val destination = root.getValue("destination").fields().maneuver()
    val size = root.geometrySize()
    val segments = root.entriesAt("segments").map { it.segment(size) }
    val engine = SessionEngine()
    require(engine.selectRoute(root.string("id"), segments, Destination.valueOf(destination)) == null)
    return checkNotNull(engine.route).also { root.validateWarnings(it.totalM) }
}
