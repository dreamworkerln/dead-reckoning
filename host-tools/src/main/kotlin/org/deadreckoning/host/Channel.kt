package org.deadreckoning.host

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

private const val LF = 10
private const val CR = 13
private const val CHECK_MS = 50L

internal sealed interface Incoming {
    data class Request(
        val line: String,
    ) : Incoming

    data object Eof : Incoming

    data object Malformed : Incoming

    data object Oversize : Incoming

    data object Failed : Incoming
}

internal fun readRequest(
    input: InputStream,
    limit: Int = MIB,
    progress: (Long?) -> Unit = {},
): Incoming {
    val bytes = ByteArrayOutputStream()
    var next = input.read()
    while (next >= 0 && next != LF) {
        if (bytes.size() > limit || (bytes.size() == limit && next != CR)) return Incoming.Oversize
        progress(System.nanoTime())
        bytes.write(next)
        next = input.read()
    }
    progress(null)
    return if (next < 0) {
        if (bytes.size() == 0) Incoming.Eof else Incoming.Failed
    } else {
        decodeLine(bytes)
    }
}

private fun decodeLine(bytes: ByteArrayOutputStream): Incoming {
    val raw = bytes.toByteArray()
    val size = if (raw.lastOrNull()?.toInt() == CR) raw.size - 1 else raw.size
    return try {
        Incoming.Request(raw.decodeToString(endIndex = size, throwOnInvalidSequence = true))
    } catch (_: java.nio.charset.CharacterCodingException) {
        Incoming.Malformed
    }
}

internal class BoundedWriter(
    output: OutputStream,
    count: Int = OUTPUT_COUNT,
    private val byteLimit: Int = OUTPUT_BYTES,
) {
    private val queue = ArrayBlockingQueue<ByteArray>(count)
    private val waiting = AtomicInteger()
    private var overflow = false

    @Volatile
    private var failure: IOException? = null

    @Volatile
    private var writingSince: Long? = null

    private val worker =
        thread(isDaemon = true, name = "sim-output") {
            try {
                while (true) {
                    val packet = queue.take()
                    if (packet.isEmpty()) break
                    writingSince = System.nanoTime()
                    output.write(packet)
                    output.flush()
                    writingSince = null
                    waiting.addAndGet(-packet.size)
                }
            } catch (problem: IOException) {
                failure = problem
            }
        }

    fun checkWriter() {
        failure?.let { throw it }
        val started = writingSince ?: return
        if (System.nanoTime() - started >= TimeUnit.MILLISECONDS.toNanos(STALL_MS)) throw IOException("OUTPUT_TIMEOUT")
    }

    fun send(text: String) {
        checkWriter()
        if (overflow) throw IOException("OUTPUT_OVERFLOW")
        val packet = (text + "\n").toByteArray()
        if (packet.size > MIB + 1 || packet.size > byteLimit - waiting.get()) failOverflow()
        waiting.addAndGet(packet.size)
        if (!queue.offer(packet)) {
            waiting.addAndGet(-packet.size)
            failOverflow()
        }
    }

    private fun failOverflow(): Nothing {
        overflow = true
        throw IOException("OUTPUT_OVERFLOW")
    }

    fun drain() {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(CLOSE_MS)
        if (!queue.offer(ByteArray(0), CLOSE_MS, TimeUnit.MILLISECONDS)) throw IOException("OUTPUT_CLOSE")
        worker.join(TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime()).coerceAtLeast(1))
        checkWriter()
        if (worker.isAlive || waiting.get() > 0) throw IOException("OUTPUT_STALLED")
    }
}

internal class Channel(
    input: InputStream,
    private val writer: BoundedWriter,
) {
    @Volatile
    private var lastByte: Long? = null
    private val inbox = ArrayBlockingQueue<Incoming>(MAX_REQUESTS)
    private val owner = SimulationHost(writer::send)
    private val protocol = Protocol(owner)

    init {
        thread(isDaemon = true, name = "sim-input") {
            val stream = BufferedInputStream(input)
            do {
                val message =
                    try {
                        readRequest(stream) { lastByte = it }
                    } catch (_: IOException) {
                        Incoming.Failed
                    }
                inbox.put(message)
            } while (message is Incoming.Request || message == Incoming.Malformed)
        }
    }

    fun serve() {
        try {
            while (!protocol.closing) {
                writer.checkWriter()
                checkInput(lastByte, System.nanoTime())
                val wait = minOf(owner.waitNs(), TimeUnit.MILLISECONDS.toNanos(CHECK_MS))
                val request = inbox.poll(wait, TimeUnit.NANOSECONDS)
                if (request == Incoming.Eof) break
                if (request != null) handle(request) else advanceIfDue()
            }
            owner.stop()
        } finally {
            owner.stop(announce = false)
            writer.drain()
        }
    }

    private fun advanceIfDue() {
        if (owner.waitNs() == 0L) owner.advance()
    }

    private fun handle(request: Incoming) {
        when (request) {
            is Incoming.Request -> writer.send(protocol.receive(request.line))
            Incoming.Malformed -> writer.send(failure(null, "INVALID_UTF8"))
            Incoming.Oversize, Incoming.Failed -> {
                writer.send(failure(null, "INVALID_FRAME"))
                throw IOException("INVALID_FRAME")
            }
            Incoming.Eof -> error("EOF already handled")
        }
    }
}

internal fun checkInput(
    lastByte: Long?,
    now: Long,
) {
    if (lastByte != null && now - lastByte >= TimeUnit.MILLISECONDS.toNanos(STALL_MS)) {
        throw IOException("INPUT_TIMEOUT")
    }
}
