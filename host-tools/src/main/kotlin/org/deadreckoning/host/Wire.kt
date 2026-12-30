package org.deadreckoning.host

import org.deadreckoning.simulation.MAX_COUNT
import org.deadreckoning.simulation.MAX_DURATION_MS
import org.deadreckoning.simulation.MAX_ENTRIES
import org.deadreckoning.simulation.MAX_LAG_MS
import org.deadreckoning.simulation.MAX_PENDING

internal const val MAX_ID = 9_007_199_254_740_991L
internal const val MAX_REQUESTS = 64
internal const val CACHE_COUNT = 256
internal const val CACHE_BYTES = 8 * MIB
internal const val OUTPUT_COUNT = 1024
internal const val OUTPUT_BYTES = 4 * MIB
internal const val STALL_MS = 5000L
internal const val CLOSE_MS = 2000L
private const val CONTROL_END = 32
private const val RADIX = 16
private const val HEX_SIZE = 4

internal val limits =
    mapOf(
        "lineBytes" to MIB,
        "scenarioBytes" to SCENARIO_BYTES,
        "routeBytes" to ROUTE_BYTES,
        "pendingRequests" to MAX_REQUESTS,
        "cacheEntries" to CACHE_COUNT,
        "cacheBytes" to CACHE_BYTES,
        "queueEntries" to OUTPUT_COUNT,
        "queueBytes" to OUTPUT_BYTES,
        "stallMs" to STALL_MS,
        "closeMs" to CLOSE_MS,
        "durationMs" to MAX_DURATION_MS,
        "scheduled" to MAX_COUNT,
        "points" to MAX_ENTRIES,
        "windows" to MAX_ENTRIES,
        "maxLagMs" to MAX_LAG_MS,
        "maxPending" to MAX_PENDING,
    )

private fun quote(value: String) =
    buildString {
        append('"')
        for (char in value) {
            when {
                char == '"' || char == '\\' -> append('\\').append(char)
                char.code < CONTROL_END -> append("\\u").append(char.code.toString(RADIX).padStart(HEX_SIZE, '0'))
                else -> append(char)
            }
        }
        append('"')
    }

internal fun json(value: Any?): String =
    when (value) {
        null -> "null"
        is String -> quote(value)
        is Enum<*> -> quote(value.name)
        is Boolean, is Long, is Int, is java.math.BigDecimal -> value.toString()
        is Double -> value.also { require(it.isFinite()) }.toString()
        is Map<*, *> ->
            value.entries.sortedBy { it.key as String }.joinToString(",", "{", "}") {
                quote(it.key as String) + ":" + json(it.value)
            }
        is List<*> -> value.joinToString(",", "[", "]") { json(it) }
        else -> throw IllegalArgumentException("Invalid output type")
    }

internal fun failure(
    id: Long?,
    code: String,
) = json(
    mapOf(
        "v" to 1,
        "type" to if (id == null) "protocol.error" else "response",
        "id" to id,
        "ok" to false,
        "error" to mapOf("code" to code, "message" to code.lowercase().replace('_', ' ')),
    ),
)

internal class ProtocolFailure(
    val code: String,
) : IllegalArgumentException(code)

internal fun verify(
    condition: Boolean,
    code: String,
) {
    if (!condition) throw ProtocolFailure(code)
}

private data class Reply(
    val payload: String,
    val reply: String,
    val bytes: Int,
)

internal class History(
    private val capacity: Int = CACHE_COUNT,
    private val budget: Int = CACHE_BYTES,
) {
    private val replies = linkedMapOf<Long, Reply>()
    private var bytes = 0
    private var highest = 0L

    fun answer(
        id: Long,
        payload: String,
        execute: () -> String,
    ): String {
        if (id <= highest) {
            val hit = replies[id]
            return when {
                hit == null -> failure(id, "ID_EXPIRED")
                payload != hit.payload -> failure(id, "ID_CONFLICT")
                else -> hit.reply
            }
        }
        val reply = execute()
        highest = id
        val size = payload.toByteArray().size + reply.toByteArray().size
        replies[id] = Reply(payload, reply, size)
        bytes += size
        while (replies.size > capacity || bytes > budget) {
            bytes -= replies.remove(replies.keys.first())!!.bytes
        }
        return reply
    }
}
