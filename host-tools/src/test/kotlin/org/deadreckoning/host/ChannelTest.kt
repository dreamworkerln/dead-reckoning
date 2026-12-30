package org.deadreckoning.host

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Path
import java.util.concurrent.CountDownLatch

class ChannelTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun onlyPartialFramesTimeOut() {
        val deadline =
            java.util.concurrent.TimeUnit.MILLISECONDS
                .toNanos(STALL_MS)
        checkInput(null, Long.MAX_VALUE)
        checkInput(1L, deadline)
        assertThrows(IOException::class.java) { checkInput(1L, deadline + 1) }
        val activity = mutableListOf<Long?>()
        readRequest("x\n".byteInputStream()) { activity.add(it) }
        assertEquals(2, activity.size)
        assertEquals(null, activity.last())
    }

    @Test
    fun framing() {
        assertEquals(Incoming.Request("ab"), readRequest("ab\r\n".byteInputStream(), 2))
        assertEquals(Incoming.Request("ab"), readRequest("ab\n".byteInputStream(), 2))
        assertEquals(Incoming.Oversize, readRequest("abc".byteInputStream(), 2))
        assertEquals(Incoming.Failed, readRequest("{}".byteInputStream()))
        assertEquals(Incoming.Eof, readRequest("".byteInputStream()))
        assertEquals(Incoming.Malformed, readRequest(byteArrayOf(-1, 10).inputStream()))
        val out = ByteArrayOutputStream()
        val invalid = ByteArray(MIB + 1) { 97 }
        assertEquals(1, runCli(listOf("api"), invalid.inputStream(), out))
        assertTrue(out.toString().contains("INVALID_FRAME"))
    }

    @Test
    fun mixedTranscript() {
        val files = Fileset(dir)
        val lines =
            files.commands +
                listOf(
                    request(4, "sim.start"),
                    request(5, "sim.pause"),
                    request(6, "sim.step"),
                    request(7, "status"),
                    request(8, "shutdown"),
                )
        val output = ByteArrayOutputStream()
        assertEquals(0, runCli(listOf("api"), lines.joinToString("\n", postfix = "\n").byteInputStream(), output))
        val messages =
            output
                .toString()
                .trim()
                .lines()
                .map { JsonInput(it).parse() }
        val responses = messages.filter { it["type"] == "response" }
        assertEquals((1L..8L).toList(), responses.map { it["id"] })
        assertTrue(responses.all { it["ok"] == true }, output.toString())
        assertEquals(1, messages.count { it["event"] == "session.ended" })
        assertEquals("PAUSED", responses[6]["result"].fields()["simState"])
    }

    @Test
    fun malformedAndRetryBudget() {
        val rpc = Protocol(SimulationHost {}, History(1))
        for (invalid in listOf("[]", "{", "{\"a\":1,\"a\":2}", "{\"v\":NaN}", "null", "{\"n\":00}", "{\"s\":\"\uD800\"}")) {
            assertTrue(rpc.receive(invalid).contains("protocol.error"))
        }
        assertTrue(rpc.receive(request(1, "hello")).contains("apiVersion"))
        assertTrue(rpc.receive(request(2, "invalid")).contains("UNKNOWN_COMMAND"))
        assertTrue(rpc.receive(request(1, "hello")).contains("ID_EXPIRED"))
        assertTrue(rpc.receive(request(MAX_ID, "status")).contains("apiVersion"))
        assertTrue(rpc.receive(request(MAX_ID + 1, "status")).contains("INVALID_REQUEST"))
        assertFalse(rpc.closing)
        val invalid = Protocol(SimulationHost {})
        assertTrue(invalid.receive(request(1, "hello").replace("\"v\":1", "\"v\":2")).contains("VERSION_MISMATCH"))
        assertTrue(invalid.closing)
    }

    @Test
    fun blockedOutputIsBounded() {
        val latch = CountDownLatch(1)
        val sink =
            object : OutputStream() {
                override fun write(b: Int) {
                    latch.await()
                }
            }
        try {
            val writer = BoundedWriter(sink, 2, 4)
            writer.send("abc")
            assertThrows(IOException::class.java) { writer.send("x") }
        } finally {
            latch.countDown()
        }
    }

    @Test
    fun pacingRestartsWithoutLosingActivePause() {
        var clock = 0L
        val pace = Pacing { clock }
        pace.newSession(1.0)
        pace.freeze()
        clock = 100L
        pace.reset(2.0)
        clock = 300L
        assertEquals(50L, pace.waitNs(100))
        pace.consumed(100)
        pace.reset(2.0)
        clock = 500L
        pace.resume()
        assertEquals(50L, pace.waitNs(100))
        pace.freeze()
        pace.newSession(1000.0)
        clock += 100
        assertEquals(0L, pace.waitNs(100_000))
    }

    @Test
    fun pacingDoesNotCatchUpAfterPause() {
        var clock = 0L
        val pace = Pacing { clock }
        pace.reset(2.0)
        clock = 10
        pace.freeze()
        clock = 10000
        pace.resume()
        assertEquals(40L, pace.waitNs(100))
        pace.consumed(100)
        assertEquals(90L, pace.waitNs(100))
        pace.reset(null)
        assertEquals(0L, pace.waitNs(SECOND_NS))
    }

    private companion object {
        const val SECOND_NS = 1_000_000_000L
    }
}
