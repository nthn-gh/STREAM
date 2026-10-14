package com.tech.stream.data.supabase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * `update(mapOf("a" to "x", "b" to 1))` compiles, and fails at run time while the body is built (a map of
 * mixed value types cannot be serialized). A map with two or more entries in `update(` / `insert(` /
 * `upsert(` is therefore banned: use a `@Serializable` body class (RequestBodies.kt). A one-entry map is
 * one type by construction and stays allowed.
 */
class RequestBodiesSourceRulesTest {

    /** Every `update(` / `insert(` / `upsert(` call in [source] whose first argument is a `mapOf(` with 2+ entries. */
    private fun mapsWithSeveralEntries(source: String): List<String> {
        val found = mutableListOf<String>()
        Regex("""\.(update|insert|upsert)\(\s*mapOf\(""").findAll(source).forEach { match ->
            var depth = 1
            var i = match.range.last + 1
            val start = i
            var entries = 1
            var inString = false
            while (i < source.length && depth > 0) {
                val c = source[i]
                when {
                    inString -> if (c == '"' && source[i - 1] != '\\') inString = false
                    c == '"' -> inString = true
                    c == '(' || c == '[' || c == '{' -> depth++
                    c == ')' || c == ']' || c == '}' -> depth--
                    c == ',' && depth == 1 -> entries++
                }
                i++
            }
            val body = source.substring(start, i - 1).trim()
            if (body.isNotEmpty() && entries >= 2) found += "${match.groupValues[1]}(mapOf(${body.replace(Regex("\\s+"), " ")})"
        }
        return found
    }

    // ---- the checker itself

    @Test
    fun theCheckerFindsTheMapsThatBrokeThePhone() {
        val bad = """supabase.from("sessions").update(
            mapOf(
                "status" to STATUS_COMPLETED,
                "duration_seconds" to durationSeconds,
                "completed_at" to completedAt
            )
        ) { filter { eq("id", sessionId) } }"""
        assertEquals(1, mapsWithSeveralEntries(bad).size)
        assertEquals(1, mapsWithSeveralEntries("""client.from("t").insert(mapOf("a" to listOf(1, 2), "b" to "x"))""").size)
    }

    @Test
    fun theCheckerLeavesOneEntryMapsAndTypedBodiesAlone() {
        assertEquals(0, mapsWithSeveralEntries("""x.update(mapOf("read" to true)) { }""").size)
        assertEquals(0, mapsWithSeveralEntries("""x.update(mapOf(column to enabled)) { }""").size)
        assertEquals(0, mapsWithSeveralEntries("""x.update(mapOf("a" to foo(1, 2))) { }""").size)
        assertEquals(0, mapsWithSeveralEntries("""x.update(SessionStatusBody(status = s, durationSeconds = d)) { }""").size)
        assertEquals(0, mapsWithSeveralEntries("""val m = mapOf("a" to 1, "b" to "x")""").size)
    }

    // ---- the app

    @Test
    fun noRequestInTheAppSendsAMapWithSeveralEntries() {
        val root = listOf("src/main/java", "app/src/main/java").map(::File).first { it.isDirectory }
        val offenders = root.walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            mapsWithSeveralEntries(file.readText()).map { "${file.name}: $it" }
        }.toList()
        assertTrue(
            "A map with several entries cannot be sent (mixed value types fail while the body is built); " +
                "use a @Serializable body in RequestBodies.kt:\n" + offenders.joinToString("\n"),
            offenders.isEmpty()
        )
    }
}
