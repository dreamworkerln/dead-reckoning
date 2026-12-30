package org.deadreckoning.host

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import kotlin.io.path.writeText

private val scenarioJson =
    """
    {"schemaVersion":1,"id":"trip","seed":"12345",
     "speedProfile":[{"timeMs":0,"speedMps":10},{"timeMs":1050,"speedMps":10}],
     "sampling":{"periodMs":200},"timing":{"staleMs":1000,"gapMs":2000}}
    """.trimIndent()
private val routeJson =
    """
    {"schemaVersion":1,"id":"path","source":{"provider":"MANUAL"},"start":{},
    "destination":{"maneuver":{"type":"TARGET"}},"segments":[{"maneuver":{"type":"DEPART"},"distanceM":100}]}
    """.trimIndent()

internal fun request(
    id: Long,
    name: String,
    args: Fields = emptyMap(),
) = json(mapOf("v" to 1, "type" to "request", "id" to id, "command" to name, "args" to args))

internal class Fileset(
    folder: Path,
) {
    val scenario = folder.resolve("trip.json").apply { writeText(scenarioJson) }
    val route = folder.resolve("path.json").apply { writeText(routeJson) }
    val commands =
        listOf(
            request(1, "hello"),
            request(2, "sim.load", mapOf("path" to scenario.toString())),
            request(3, "route.select", mapOf("path" to route.toString())),
        )
    val options = listOf("sim", "run", "--scenario", scenario.toString(), "--route", route.toString())
}

class ApiTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun routeMetadata() {
        val file = Fileset(dir).route
        val valid = routeJson.replace("\"start\":{}", """"start":{"coordinate":[10,20]}""")
        file.writeText(valid)
        assertEquals(100.0, loadRoute(file).totalM)
        for (bad in listOf(valid.replace("10,20", "10,91"), valid.replace("10,20", "true,20"), valid.replace("DEPART", "UNKNOWN"))) {
            file.writeText(bad)
            assertThrows(IllegalArgumentException::class.java) { loadRoute(file) }
        }
    }

    @Test
    fun summaryMarksMissingFirstSecond() {
        val files = Fileset(dir)
        val drop = """"faults":[{"type":"DROP","fromMs":0,"toMs":1000}]"""
        files.scenario.writeText(scenarioJson.trimEnd().replace("1050", "2000").dropLast(1) + "," + drop + "}")
        val out = ByteArrayOutputStream()
        assertEquals(0, runCli(files.options + listOf("--rate", "max"), System.`in`, out))
        val summary = JsonInput(out.toString()).parse()
        assertEquals("1000000000", summary["firstObservedNs"])
        assertEquals("2000000000", summary["cutoffNs"])
        assertEquals(10.0, summary.number("physicalM"))
        assertEquals(20.0, summary.number("cutoffTruthM"))
        assertEquals(false, summary.getValue("quality").fields()["complete"])
        assertEquals(null, summary.getValue("errorM"))
    }

    @Test
    fun cliAndMachineOutput() {
        val files = Fileset(dir)
        val out = ByteArrayOutputStream()
        val args = files.options + listOf("--rate", "max")
        assertEquals(0, runCli(args, "".byteInputStream(), out))
        val answer = JsonInput(out.toString().trim()).parse()
        assertEquals("FINISHED", answer["simState"])
        assertEquals(10.5, answer.number("truthM"))
        assertEquals(0.5, answer.number("tailM"))
        assertEquals("1000000000", answer["cutoffNs"])
        assertEquals(2, runCli(listOf("bad"), System.`in`, out))
        assertEquals(1, runCli(args.map { if (it == files.route.toString()) dir.resolve("absent").toString() else it }, System.`in`, out))
    }

    @Test
    fun retryAndControl() {
        val files = Fileset(dir)
        val events = mutableListOf<String>()
        val host = SimulationHost(events::add)
        val rpc = Protocol(host)
        for (line in files.commands) assertTrue(rpc.receive(line).contains("\"ok\":true"))
        val ids = RequestIds()
        assertEquals(1L, ids.next())
        val start = request(4, "sim.start", mapOf("rate" to "max"))
        val original = rpc.receive(start)
        assertEquals(original, rpc.receive(start))
        assertTrue(rpc.receive(request(4, "status")).contains("ID_CONFLICT"))
        assertEquals(1, events.count { "session.started" in it })

        fun ok(
            id: Long,
            name: String,
            args: Fields = emptyMap(),
        ) {
            val reply = rpc.receive(request(id, name, args))
            assertTrue(reply.contains("\"ok\":true"), reply)
        }
        ok(5, "sim.pause")
        ok(6, "sim.step")
        ok(7, "sim.setRate", mapOf("rate" to 2))
        ok(8, "nav.reanchor", mapOf("targetId" to "turn-1", "remainingM" to 50.0))
        ok(9, "sim.resume")
        ok(10, "sim.setRate", mapOf("rate" to "max"))
        while (host.waitNs() == 0L) host.advance()
        assertEquals(1, events.count { "sim.finished" in it })
        assertEquals("ACTIVE", host.status()["lifecycle"].toString())
        ok(11, "sim.stop")
        ok(12, "shutdown")
        assertTrue(rpc.closing)
        assertEquals((1L..events.size.toLong()).toList(), events.map { JsonInput(it).parse().integer("eventSeq") })
    }

    @Test
    fun validationIsAtomic() {
        val files = Fileset(dir)
        val host = SimulationHost {}
        val rpc = Protocol(host)
        files.commands.forEach { rpc.receive(it) }
        val original = host.status()
        for ((i, doc) in listOf(
            scenarioJson.replace("12345", "-1"),
            scenarioJson.replace("200}", "0}"),
            scenarioJson.replace("1000,", "3000,"),
            scenarioJson.replace("speedProfile", "extra"),
            scenarioJson.replace("1050", "999999999"),
            scenarioJson.replace("1050", "1.5"),
            scenarioJson.replace("10}", "1e309}"),
            scenarioJson.replace("200}", "200,\"quantizationStepMps\":1e-320}"),
        ).withIndex()) {
            files.scenario.writeText(doc)
            val reply = rpc.receive(request(i + 4L, "sim.load", mapOf("path" to files.scenario.toString())))
            assertTrue(reply.contains("\"ok\":false"), doc)
            assertEquals(original, host.status())
        }
        assertFalse(rpc.closing)
        assertThrows(IllegalArgumentException::class.java) { loadScenario(dir) }
    }
}
