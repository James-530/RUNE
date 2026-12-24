package com.rune.companion.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonTest {
    @Test
    fun parseAndWrite_preservesStructureAndScalars() {
        val input = """{"a":1,"b":[true,null,"line\n\"x\""],"c":-2.5,"d":false}"""

        val parsed = BackupJson.parse(input)

        assertEquals(input, BackupJson.write(parsed, pretty = false))
        val root = parsed as JsonObject
        assertEquals("1", (root.entries.getValue("a") as JsonNumber).raw)
        assertEquals(-2.5, (root.entries.getValue("c") as JsonNumber).doubleValue, 0.0)
        assertEquals(JsonBoolean(false), root.entries.getValue("d"))
    }

    @Test
    fun parseUnicodeEscape_producesSurrogatePair() {
        val parsed = BackupJson.parse("\"\\uD83D\\uDE00\"") as JsonString

        assertEquals("😀", parsed.value)
    }

    @Test
    fun writeEscapesControlCharactersAndQuotes() {
        val value = JsonString("a\"b\\c\n\t\u0001")

        assertEquals("\"a\\\"b\\\\c\\n\\t\\u0001\"", BackupJson.write(value, pretty = false))
    }

    @Test
    fun prettyWriteIsDeterministic() {
        val value = JsonObject(
            linkedMapOf(
                "a" to JsonArray(listOf(JsonNumber.of(1L), JsonNull)),
                "b" to JsonObject(linkedMapOf("x" to JsonBoolean(true))),
            ),
        )

        val first = BackupJson.write(value)
        val second = BackupJson.write(value)

        assertEquals(first, second)
        assertTrue(first.contains("\n  \"a\": ["))
    }

    @Test
    fun malformedJson_isRejected() {
        val invalidInputs = listOf(
            "",
            "{",
            "[1,]",
            "{\"a\":1,}",
            "{\"a\":1,\"a\":2}",
            "{\"a\":1} trailing",
            "{\"a\":\"\\q\"}",
            "{\"a\":01}",
            "{\"a\":1e999}",
            "{\"a\":\"\\uD800\"}",
            "{\"a\":Infinity}",
            "{\"a\":NaN}",
            "{\"a\":\"line\nbreak\"}",
        )

        for (input in invalidInputs) {
            assertThrows(BackupFormatException::class.java) {
                BackupJson.parse(input)
            }
        }
    }

    @Test
    fun duplicateNestedKey_isRejected() {
        assertThrows(BackupFormatException::class.java) {
            BackupJson.parse("{\"outer\":{\"x\":1,\"x\":2}}")
        }
    }

    @Test
    fun nonFiniteNumberCannotBeCreated() {
        assertThrows(IllegalArgumentException::class.java) {
            JsonNumber.of(Float.NaN)
        }
        assertThrows(IllegalArgumentException::class.java) {
            JsonNumber.of(Float.POSITIVE_INFINITY)
        }
    }
}
