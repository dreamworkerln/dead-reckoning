package org.deadreckoning.host

import org.deadreckoning.simulation.RunState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private class BlockedSink : ByteArrayOutputStream() {
    val started = CountDownLatch(1)
    val release = CountDownLatch(1)

    override fun write(
        data: ByteArray,
        offset: Int,
        length: Int,
    ) {
        started.countDown()
        release.await()
        super.write(data, offset, length)
    }
}

class TransportTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun startOverflowIsTerminal() {
        val sink = BlockedSink()
        val writer = BoundedWriter(sink, 1)
        val host = SimulationHost(writer::send)
        val rpc = Protocol(host)
        Fileset(dir).commands.forEach { assertTrue(rpc.receive(it).contains("\"ok\":true")) }
        try {
            writer.send("first")
            assertTrue(sink.started.await(2, TimeUnit.SECONDS))
            writer.send("queued")
            val start = request(4, "sim.start")
            val failure = assertThrows(IOException::class.java) { rpc.receive(start) }
            assertEquals("OUTPUT_OVERFLOW", failure.message)
            assertTrue(rpc.closing)
            assertEquals(RunState.STOPPED, host.simulation?.state)
            assertEquals(Long.MAX_VALUE, host.waitNs())
            assertThrows(IOException::class.java) { rpc.receive(start) }
            assertThrows(IOException::class.java) { rpc.receive(request(5, "status")) }
        } finally {
            sink.release.countDown()
            writer.drain()
        }
        assertEquals("first\nqueued\n", sink.toString())
        assertThrows(IOException::class.java) { writer.send("after") }
    }

    @Test
    fun lostControlEventsCannotBeRetried() {
        val files = Fileset(dir)
        for (command in listOf("nav.reanchor", "sim.stop")) {
            var broken = false
            val host = SimulationHost { if (broken) throw IOException("BROKEN_PIPE") }
            val rpc = Protocol(host)
            files.commands.forEach { rpc.receive(it) }
            rpc.receive(request(4, "sim.start"))
            broken = true
            val args = if (command == "nav.reanchor") mapOf("waypoint" to 0) else emptyMap()
            val line = request(5, command, args)
            val failure = assertThrows(IOException::class.java) { rpc.receive(line) }
            assertEquals("BROKEN_PIPE", failure.message)
            assertTrue(rpc.closing)
            assertEquals(RunState.STOPPED, host.simulation?.state)
            assertThrows(IOException::class.java) { rpc.receive(line) }
        }
    }

    @Test
    fun rejectedBytesDoNotPreventDrain() {
        val sink = BlockedSink()
        val writer = BoundedWriter(sink, 2, 4)
        try {
            writer.send("abc")
            assertTrue(sink.started.await(2, TimeUnit.SECONDS))
            assertThrows(IOException::class.java) { writer.send("x") }
        } finally {
            sink.release.countDown()
            writer.drain()
        }
        assertEquals("abc\n", sink.toString())
    }

    @Test
    fun unreadableFileCanBeRetriedWithNewId() {
        val files = Fileset(dir)
        val host = SimulationHost {}
        val rpc = Protocol(host)
        files.commands.forEach { rpc.receive(it) }
        val original = host.status()
        val missing = request(4, "sim.load", mapOf("path" to dir.resolve("absent").toString()))
        val error = rpc.receive(missing)
        assertTrue(error.contains("IO_ERROR"))
        assertEquals(error, rpc.receive(missing))
        assertEquals(original, host.status())
        assertTrue(rpc.receive(request(5, "status")).contains("apiVersion"))
    }
}
