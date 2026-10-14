package com.tech.stream.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The minimal patient-statistics version (docs/patient-stats-plan.md): the stored numbers are stale, so
 * nothing shows them; not known is never turned into 0; "plan followed" is gone.
 */
class PatientStatsSourceRulesTest {

    private val main: File = listOf("src/main", "app/src/main").map(::File).first { it.isDirectory }
    private val kotlin = File(main, "java/com/tech/stream")

    private fun code(relative: String) = File(kotlin, relative).readLines()
        .filter { l -> l.trim().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") } }
        .joinToString("\n")

    @Test
    fun theStatFieldsAreNullableSoNotKnownIsNeverZero() {
        listOf("data/model/PatientProfile.kt", "data/repository/PatientRepository.kt").forEach { file ->
            val text = code(file)
            listOf("adherence_rate", "total_sessions", "avg_accuracy", "current_streak").forEach { column ->
                val declaration = Regex("""@SerialName\("$column"\)\s+val\s+\w+:\s*([^=,\n)]+)(=\s*[^,\n)]+)?""").find(text)
                assertTrue("$file declares $column", declaration != null)
                assertTrue("$file: $column must be nullable, is '${declaration!!.groupValues[1].trim()}'", declaration.groupValues[1].trim().endsWith("?"))
                assertTrue("$file: $column must default to null, not 0", declaration.groupValues[2].trim().let { it.isEmpty() || it == "= null" })
            }
        }
    }

    @Test
    fun noStatIsMadeUpAsZeroOnAScreenOrInTheViewModel() {
        val files = File(kotlin, "ui").walkTopDown().filter { it.extension == "kt" }.map { it.relativeTo(kotlin).path.replace('\\', '/') }.toList() +
            "viewmodel/PatientViewModel.kt"
        val madeUpZero = Regex("""(adherenceRate|totalSessions|avgAccuracy|currentStreak)\s*\)?\s*\?:\s*0""")
        val bad = files.flatMap { f ->
            code(f).lines().withIndex().filter { (_, l) -> madeUpZero.containsMatchIn(l) }
                .map { (i, l) -> "$f:${i + 1}: ${l.trim()}" }
        }
        assertTrue("A statistic that is not known must be a dash, not 0:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun theStatisticsAreReadOnlyBehindTheGate() {
        val reader = Regex("""\.(adherenceRate|totalSessions|avgAccuracy|currentStreak)\b""")
        val readers = File(kotlin, "ui").walkTopDown()
            .filter { it.extension == "kt" && it.name != "PatientStatsGate.kt" && reader.containsMatchIn(it.readText()) }
            .map { it.name }.toSortedSet()
        assertEquals(sortedSetOf("PatientDetailScreen.kt", "ProfileScreen.kt"), readers)
        listOf("ui/screens/patient/PatientHomeScreen.kt", "ui/screens/patient/ProfileScreen.kt", "ui/screens/therapist/PatientDetailScreen.kt")
            .forEach { assertTrue("$it must check PatientStatsGate.shown", code(it).contains("PatientStatsGate.shown")) }
        // the view model getters are the only other readers
        assertTrue(code("viewmodel/PatientViewModel.kt").contains("totalSessions?.toString()"))
    }

    @Test
    fun planFollowedAndAdherenceAreGoneFromEveryScreenAndString() {
        val screens = File(kotlin, "ui").walkTopDown().filter { it.extension == "kt" }
            .joinToString("\n") { code(it.relativeTo(kotlin).path) }
        assertFalse(screens.contains("adherence", ignoreCase = true))
        assertFalse(screens.contains("plan_followed"))
        listOf("values", "values-fil").forEach { dir ->
            val xml = File(main, "res/$dir/strings.xml").readText()
            assertFalse("$dir still has stat_plan_followed", xml.contains("stat_plan_followed"))
        }
        // the Help text must not promise an adherence number either
        val strings = File(main, "res/values/strings.xml").readText()
        assertFalse(Regex("""(?i)plan followed""").containsMatchIn(strings))
    }
}
