package dev.shipnative.introspection

import java.io.IOException

// Kotlin has no JSON in its standard library, and Core takes no dependency for it. toString()
// writes compact JSON with sorted keys, the same text the Swift side writes.

enum class JsonType {
    NULL, BOOLEAN, NUMBER, STRING, ARRAY, OBJECT;

    override fun toString() = name.lowercase()
}

sealed interface JsonValue {
    val type: JsonType
}

data object JsonNull : JsonValue {
    override val type get() = JsonType.NULL
    override fun toString() = "null"
}

data class JsonBool(val value: Boolean) : JsonValue {
    override val type get() = JsonType.BOOLEAN
    override fun toString() = value.toString()
}

data class JsonNumber(val value: Double) : JsonValue {
    constructor(value: Int) : this(value.toDouble())

    override val type get() = JsonType.NUMBER
    override fun toString() = if (value % 1.0 == 0.0 && Math.abs(value) < 1e15) value.toLong().toString() else value.toString()
}

data class JsonString(val value: String) : JsonValue {
    override val type get() = JsonType.STRING
    override fun toString() = quote(value)
}

data class JsonArray(val items: List<JsonValue>) : JsonValue {
    override val type get() = JsonType.ARRAY
    override fun toString() = items.joinToString(",", "[", "]")
}

data class JsonObject(val fields: Map<String, JsonValue>) : JsonValue {
    override val type get() = JsonType.OBJECT
    override fun toString() = fields.toSortedMap().entries.joinToString(",", "{", "}") { quote(it.key) + ":" + it.value }

    operator fun get(key: String): JsonValue = fields[key] ?: throw JsonException("missing $key")
}

class JsonException(message: String) : IOException(message)

fun JsonValue.asString(): String = (this as? JsonString)?.value ?: throw JsonException("expected a string, got $this")

fun JsonValue.asList(): List<JsonValue> = (this as? JsonArray)?.items ?: throw JsonException("expected an array, got $this")

fun JsonValue.asObject(): JsonObject = this as? JsonObject ?: throw JsonException("expected an object, got $this")

fun JsonValue.asInt(): Int {
    val value = (this as? JsonNumber)?.value ?: throw JsonException("expected a number, got $this")
    if (value % 1.0 != 0.0 || value !in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
        throw JsonException("expected an integer, got $this")
    }
    return value.toInt()
}

private fun quote(text: String) = buildString {
    append('"')
    for (char in text) {
        when (char) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (char < ' ') append("\\u%04x".format(char.code)) else append(char)
        }
    }
    append('"')
}

fun parseJson(text: String): JsonValue = JsonParser(text).document()

private class JsonParser(private val text: String) {
    private var index = 0

    fun document(): JsonValue {
        val value = value()
        skipWhitespace()
        if (index != text.length) fail("unexpected ${text[index]}")
        return value
    }

    private fun value(): JsonValue {
        skipWhitespace()
        return when (val char = text.getOrNull(index)) {
            '{' -> obj()
            '[' -> array()
            '"' -> JsonString(string())
            't' -> literal("true", JsonBool(true))
            'f' -> literal("false", JsonBool(false))
            'n' -> literal("null", JsonNull)
            null -> fail("unexpected end")
            else -> if (char == '-' || char.isDigit()) number() else fail("unexpected $char")
        }
    }

    private fun obj(): JsonObject {
        index++
        val fields = LinkedHashMap<String, JsonValue>()
        skipWhitespace()
        if (text.getOrNull(index) == '}') return JsonObject(fields).also { index++ }
        while (true) {
            skipWhitespace()
            if (text.getOrNull(index) != '"') fail("expected a key")
            val key = string()
            skipWhitespace()
            if (text.getOrNull(index++) != ':') fail("expected :")
            fields[key] = value()
            skipWhitespace()
            when (text.getOrNull(index++)) {
                ',' -> continue
                '}' -> return JsonObject(fields)
                else -> fail("expected , or }")
            }
        }
    }

    private fun array(): JsonArray {
        index++
        val items = mutableListOf<JsonValue>()
        skipWhitespace()
        if (text.getOrNull(index) == ']') return JsonArray(items).also { index++ }
        while (true) {
            items += value()
            skipWhitespace()
            when (text.getOrNull(index++)) {
                ',' -> continue
                ']' -> return JsonArray(items)
                else -> fail("expected , or ]")
            }
        }
    }

    private fun string(): String = buildString {
        index++
        while (true) {
            when (val char = text.getOrNull(index++) ?: fail("unterminated string")) {
                '"' -> return@buildString
                '\\' -> when (val escaped = text.getOrNull(index++)) {
                    '"', '\\', '/' -> append(escaped)
                    'b' -> append('\b')
                    'f' -> append('\u000C')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    'u' -> append(text.substring(index, index + 4).toInt(16).toChar()).also { index += 4 }
                    else -> fail("bad escape \\$escaped")
                }
                else -> append(char)
            }
        }
    }

    private fun number(): JsonNumber {
        val start = index
        while (index < text.length && text[index] in "+-.eE0123456789") index++
        return JsonNumber(text.substring(start, index).toDoubleOrNull() ?: fail("bad number"))
    }

    private fun literal(word: String, value: JsonValue): JsonValue {
        if (!text.startsWith(word, index)) fail("unexpected ${text[index]}")
        index += word.length
        return value
    }

    private fun skipWhitespace() {
        while (index < text.length && text[index].isWhitespace()) index++
    }

    private fun fail(message: String): Nothing = throw JsonException("$message at $index")
}
