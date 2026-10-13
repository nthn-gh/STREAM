package com.tech.stream.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Spacing, icon sizes and corner radii sit on the 4dp grid of the locked scale (4 / 8 / 12 / 16 / 20 / 24).
 * Before B5 there were 59 literals off it (6, 10, 14, 18, 22, 3, 5). Hairlines (1dp, 2dp) are not spacing.
 * Onboarding is out of scope (F-38).
 */
class NoOffGridDpInSourceTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File)
        .first { it.isDirectory }

    private val dpLiteral = Regex("""(?<![\d.])(\d+)\.dp\b""")
    private val allowedOffGrid = setOf(1, 2)

    internal fun findViolations(text: String): List<String> {
        val found = mutableListOf<String>()
        text.lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) return@forEachIndexed
            dpLiteral.findAll(line).forEach { match ->
                val value = match.groupValues[1].toInt()
                if (value % 4 != 0 && value !in allowedOffGrid) {
                    found += "line ${index + 1}: ${value}.dp is off the 4dp grid: $line"
                }
            }
        }
        return found
    }

    @Test
    fun noScreenOrComponentUsesAnOffGridDpValue() {
        val files = uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && "onboarding" !in it.path }
            .toList()
        assertTrue("expected to scan some files", files.size > 20)
        val violations = files.flatMap { file ->
            findViolations(file.readText()).map { "${file.relativeTo(uiRoot).path}: $it" }
        }
        assertTrue("Off-grid dp values:\n" + violations.joinToString("\n"), violations.isEmpty())
    }

    @Test
    fun theScannerFlagsOffGridValuesAndAcceptsTheScale() {
        val bad = listOf(
            "Modifier.size(18.dp)", "Arrangement.spacedBy(6.dp)", "padding(horizontal = 14.dp, vertical = 10.dp)",
            "RoundedCornerShape(14.dp)", "Modifier.size(22.dp)", "vertical = 3.dp", "vertical = 5.dp"
        )
        val good = listOf(
            "Modifier.size(20.dp)", "Arrangement.spacedBy(8.dp)", "padding(horizontal = 16.dp, vertical = 12.dp)",
            "defaultElevation = 1.dp", "border(2.dp, color)", "heightIn(min = 52.dp)", "Modifier.size(36.dp)",
            "0.5.dp", "// size(18.dp) in a comment"
        )
        bad.forEach { assertTrue("should flag: $it", findViolations(it).isNotEmpty()) }
        good.forEach { assertEquals("should accept: $it", emptyList<String>(), findViolations(it)) }
    }

    @Test
    fun theTokensAreOnTheScale() {
        listOf(Spacing.xs, Spacing.sm, Spacing.md, Spacing.lg, Spacing.xl, Spacing.xxl).forEach {
            assertEquals("$it", 0f, it.value % 4f, 0f)
        }
        assertEquals(listOf(4f, 8f, 12f, 16f, 20f, 24f), listOf(Spacing.xs, Spacing.sm, Spacing.md, Spacing.lg, Spacing.xl, Spacing.xxl).map { it.value })
    }
}
