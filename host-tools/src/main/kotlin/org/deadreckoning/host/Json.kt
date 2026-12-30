package org.deadreckoning.host

import java.math.BigDecimal

internal typealias Fields = Map<String, Any?>

private const val MAX_DEPTH = 32
private const val MAX_NODES = 400_000
private const val MAX_NUMBER = 128
private const val HEX = 16
private const val HEX_DIGITS = 4
private const val CONTROLS = 32
private val numberToken = Regex("-?(?:0|[1-9][0-9]*)(?:[.][0-9]+)?(?:[eE][+-]?[0-9]+)?")

internal class JsonInput(
    private val text: String,
) {
    private var offset = 0
    private var nodes = 0

    fun parse(): Fields {
        val root = value(0).fields()
        space()
        require(offset == text.length)
        return root
    }

    private fun space() {
        while (offset < text.length && text[offset] in " \t\r\n") offset++
    }

    private fun consume(char: Char): Boolean {
        space()
        if (text.getOrNull(offset) != char) return false
        offset++
        return true
    }

    private fun value(depth: Int): Any? {
        require(depth <= MAX_DEPTH && ++nodes <= MAX_NODES)
        space()
        return when (text.getOrNull(offset)) {
            '{' -> record(depth + 1)
            '[' -> array(depth + 1)
            '"' -> string()
            't' -> literal("true", true)
            'f' -> literal("false", false)
            'n' -> literal("null", null)
            else -> number()
        }
    }

    private fun literal(
        token: String,
        result: Boolean?,
    ): Boolean? {
        require(text.startsWith(token, offset))
        offset += token.length
        return result
    }

    private fun number(): Number {
        val start = offset
        while (offset < text.length && text[offset] in "-+.0123456789eE") offset++
        require(offset - start in 1..MAX_NUMBER)
        val token = text.substring(start, offset)
        require(numberToken.matches(token))
        return token.toLongOrNull() ?: BigDecimal(token).also {
            require(it.toDouble().isFinite() && (it.signum() == 0 || it.toDouble() != 0.0))
        }
    }

    private fun record(depth: Int): Fields {
        offset++
        val result = mutableMapOf<String, Any?>()
        if (consume('}')) return result
        do {
            space()
            val key = string()
            require(key !in result && consume(':'))
            result[key] = value(depth)
        } while (consume(','))
        require(consume('}'))
        return result
    }

    private fun array(depth: Int): List<Any?> {
        offset++
        val items = mutableListOf<Any?>()
        if (consume(']')) return items
        do {
            items.add(value(depth))
        } while (consume(','))
        require(consume(']'))
        return items
    }

    private fun string(): String {
        require(text.getOrNull(offset) == '"')
        offset++
        val result = StringBuilder()
        while (offset < text.length && text[offset] != '"') {
            val ch = text[offset++]
            require(ch.code >= CONTROLS)
            result.append(if (ch == '\\') escape() else ch)
        }
        require(offset < text.length)
        offset++
        return result.toString().also { it.encodeToByteArray(throwOnInvalidSequence = true) }
    }

    private fun escape(): Char {
        require(offset < text.length)
        val ch = text[offset++]
        if (ch == 'u') {
            var code = 0
            repeat(HEX_DIGITS) {
                require(offset < text.length)
                code = code * HEX + text[offset++].digitToInt(HEX)
            }
            return code.toChar()
        }
        val index = "\"\\/bfnrt".indexOf(ch)
        require(index >= 0)
        return "\"\\/\b\u000C\n\r\t"[index]
    }
}

@Suppress("UNCHECKED_CAST")
internal fun Any?.fields(): Fields = this as? Fields ?: throw IllegalArgumentException("Expected object")

internal fun Fields.only(vararg names: String) {
    require(keys.all { it in names })
}

internal fun Fields.string(name: String): String =
    (getValue(name) as? String)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException(name)

internal fun Fields.integer(name: String): Long = getValue(name) as? Long ?: throw IllegalArgumentException(name)

internal fun Fields.number(name: String): Double {
    val numeric = getValue(name) as? Number ?: throw IllegalArgumentException(name)
    return numeric.toDouble().also { require(it.isFinite()) }
}
