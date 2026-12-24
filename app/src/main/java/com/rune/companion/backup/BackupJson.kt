package com.rune.companion.backup

sealed interface JsonValue

data class JsonObject(val entries: Map<String, JsonValue>) : JsonValue

data class JsonArray(val values: List<JsonValue>) : JsonValue

data class JsonString(val value: String) : JsonValue

data class JsonNumber(
    val raw: String,
    val integer: Boolean,
    val longValue: Long?,
    val doubleValue: Double,
) : JsonValue {
    companion object {
        fun of(value: Long): JsonNumber = JsonNumber(
            raw = value.toString(),
            integer = true,
            longValue = value,
            doubleValue = value.toDouble(),
        )

        fun of(value: Int): JsonNumber = of(value.toLong())

        fun of(value: Float): JsonNumber {
            require(value.isFinite()) { "JSON numbers must be finite" }
            return JsonNumber(
                raw = value.toString(),
                integer = false,
                longValue = null,
                doubleValue = value.toDouble(),
            )
        }
    }
}

data class JsonBoolean(val value: Boolean) : JsonValue

data object JsonNull : JsonValue

object BackupJson {
    private const val MAX_DEPTH = 32

    fun parse(text: String): JsonValue {
        val parser = Parser(text)
        return parser.parseDocument()
    }

    fun write(value: JsonValue, pretty: Boolean = true): String {
        val output = StringBuilder()
        writeValue(value = value, output = output, depth = 0, pretty = pretty)
        return output.toString()
    }

    private fun writeValue(
        value: JsonValue,
        output: StringBuilder,
        depth: Int,
        pretty: Boolean,
    ) {
        when (value) {
            is JsonObject -> writeObject(value, output, depth, pretty)
            is JsonArray -> writeArray(value, output, depth, pretty)
            is JsonString -> output.append(escapeString(value.value))
            is JsonNumber -> {
                if (!value.raw.isFiniteNumberToken()) {
                    throw BackupFormatException("Refusing to write an invalid JSON number")
                }
                output.append(value.raw)
            }
            is JsonBoolean -> output.append(if (value.value) "true" else "false")
            JsonNull -> output.append("null")
        }
    }

    private fun writeObject(
        value: JsonObject,
        output: StringBuilder,
        depth: Int,
        pretty: Boolean,
    ) {
        if (value.entries.isEmpty()) {
            output.append("{}")
            return
        }
        output.append('{')
        var first = true
        for ((key, child) in value.entries) {
            if (!first) output.append(',')
            first = false
            if (pretty) {
                output.append('\n')
                appendIndent(output, depth + 1)
            }
            output.append(escapeString(key))
            output.append(if (pretty) ": " else ":")
            writeValue(child, output, depth + 1, pretty)
        }
        if (pretty) {
            output.append('\n')
            appendIndent(output, depth)
        }
        output.append('}')
    }

    private fun writeArray(
        value: JsonArray,
        output: StringBuilder,
        depth: Int,
        pretty: Boolean,
    ) {
        if (value.values.isEmpty()) {
            output.append("[]")
            return
        }
        output.append('[')
        value.values.forEachIndexed { index, child ->
            if (index > 0) output.append(',')
            if (pretty) {
                output.append('\n')
                appendIndent(output, depth + 1)
            }
            writeValue(child, output, depth + 1, pretty)
        }
        if (pretty) {
            output.append('\n')
            appendIndent(output, depth)
        }
        output.append(']')
    }

    private fun appendIndent(output: StringBuilder, depth: Int) {
        repeat(depth) { output.append("  ") }
    }

    private fun escapeString(value: String): String {
        val output = StringBuilder(value.length + 2)
        output.append('"')
        for (character in value) {
            when (character) {
                '"' -> output.append("\\\"")
                '\\' -> output.append("\\\\")
                '\b' -> output.append("\\b")
                '\u000C' -> output.append("\\f")
                '\n' -> output.append("\\n")
                '\r' -> output.append("\\r")
                '\t' -> output.append("\\t")
                else -> {
                    if (character.code < 0x20) {
                        output.append("\\u")
                        output.append(character.code.toString(16).padStart(4, '0'))
                    } else {
                        output.append(character)
                    }
                }
            }
        }
        output.append('"')
        return output.toString()
    }

    private fun String.isFiniteNumberToken(): Boolean {
        if (isEmpty()) return false
        val parsed = toDoubleOrNull() ?: return false
        return parsed.isFinite()
    }

    private class Parser(private val text: String) {
        private var index = 0

        fun parseDocument(): JsonValue {
            skipWhitespace()
            val value = parseValue(depth = 0)
            skipWhitespace()
            if (index != text.length) {
                fail("Unexpected trailing content")
            }
            return value
        }

        private fun parseValue(depth: Int): JsonValue {
            if (depth > MAX_DEPTH) {
                fail("JSON nesting is too deep")
            }
            if (index >= text.length) {
                fail("Unexpected end of JSON")
            }
            return when (val character = text[index]) {
                '{' -> parseObject(depth)
                '[' -> parseArray(depth)
                '"' -> JsonString(parseString())
                't' -> {
                    expectLiteral("true")
                    JsonBoolean(true)
                }
                'f' -> {
                    expectLiteral("false")
                    JsonBoolean(false)
                }
                'n' -> {
                    expectLiteral("null")
                    JsonNull
                }
                '-', in '0'..'9' -> parseNumber()
                else -> fail("Unexpected character '$character'")
            }
        }

        private fun parseObject(depth: Int): JsonObject {
            expect('{')
            skipWhitespace()
            val entries = LinkedHashMap<String, JsonValue>()
            if (peek() == '}') {
                index++
                return JsonObject(entries)
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') {
                    fail("Expected an object key")
                }
                val key = parseString()
                if (entries.containsKey(key)) {
                    fail("Duplicate object key \"$key\"")
                }
                skipWhitespace()
                expect(':')
                skipWhitespace()
                entries[key] = parseValue(depth + 1)
                skipWhitespace()
                when (peek()) {
                    ',' -> {
                        index++
                        skipWhitespace()
                        if (peek() == '}') {
                            fail("Trailing comma in object")
                        }
                    }
                    '}' -> {
                        index++
                        return JsonObject(entries)
                    }
                    else -> fail("Expected ',' or '}' in object")
                }
            }
        }

        private fun parseArray(depth: Int): JsonArray {
            expect('[')
            skipWhitespace()
            val values = ArrayList<JsonValue>()
            if (peek() == ']') {
                index++
                return JsonArray(values)
            }
            while (true) {
                skipWhitespace()
                values.add(parseValue(depth + 1))
                skipWhitespace()
                when (peek()) {
                    ',' -> {
                        index++
                        skipWhitespace()
                        if (peek() == ']') {
                            fail("Trailing comma in array")
                        }
                    }
                    ']' -> {
                        index++
                        return JsonArray(values)
                    }
                    else -> fail("Expected ',' or ']' in array")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val output = StringBuilder()
            while (index < text.length) {
                val character = text[index]
                when {
                    character == '"' -> {
                        index++
                        return output.toString()
                    }
                    character == '\\' -> {
                        index++
                        if (index >= text.length) fail("Unterminated escape sequence")
                        when (val escaped = text[index]) {
                            '"' -> {
                                output.append('"')
                                index++
                            }
                            '\\' -> {
                                output.append('\\')
                                index++
                            }
                            '/' -> {
                                output.append('/')
                                index++
                            }
                            'b' -> {
                                output.append('\b')
                                index++
                            }
                            'f' -> {
                                output.append('\u000C')
                                index++
                            }
                            'n' -> {
                                output.append('\n')
                                index++
                            }
                            'r' -> {
                                output.append('\r')
                                index++
                            }
                            't' -> {
                                output.append('\t')
                                index++
                            }
                            'u' -> {
                                index++
                                val decoded = parseUnicodeEscape()
                                output.append(decoded)
                            }
                            else -> fail("Invalid escape sequence \\$escaped")
                        }
                    }
                    character.code < 0x20 -> fail("Unescaped control character in string")
                    character.code in 0xD800..0xDBFF -> {
                        if (index + 1 >= text.length) fail("Unpaired Unicode surrogate")
                        val low = text[index + 1]
                        if (low.code !in 0xDC00..0xDFFF) fail("Unpaired Unicode surrogate")
                        output.append(character)
                        output.append(low)
                        index += 2
                    }
                    character.code in 0xDC00..0xDFFF -> fail("Unpaired Unicode surrogate")
                    else -> {
                        output.append(character)
                        index++
                    }
                }
            }
            fail("Unterminated string")
        }

        private fun parseUnicodeEscape(): String {
            val first = readHexCodeUnit()
            if (first in 0xD800..0xDBFF) {
                if (index + 1 >= text.length || text[index] != '\\' || text[index + 1] != 'u') {
                    fail("Unpaired Unicode surrogate")
                }
                index += 2
                val second = readHexCodeUnit()
                if (second !in 0xDC00..0xDFFF) fail("Unpaired Unicode surrogate")
                return buildString {
                    append(first.toChar())
                    append(second.toChar())
                }
            }
            if (first in 0xDC00..0xDFFF) fail("Unpaired Unicode surrogate")
            return first.toChar().toString()
        }

        private fun readHexCodeUnit(): Int {
            if (index + 4 > text.length) fail("Incomplete Unicode escape")
            var result = 0
            repeat(4) {
                val digit = text[index++].digitToIntOrNull(16)
                    ?: fail("Invalid Unicode escape")
                result = result * 16 + digit
            }
            return result
        }

        private fun parseNumber(): JsonNumber {
            val start = index
            if (peek() == '-') index++
            if (index >= text.length) fail("Incomplete number")
            val firstDigit = text[index]
            if (firstDigit == '0') {
                index++
                if (index < text.length && text[index].isDigit()) {
                    fail("Numbers cannot have leading zeros")
                }
            } else if (firstDigit in '1'..'9') {
                index++
                while (index < text.length && text[index].isDigit()) index++
            } else {
                fail("Invalid number")
            }

            var integer = true
            if (index < text.length && text[index] == '.') {
                integer = false
                index++
                if (index >= text.length || !text[index].isDigit()) {
                    fail("Expected digits after decimal point")
                }
                while (index < text.length && text[index].isDigit()) index++
            }
            if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
                integer = false
                index++
                if (index < text.length && (text[index] == '+' || text[index] == '-')) {
                    index++
                }
                if (index >= text.length || !text[index].isDigit()) {
                    fail("Expected digits in exponent")
                }
                while (index < text.length && text[index].isDigit()) index++
            }

            val raw = text.substring(start, index)
            if (integer) {
                val parsed = raw.toLongOrNull() ?: fail("Integer is out of range")
                return JsonNumber(
                    raw = raw,
                    integer = true,
                    longValue = parsed,
                    doubleValue = parsed.toDouble(),
                )
            }
            val parsed = raw.toDoubleOrNull() ?: fail("Invalid number")
            if (!parsed.isFinite()) fail("JSON numbers must be finite")
            return JsonNumber(
                raw = raw,
                integer = false,
                longValue = null,
                doubleValue = parsed,
            )
        }

        private fun expectLiteral(literal: String) {
            if (!text.startsWith(literal, index)) {
                fail("Expected $literal")
            }
            index += literal.length
        }

        private fun expect(character: Char) {
            if (peek() != character) {
                fail("Expected '$character'")
            }
            index++
        }

        private fun peek(): Char? = if (index < text.length) text[index] else null

        private fun skipWhitespace() {
            while (index < text.length) {
                when (text[index]) {
                    ' ', '\t', '\n', '\r' -> index++
                    else -> return
                }
            }
        }

        private fun fail(message: String): Nothing {
            throw BackupFormatException("Invalid JSON at position $index: $message")
        }
    }
}
