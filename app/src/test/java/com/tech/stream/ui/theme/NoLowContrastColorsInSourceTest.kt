package com.tech.stream.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source scan for the patient-facing screens and shared components (not the therapist screens or
 * Onboarding, which are out of scope for now): the raw brand colours fail contrast, so they must not
 * be used for text, button fills, borders or graphics. Use the role tokens in Color.kt instead:
 * TextSecondary, PrimaryBlueText, PrimaryBlueSolid, SuccessGreenSolid, ErrorRedSolid, ...
 *
 * It is a pattern scan, so a line that is genuinely fine can opt out with a `contrast-ok` comment
 * that says why. Pairings themselves are checked by ColorContrastTest.
 */
class NoLowContrastColorsInSourceTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File)
        .first { it.isDirectory }

    private val scopeDirs = listOf("screens/patient", "screens/session", "screens/auth", "components")
    private val scopeFiles = listOf("screens/ExerciseSessionScreen.kt")

    private val brand = "(PrimaryBlue|SuccessGreen|WarningOrange|ErrorRed)"
    private val textLike = "(color|contentColor|selectedTextColor|selectedIconColor|focusedBorderColor)"

    private val rules: List<Pair<String, Regex>> = listOf(
        "Slate300/Slate400 as a text, nav or border colour (use TextSecondary for text, Slate500 for borders)" to
            Regex("""\b(color|unselectedTextColor|unselectedIconColor|placeholderColor|uncheckedColor|uncheckedTrackColor|focusedBorderColor|unfocusedBorderColor|selectedTextColor|selectedIconColor|containerColor|contentColor)\s*=[^\n]*\bSlate(300|400)\b"""),
        "brand colour as a fill (use the *Solid token: it carries white text)" to
            Regex("""\bcontainerColor\s*=[^\n]*\b$brand\b"""),
        "brand colour as text or a graphic (use PrimaryBlueText / *Text for text, *Solid for shapes)" to
            Regex("""\b$textLike\s*=[^\n]*\b$brand\b"""),
        "brand colour in a score / status branch (use the *Text or *Solid token)" to
            Regex("""->\s*$brand\s*$""")
    )

    /** Describes every violation in [text]; exposed so the scanner itself can be tested. */
    internal fun findViolations(text: String): List<String> {
        val found = mutableListOf<String>()
        text.lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) return@forEachIndexed
            if ("contrast-ok" in raw) return@forEachIndexed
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
    fun noScreenUsesALowContrastBrandColourWhereItCarriesTextOrShapes() {
        val files = scopedFiles()
        assertTrue("expected to scan some files", files.size > 10)
        val violations = files.flatMap { file ->
            findViolations(file.readText()).map { "${file.relativeTo(uiRoot).path}: $it" }
        }
        assertTrue("Low-contrast colour use:\n" + violations.joinToString("\n"), violations.isEmpty())
    }

    @Test
    fun theScannerFlagsBadLinesAndAcceptsGoodOnes() {
        val bad = listOf(
            "Text(\"Hi\", color = Slate400)",
            "color = Slate300,",
            "unselectedTextColor = Slate400",
            "colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),",
            "containerColor = if (done) SuccessGreen else Slate200",
            "CircularProgressIndicator(color = PrimaryBlue)",
            "\"Good\" -> PrimaryBlue",
            "focusedBorderColor = PrimaryBlue,",
            "selectedTextColor = PrimaryBlue,"
        )
        val good = listOf(
            "Text(\"Hi\", color = TextSecondary)",
            "colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid),",
            "containerColor = SuccessGreenLight",
            "color = PrimaryBlueText,",
            "\"Good\" -> PrimaryBlueText",
            "tint = Slate400,   // decorative icon beside text",
            "iconColor = Slate400,",
            "color = Slate400  // contrast-ok: divider, decorative",
            "// color = Slate400 in a comment"
        )
        bad.forEach { assertTrue("should flag: $it", findViolations(it).isNotEmpty()) }
        good.forEach { assertEquals("should accept: $it", emptyList<String>(), findViolations(it)) }
    }
}
