package com.tech.stream.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The emergency button may only open the dialer (ACTION_DIAL). The app must never place a call by
 * itself (ACTION_CALL) and must never ask for the CALL_PHONE permission, so an accidental tap can
 * never dial anyone. A pattern scan over app/src/main, comments excluded.
 */
class EmergencyDialGuardTest {

    private val mainRoot: File = listOf("src/main", "app/src/main")
        .map(::File)
        .first { it.isDirectory }

    private val forbidden = listOf(
        "ACTION_CALL" to Regex("""\bACTION_CALL\b"""),
        "CALL_PHONE" to Regex("""\bCALL_PHONE\b""")
    )

    private fun codeLines(file: File): List<Pair<Int, String>> =
        file.readLines().withIndex()
            .map { (i, raw) -> (i + 1) to raw.trim() }
            .filterNot { (_, line) ->
                line.startsWith("//") || line.startsWith("*") || line.startsWith("/*") || line.startsWith("<!--")
            }

    @Test
    fun noSourceOrManifestPlacesCallsDirectly() {
        val violations = mainRoot.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java" || it.name == "AndroidManifest.xml") }
            .flatMap { file ->
                codeLines(file).flatMap { (line, text) ->
                    forbidden.filter { (_, regex) -> regex.containsMatchIn(text) }
                        .map { (name, _) -> "${file.relativeTo(mainRoot).path}:$line uses $name" }
                }
            }
            .toList()
        assertTrue("The emergency button must only open the dialer: $violations", violations.isEmpty())
    }

    @Test
    fun emergencyCardUsesTheDialer() {
        val card = mainRoot.walkTopDown().first { it.name == "EmergencyNoticeCard.kt" }
        val usesDial = codeLines(card).any { (_, text) -> text.contains("Intent.ACTION_DIAL") }
        assertTrue("EmergencyNoticeCard.kt must build its intent with Intent.ACTION_DIAL", usesDial)
    }
}
