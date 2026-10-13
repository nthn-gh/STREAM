package com.tech.stream.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source scan for the patient-facing screens and shared components (not the therapist screens or
 * Onboarding, which are out of scope for now). Text sizes and line heights come from the type scale
 * in Typography.kt, never from the screen:
 *  - no `fontSize = N.sp` and no `lineHeight = ...` in a screen (a literal 10sp label and a few
 *    `lineHeight = Unspecified` overrides made text tiny and cramped);
 *  - `typography.labelSmall` is the 12sp caption, for text that is not needed to use the app; each use
 *    must say so with a `// caption` comment on the same line.
 */
class NoSmallTextInSourceTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File)
        .first { it.isDirectory }

    private val scopeDirs = listOf("screens/patient", "screens/session", "screens/auth", "components")
    private val scopeFiles = listOf("screens/ExerciseSessionScreen.kt")

    private val rules: List<Pair<String, Regex>> = listOf(
        "font size set in a screen (use a style from Typography.kt)" to Regex("""\bfontSize\s*=\s*[\d.]+\.sp"""),
        "line height set in a screen (the style already has 1.5x)" to Regex("""\blineHeight\s*="""),
        "labelSmall (12sp caption) without a '// caption' comment" to Regex("""typography\.labelSmall\b(?![^\n]*//\s*caption)""")
    )

    internal fun findViolations(text: String): List<String> {
        val found = mutableListOf<String>()
        text.lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) return@forEachIndexed
            rules.forEach { (name, regex) ->
                if (regex.containsMatchIn(line)) found += "line ${index + 1}: $name: $line"
            }
        }
        return found
    }

    private fun scopedFiles(): List<File> =
        scopeDirs.flatMap { dir ->
            File(uiRoot, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        } + scopeFiles.map { File(uiRoot, it) }

    @Test
    fun noScreenSetsItsOwnTextSizeOrLineHeightOrUsesSmallTextForReading() {
        val files = scopedFiles()
        assertTrue("expected to scan some files", files.size > 10)
        val violations = files.flatMap { file ->
            findViolations(file.readText()).map { "${file.relativeTo(uiRoot).path}: $it" }
        }
        assertTrue("Text sizing outside the type scale:\n" + violations.joinToString("\n"), violations.isEmpty())
    }

    @Test
    fun theScannerFlagsBadLinesAndAcceptsGoodOnes() {
        val bad = listOf(
            "fontSize = 10.sp,",
            "fontSize = 18.sp",
            "lineHeight = 20.sp",
            "lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified",
            "style = MaterialTheme.typography.labelSmall,",
            "Text(\"Home\", style = MaterialTheme.typography.labelSmall)"
        )
        val good = listOf(
            "style = MaterialTheme.typography.bodySmall,",
            "style = MaterialTheme.typography.labelMedium,",
            "style = MaterialTheme.typography.labelSmall, // caption",
            "// fontSize = 10.sp in a comment",
            "letterSpacing = 2.sp"
        )
        bad.forEach { assertTrue("should flag: $it", findViolations(it).isNotEmpty()) }
        good.forEach { assertEquals("should accept: $it", emptyList<String>(), findViolations(it)) }
    }
}
