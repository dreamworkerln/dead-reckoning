package org.deadreckoning.host

import java.io.IOException
import java.nio.charset.CharacterCodingException

private val supported =
    setOf(
        "hello",
        "status",
        "route.select",
        "sim.load",
        "sim.start",
        "sim.pause",
        "sim.resume",
        "sim.step",
        "sim.setRate",
        "sim.stop",
        "nav.reanchor",
        "shutdown",
    )

internal class Protocol(
    val host: SimulationHost,
    private val cache: History = History(),
) {
    private var ready = false
    private var invalidVersion = false
    val closing get() = host.closing || invalidVersion

    fun receive(line: String): String {
        if (closing) throw IOException("CONNECTION_CLOSED")
        val request = runCatching { JsonInput(line).parse() }.getOrNull()
        val id = request?.get("id") as? Long
        if (request == null || id == null || id !in 1..MAX_ID) return failure(null, "INVALID_REQUEST")
        return cache.answer(id, json(request)) {
            handle(id, request)
        }
    }

    private fun handle(
        id: Long,
        request: Fields,
    ): String =
        try {
            verifyVersion(request)
            request.only("v", "type", "id", "command", "args")
            require(request.string("type") == "request")
            val name = request.string("command")
            verify(ready || (name == "hello" && id == 1L), "HELLO_REQUIRED")
            verify(name in supported, "UNKNOWN_COMMAND")
            val result = host.execute(name, request.getValue("args").fields())
            ready = true
            json(mapOf("v" to 1, "type" to "response", "id" to id, "ok" to true, "result" to result))
        } catch (transport: EventWriteFailure) {
            throw transport
        } catch (problem: ProtocolFailure) {
            failure(id, problem.code)
        } catch (_: IllegalStateException) {
            failure(id, "INVALID_STATE")
        } catch (_: CharacterCodingException) {
            failure(id, "INVALID_UTF8")
        } catch (_: IOException) {
            failure(id, "IO_ERROR")
        } catch (_: NoSuchElementException) {
            failure(id, "MISSING_FIELD")
        } catch (_: ArithmeticException) {
            failure(id, "OUT_OF_RANGE")
        } catch (_: IllegalArgumentException) {
            failure(id, "INVALID_ARGUMENT")
        }

    private fun verifyVersion(request: Fields) {
        if (request["v"] != 1L) {
            invalidVersion = true
            throw ProtocolFailure("VERSION_MISMATCH")
        }
    }
}

internal class RequestIds {
    private var last = 0L

    fun next(): Long {
        check(last < MAX_ID)
        return ++last
    }
}
