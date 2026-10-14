package com.tech.stream.ui.components

import com.tech.stream.ui.theme.ColorPairs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The rules the shared components keep that need no screen to check. */
class ComponentsContractTest {

    // ------------------------------------------------------------------ width sharing in the bottom bar

    @Test
    fun equalWidthsWhileEveryLabelFitsItsShare() {
        assertArrayEquals(intArrayOf(90, 90, 90, 90), distribute(360, listOf(60, 80, 70, 60)))
    }

    @Test
    fun wideItemsTakeWhatTheyNeedAndTheRestSplitTheRemainder() {
        // 1.3x text on 360dp (in dp): Exercises 107 and Progress 95 need more than 90.
        val w = distribute(360, listOf(72, 107, 95, 73))
        assertEquals(360, w.sum())
        assertTrue(w[1] >= 107 && w[2] >= 95)
        assertTrue("narrow items keep what they need: $w", w[0] >= 72 && w[3] >= 73)
    }

    @Test
    fun whenNothingFitsInOneRowTheItemsFallBackToEqualWidths() {
        assertArrayEquals(intArrayOf(90, 90, 90, 90), distribute(360, listOf(88, 154, 134, 100)))
    }

    @Test
    fun theRowAlwaysFillsTheWidthAndNoItemIsNarrowerThanItsContentWhenItFits() {
        for (total in 300..420 step 7) {
            val natural = listOf(70, 100 + total % 9, 90, 72)
            val w = distribute(total, natural)
            assertEquals(total, w.sum())
            if (natural.sum() <= total) natural.indices.forEach { assertTrue("$total $natural ${w.toList()}", w[it] >= natural[it]) }
        }
    }

    @Test
    fun theBarStaysOneRowWhileEveryLabelFitsWhole() {
        assertEquals(4, barColumns(360, listOf(72, 107, 95, 73)))
    }

    @Test
    fun theBarGoesToTwoRowsOfTwoWhenOneRowIsTooNarrow() {
        // 2.0x text: 88 + 168 + 148 + 114 does not fit 360, but each label fits half the width (180).
        assertEquals(2, barColumns(360, listOf(88, 168, 148, 114)))
    }

    @Test
    fun theBarGoesToOneItemPerRowWhenEvenHalfTheWidthIsTooNarrow() {
        assertEquals(1, barColumns(360, listOf(88, 200, 148, 114)))
    }

    @Test
    fun aLongerLabelMovesTheBarToTwoRowsSoTheDecisionFollowsTheLabelsNotTheFontScale() {
        assertEquals(4, barColumns(360, listOf(72, 90, 90, 73)))
        assertEquals(2, barColumns(360, listOf(72, 140, 90, 73)))
    }

    // ------------------------------------------------------------------ chip colours are approved pairs

    @Test
    fun everyChipColourPairIsInTheContrastCatalogue() {
        listOf(ChipColors.Success, ChipColors.Info, ChipColors.Warning, ChipColors.Error, ChipColors.Neutral, ChipColors.Violet, ChipColors.Teal).forEach { chip ->
            val listed = ColorPairs.all.any { it.foreground == chip.content && it.background == chip.container && it.minRatio >= 4.5 }
            assertTrue("chip pair $chip is not an approved 4.5:1 pair in ColorPairs", listed)
        }
    }

    @Test
    fun scoreBandsMapToChipColoursInOnePlace() {
        assertEquals(ChipColors.Success, scoreChipColors("Excellent"))
        assertEquals(ChipColors.Info, scoreChipColors("Good"))
        assertEquals(ChipColors.Warning, scoreChipColors("Fair"))
        assertEquals(ChipColors.Error, scoreChipColors("Try Again"))
        assertEquals(ChipColors.Error, scoreChipColors("anything else"))
    }

    // ------------------------------------------------------------------ components use tokens only

    private val componentsDir: File = listOf("src/main/java/com/tech/stream/ui/components", "app/src/main/java/com/tech/stream/ui/components")
        .map(::File).first { it.isDirectory }

    private val rules: List<Pair<String, Regex>> = listOf(
        "a colour literal (use a token from Color.kt)" to Regex("""\bColor\(0x"""),
        "a font size or line height (use the type scale)" to Regex("""\b(fontSize|lineHeight)\s*="""),
        "a sp literal (use the type scale)" to Regex("""\b\d+(\.\d+)?\.sp\b"""),
        "a raw brand colour that fails contrast as text or fill (use the role token)" to
            Regex("""\b(PrimaryBlue|PrimaryBlueDark|PrimaryBlueLight|SuccessGreen|SuccessGreenDark|WarningOrange|ErrorRed|ErrorRedDark|Teal500|Purple500|Slate300|Slate400)\b(?!\w)""")
    )

    internal fun findViolations(text: String): List<String> {
        val found = mutableListOf<String>()
        text.lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*") || line.startsWith("import ")) return@forEachIndexed
            rules.forEach { (name, regex) -> if (regex.containsMatchIn(line)) found += "line ${index + 1}: $name: $line" }
        }
        return found
    }

    @Test
    fun sharedComponentsUseOnlyColourAndTypeTokens() {
        // PoseOverlayCanvas draws the skeleton over the camera with its own colours; its contrast is the
        // session screen's overlay work (B6, F-09), not a shared component.
        val files = componentsDir.listFiles { f -> f.extension == "kt" && f.name != "PoseOverlayCanvas.kt" }!!.toList()
        assertTrue(files.size >= 8)
        val violations = files.flatMap { f -> findViolations(f.readText()).map { "${f.name}: $it" } }
        assertTrue("Literals in shared components:\n" + violations.joinToString("\n"), violations.isEmpty())
    }

    @Test
    fun theScannerFlagsLiteralsAndAcceptsTokens() {
        listOf("val c = Color(0xFF0EA5E9)", "fontSize = 14.sp", "Text(x, color = PrimaryBlue)", "tint = SuccessGreen", "color = Slate400")
            .forEach { assertTrue("should flag: $it", findViolations(it).isNotEmpty()) }
        listOf("color = PrimaryBlueText", "tint = SuccessGreenText", "containerColor = PrimaryBlueSolid", "color = TextSecondary", "tint = ErrorRedSolid")
            .forEach { assertEquals("should accept: $it", emptyList<String>(), findViolations(it)) }
    }
}
