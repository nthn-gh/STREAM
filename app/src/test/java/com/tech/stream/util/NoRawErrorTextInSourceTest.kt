package com.tech.stream.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source scan: no file under app/src/main may read an exception's message or toString into UI state,
 * a Text or a log call. The only places allowed to read `message` are the mapper and the logger,
 * which sanitize it. A new `error = e.message` anywhere else fails this test.
 *
 * It is a pattern scan, not a type check, so it is deliberately conservative about the names it
 * treats as throwables (e, ex, exc, err, error, t, th, throwable, cause, it, exceptionOrNull()).
 */
class NoRawErrorTextInSourceTest {

    private val mainRoot: File = listOf("src/main/java", "app/src/main/java")
        .map(::File)
        .first { it.isDirectory }

    /** Paths (relative to the main source root) that implement the sanitizing and may read `message`. */
    private val allowedFiles = setOf(
        "com/tech/stream/util/UserMessage.kt",
        "com/tech/stream/util/SafeLog.kt"
    )

    private val throwableNames = "(?:e|ex|exc|err|error|t|th|throwable|cause|it)"

    private val patterns: List<Pair<String, Regex>> = listOf(
        "exception .message" to Regex("""\b$throwableNames\??\.message\b"""),
        "exceptionOrNull().message" to Regex("""exceptionOrNull\(\)\s*\??\.message\b"""),
        "localizedMessage" to Regex("""\.localizedMessage\b"""),
        "stackTraceToString" to Regex("""\bstackTraceToString\s*\("""),
        "printStackTrace" to Regex("""\.printStackTrace\s*\("""),
        "exception toString()" to Regex("""\b(?:e|ex|exc|err|error|throwable|cause)\??\.toString\s*\("""),
        "throwable in a string template" to Regex("[$]\\{?(?:e|ex|exc|throwable|cause)\\}?(?![\\w.(])")
    )

    /** Returns a description of every violation in [text]. Exposed so the scanner itself can be tested. */
    internal fun findViolations(text: String): List<String> {
        val lines = text.lines()
        val found = mutableListOf<String>()
        lines.forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) return@forEachIndexed
            patterns.forEach { (name, regex) ->
                if (regex.containsMatchIn(line)) found += "line ${index + 1}: $name: $line"
            }
        }
        found += findThrowableLogArguments(text)
        return found
    }

    /** A `Log.x(tag, msg, e)` call prints the whole message and stack, so passing a throwable is a violation. */
    private fun findThrowableLogArguments(text: String): List<String> {
        val violations = mutableListOf<String>()
        Regex("""\bLog\.[a-z]\(""").findAll(text).forEach { match ->
            val args = argumentsOfCall(text, match.range.last + 1)
            if (args.size >= 3 && Regex("^$throwableNames$").matches(args.last().trim())) {
                violations += "Log call passes a throwable: ${match.value}…${args.last().trim()})"
            }
        }
        return violations
    }

    /** Splits the top-level arguments of the call whose opening parenthesis is just before [start]. */
    private fun argumentsOfCall(text: String, start: Int): List<String> {
        val args = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 1
        var inString = false
        var i = start
        while (i < text.length && depth > 0) {
            val c = text[i]
            when {
                inString -> {
                    current.append(c)
                    if (c == '\\' && i + 1 < text.length) { current.append(text[i + 1]); i++ }
                    else if (c == '"') inString = false
                }
                c == '"' -> { inString = true; current.append(c) }
                c == '(' || c == '{' || c == '[' -> { depth++; current.append(c) }
                c == ')' || c == '}' || c == ']' -> {
                    depth--
                    if (depth > 0) current.append(c)
                }
                c == ',' && depth == 1 -> { args += current.toString(); current.clear() }
                else -> current.append(c)
            }
            i++
        }
        args += current.toString()
        return args
    }

    @Test
    fun `no production file reads raw exception text into state, UI or logs`() {
        val files = mainRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { file -> file.relativeTo(mainRoot).invariantSeparatorsPath !in allowedFiles }
            .toList()
        assertTrue("source scan found only ${files.size} files under $mainRoot", files.size > 50)

        val violations = files.flatMap { file ->
            findViolations(file.readText()).map { "${file.relativeTo(mainRoot).invariantSeparatorsPath}: $it" }
        }
        assertEquals(
            "Raw exception text must go through toUserMessage() / SafeLog.warn():\n" + violations.joinToString("\n"),
            emptyList<String>(),
            violations
        )
    }

    @Test
    fun `the allowed files exist so the allow-list cannot silently go stale`() {
        allowedFiles.forEach { assertTrue("$it missing", File(mainRoot, it).isFile) }
    }

    // ---- the scanner itself: it must catch the patterns it exists for -----------------------------

    @Test
    fun `scanner flags the leaks this change removed`() {
        val bad = listOf(
            "error = e.message",
            "error = e.message ?: \"Unable to save session\"",
            "error = authResult.exceptionOrNull()?.message",
            "Result.failure(Exception(e.message ?: \"Login failed\"))",
            "cameraError = error.message ?: \"Unable to start camera\"",
            "val detail = cause.message?.takeIf { it.isNotBlank() }",
            "text = e.localizedMessage",
            "val s = e.stackTraceToString()",
            "e.printStackTrace()",
            "label = e.toString()",
            "Log.w(TAG, \"x: \$e\")",
            "Log.w(TAG, \"x: \${e.message}\", e)",
            "Log.w(TAG, \"load failed\", e)",
            "Log.e(\n    TAG,\n    \"Failed for patient_id=\$patientId\",\n    e\n)"
        )
        bad.forEach { snippet ->
            assertTrue("scanner missed: $snippet", findViolations(snippet).isNotEmpty())
        }
    }

    @Test
    fun `scanner accepts the sanctioned patterns`() {
        val good = listOf(
            "error = e.toUserMessage()",
            "error = result.exceptionOrNull()?.toUserMessage() ?: \"Login failed.\"",
            "SafeLog.warn(TAG, \"load failed\", e)",
            "Result.failure(e)",
            "text = alert.message",
            "BaselineRejection(result.message)",
            "failCalibration(rejection.message)",
            "Log.d(TAG, \"Calibrated: baseline=\${measurement.angle}\")",
            "// error = e.message in a comment",
            " * error = e.message in a kdoc"
        )
        good.forEach { snippet ->
            assertEquals("scanner flagged: $snippet", emptyList<String>(), findViolations(snippet))
        }
    }
}
