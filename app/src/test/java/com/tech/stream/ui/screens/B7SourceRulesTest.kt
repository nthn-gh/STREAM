package com.tech.stream.ui.screens

import com.tech.stream.ui.screens.patient.formatDegrees
import com.tech.stream.ui.screens.patient.parseDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Rules for the B7 screens (Home, Exercises, Detail, Summary) that need no rendering. */
class B7SourceRulesTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File).first { it.isDirectory }
    private val resRoot: File = listOf("src/main/res", "app/src/main/res").map(::File).first { it.isDirectory }

    private val b7Files = listOf(
        "screens/patient/PatientHomeScreen.kt", "screens/patient/ExercisesScreen.kt", "screens/patient/ExerciseText.kt",
        "screens/session/ExerciseDetailScreen.kt", "screens/session/SessionSummaryScreen.kt"
    ).map { File(uiRoot, it) }

    private fun codeLines(file: File) = file.readLines().withIndex()
        .filter { (_, l) -> l.trim().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") && !it.startsWith("import ") } }

    // ------------------------------------------------------------------ words come from strings.xml

    private val literalWord = Regex("""\b(text|label|title|message|subtitle|contentDescription)\s*=\s*"[A-Za-z]|\bText\("[A-Za-z]""")

    @Test
    fun noUserFacingEnglishIsWrittenInTheScreenFiles() {
        val found = b7Files.flatMap { f ->
            codeLines(f).filter { (_, l) -> literalWord.containsMatchIn(l) }.map { (i, l) -> "${f.name}:${i + 1}: ${l.trim()}" }
        }
        assertTrue("Words belong in strings.xml (with a Filipino line):\n" + found.joinToString("\n"), found.isEmpty())
    }

    // ------------------------------------------------------------------ no developer words

    private val banned = listOf("ROM", "Supabase", "MediaPipe", "landmark", "threshold", "Adherence", "live patient record", "synced")

    @Test
    fun noDeveloperWordsInTheB7ScreensOrTheStringsTheyUse() {
        val strings = File(resRoot, "values/strings.xml").readText()
        val b7Strings = Regex("""<string name="((?:nav|stat|home|detail|summary|exercise|exercises|duration|date|side|sign_out|status|action)_[a-z_]*)">([^<]*)</string>""")
            .findAll(strings).map { it.groupValues[2] }.toList()
        assertTrue(b7Strings.size > 60)
        val literals = b7Files.flatMap { f -> codeLines(f).flatMap { (_, l) -> Regex("\"([^\"]*)\"").findAll(l).map { it.groupValues[1] }.toList() } }
        val bad = (b7Strings + literals).flatMap { text ->
            banned.filter { w -> Regex("""\b""" + Regex.escape(w) + """\b""").containsMatchIn(text) }.map { "$it in: ${text.trim()}" }
        }
        assertTrue("Developer words a patient could read:" + bad.joinToString(prefix = "\n", separator = "\n"), bad.isEmpty())
    }


    // ------------------------------------------------------------------ no raw URLs or timestamps on screen

    @Test
    fun theScreensNeverPrintAVideoAddress() {
        val bad = b7Files.flatMap { f ->
            codeLines(f).filter { (_, l) -> Regex("""text\s*=.*videoUrl|Text\(.*videoUrl""").containsMatchIn(l) }.map { (i, l) -> "${f.name}:${i + 1}: ${l.trim()}" }
        }
        assertTrue("A video address is shown as text:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    // ------------------------------------------------------------------ dates

    @Test
    fun anIsoTimestampBecomesADateAndGarbageBecomesNothing() {
        assertEquals(LocalDate.of(2026, 10, 10), parseDate("2026-10-10")!!)
        assertTrue(parseDate("2026-10-10T08:17:05.456+00:00") != null)
        assertNull(parseDate(null))
        assertNull(parseDate(""))
        assertNull(parseDate("not a date"))
    }

    @Test
    fun degreesAreShownWithoutNeedlessDecimals() {
        assertEquals("30°", formatDegrees(30.0))
        assertEquals("27.5°", formatDegrees(27.5))
    }
}
