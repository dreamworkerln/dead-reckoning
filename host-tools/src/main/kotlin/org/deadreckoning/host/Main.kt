package org.deadreckoning.host

import org.deadreckoning.simulation.RunState
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

private const val INVALID_INPUT = 2
private const val INTERRUPTED = 130
private const val POLL_MS = 25L
private val pollNs = TimeUnit.MILLISECONDS.toNanos(POLL_MS)

internal fun runCli(
    args: List<String>,
    input: InputStream,
    output: OutputStream,
): Int =
    try {
        if (args == listOf("api")) {
            Channel(input, BoundedWriter(output)).serve()
        } else {
            val result = oneShot(args)
            output.write((json(result) + "\n").toByteArray())
            output.flush()
        }
        0
    } catch (_: InterruptedException) {
        INTERRUPTED
    } catch (_: IOException) {
        System.err.println("I/O failure")
        1
    } catch (_: IllegalArgumentException) {
        System.err.println("Invalid scenario, route or arguments")
        INVALID_INPUT
    } catch (_: ArithmeticException) {
        INVALID_INPUT
    } catch (_: NoSuchElementException) {
        INVALID_INPUT
    }

internal fun oneShot(
    args: List<String>,
    wait: (Long) -> Unit = TimeUnit.NANOSECONDS::sleep,
): Fields {
    require(args.take(2) == listOf("sim", "run") && args.size % 2 == 0)
    val options = args.drop(2).chunked(2).associate { it.first() to it.last() }
    require(options.size * 2 == args.size - 2)
    require(options.keys.all { it in setOf("--scenario", "--route", "--rate") })
    val rate = options["--rate"] ?: "1"
    val host = SimulationHost {}
    host.execute("sim.load", mapOf("path" to options.getValue("--scenario")))
    host.execute("route.select", mapOf("path" to options.getValue("--route")))
    host.execute("sim.start", mapOf("rate" to if (rate == "max") rate else rate.toDouble()))
    val sim = checkNotNull(host.simulation)
    while (sim.state == RunState.RUNNING) {
        if (Thread.interrupted()) throw InterruptedException()
        val delay = host.waitNs()
        if (delay > 0) wait(minOf(delay, pollNs)) else host.advance()
    }
    val summary = host.status()
    host.stop()
    return summary + ("lifecycle" to sim.snapshot.phase)
}

fun main(args: Array<String>) {
    val code = runCli(args.toList(), System.`in`, FileOutputStream(FileDescriptor.out))
    if (code != 0) exitProcess(code)
}
