package org.deadreckoning.host

import org.deadreckoning.core.SegmentInput

private const val LONGITUDE = 180.0
private const val LATITUDE = 90.0
private const val FULL_TURN = 360.0

private fun coordinate(value: Any?) {
    val pair = value as? List<*> ?: throw IllegalArgumentException("coordinate")
    require(pair.size == 2)
    require((pair.first() as? Number)?.toDouble()?.let { it in -LONGITUDE..LONGITUDE } == true)
    require((pair.last() as? Number)?.toDouble()?.let { it in -LATITUDE..LATITUDE } == true)
}

private fun Fields.place() {
    if ("name" in this) string("name")
    if ("coordinate" in this) coordinate(getValue("coordinate"))
}

internal fun Fields.validateMetadata() {
    if ("name" in this) string("name")
    val source = getValue("source").fields()
    source.only("provider", "formatVersion", "url", "routeIndex", "sourceDistanceM")
    if (source.string("provider") != "MANUAL") require(source.integer("formatVersion") > 0)
    if ("url" in source) source.string("url")
    if ("routeIndex" in source) require(source.integer("routeIndex") >= 0)
    if ("sourceDistanceM" in source) require(source.number("sourceDistanceM") >= 0)
    val start = getValue("start").fields()
    start.only("name", "coordinate")
    start.place()
    val destination = getValue("destination").fields()
    destination.only("name", "coordinate", "maneuver")
    destination.place()
}

internal fun Fields.geometrySize(): Int {
    if ("geometry" !in this) return 0
    val geometry = getValue("geometry").fields()
    geometry.only("type", "coordinates")
    require(geometry.string("type") == "LineString")
    val points = geometry.getValue("coordinates") as? List<*> ?: throw IllegalArgumentException("Expected coordinates")
    require(points.size >= 2)
    points.forEach(::coordinate)
    return points.size
}

internal fun Fields.maneuver(): String {
    val action = getValue("maneuver").fields()
    action.only("type", "junctionType", "exitNumber", "bearingBeforeDeg", "bearingAfterDeg")
    if ("junctionType" in action) action.string("junctionType")
    if ("exitNumber" in action) require(action.integer("exitNumber") > 0)
    for (key in listOf("bearingBeforeDeg", "bearingAfterDeg")) {
        if (key in action) require(action.number(key) in 0.0..<FULL_TURN)
    }
    return action.string("type")
}

internal fun Fields.segment(size: Int): SegmentInput {
    only("maneuver", "distanceM", "durationS", "street", "geometryRange", "roadRef")
    if ("durationS" in this) require(number("durationS") >= 0)
    if ("street" in this) string("street")
    if ("roadRef" in this) string("roadRef")
    if ("geometryRange" in this) {
        val range = getValue("geometryRange").fields()
        range.only("startIndex", "endIndex")
        val end = range.integer("endIndex")
        require(end < size && range.integer("startIndex") in 0 until end)
    }
    return SegmentInput(maneuver(), number("distanceM"))
}

internal fun Fields.validateWarnings(total: Double) {
    if ("warnings" in this) {
        for (warning in entriesAt("warnings")) {
            warning.only("type", "text", "offsetM", "coordinate")
            warning.string("type")
            if ("text" in warning) warning.string("text")
            if ("offsetM" in warning) require(warning.number("offsetM") in 0.0..total)
            if ("coordinate" in warning) coordinate(warning["coordinate"])
        }
    }
}
