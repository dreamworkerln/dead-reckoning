package org.deadreckoning.host

import org.deadreckoning.core.Route
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.io.path.writeText

private const val PROCESS_SECONDS = 15L

private fun apiProcess(): Process {
    val classes = listOf(SimulationHost::class.java, Route::class.java, Unit::class.java)
    val classpath =
        classes.joinToString(File.pathSeparator) {
            File(
                it.protectionDomain.codeSource.location
                    .toURI(),
            ).path
        }
    return ProcessBuilder(
        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-cp",
        classpath,
        "org.deadreckoning.host.MainKt",
        "api",
    ).start()
}

class ProcessTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun restartAfterPausedStop() {
        val files = Fileset(dir)
        val data =
            files.scenario
                .toFile()
                .readText()
                .replace("1050", "2000")
        files.scenario.writeText(data)
        val session = apiProcess()
        val replies = mutableListOf<Fields>()
        val client =
            thread(isDaemon = true) {
                val input = session.inputStream.bufferedReader()
                val output = session.outputStream.bufferedWriter()

                fun exchange(line: String) {
                    output.write(line + "\n")
                    output.flush()
                    var message: Fields
                    do {
                        message = JsonInput(input.readLine()).parse()
                    } while (message["type"] == "event")
                    replies.add(message)
                }
                files.commands.forEach(::exchange)
                exchange(request(4, "sim.start"))
                exchange(request(5, "sim.pause"))
                exchange(request(6, "sim.stop"))
                exchange(request(7, "sim.start", mapOf("rate" to 1000)))
                do {
                    val event = JsonInput(input.readLine()).parse()
                } while (event["event"] != "sim.finished")
                exchange(request(8, "status"))
                exchange(request(9, "shutdown"))
            }
        try {
            assertTrue(session.waitFor(PROCESS_SECONDS, TimeUnit.SECONDS))
            client.join(TimeUnit.SECONDS.toMillis(1))
            assertEquals(0, session.exitValue())
            assertEquals((1L..9L).toList(), replies.map { it["id"] })
            assertTrue(replies.all { it["ok"] == true })
            val second = replies[7].getValue("result").fields()
            assertEquals("sim-2", second["sessionId"])
            assertEquals("FINISHED", second["simState"])
            assertEquals(11L, second["accepted"])
            assertEquals(0.0, second.number("errorM"))
        } finally {
            session.destroyForcibly()
        }
    }

    @Test
    fun unreadStdoutTerminatesProcess() {
        val files = Fileset(dir)
        files.scenario.writeText(
            files.scenario
                .toFile()
                .readText()
                .replace("trip", "x".repeat(9000)),
        )
        val session = apiProcess()
        try {
            val client =
                thread(isDaemon = true) {
                    try {
                        val input = session.outputStream.bufferedWriter()
                        files.commands.forEach { input.write(it + "\n") }
                        for (id in 4L..800L) input.write(request(id, "status") + "\n")
                        input.flush()
                    } catch (_: IOException) {
                        // Closing the transport also breaks a pending write to stdin.
                    }
                }
            assertTrue(session.waitFor(PROCESS_SECONDS, TimeUnit.SECONDS))
            client.join(TimeUnit.SECONDS.toMillis(1))
            assertEquals(1, session.exitValue())
            assertTrue(
                session.errorStream
                    .bufferedReader()
                    .readText()
                    .contains("I/O failure"),
            )
        } finally {
            session.destroyForcibly()
        }
    }
}
