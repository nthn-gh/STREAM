package com.tech.stream.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The type scale: every slot is ours, in DM Sans, never below 16sp for reading text, 1.5 line height. */
class TypographyTest {

    private val t = StreamTypography

    private val slots: Map<String, TextStyle> = mapOf(
        "displayLarge" to t.displayLarge, "displayMedium" to t.displayMedium, "displaySmall" to t.displaySmall,
        "headlineLarge" to t.headlineLarge, "headlineMedium" to t.headlineMedium, "headlineSmall" to t.headlineSmall,
        "titleLarge" to t.titleLarge, "titleMedium" to t.titleMedium, "titleSmall" to t.titleSmall,
        "bodyLarge" to t.bodyLarge, "bodyMedium" to t.bodyMedium, "bodySmall" to t.bodySmall,
        "labelLarge" to t.labelLarge, "labelMedium" to t.labelMedium, "labelSmall" to t.labelSmall
    )

    private fun size(style: TextStyle) = style.fontSize.value
    private fun ratio(style: TextStyle) = style.lineHeight.value / style.fontSize.value

    private val readingStyles = listOf(
        "titleMedium", "titleSmall", "bodyLarge", "bodyMedium", "bodySmall", "labelLarge", "labelMedium"
    )

    @Test
    fun everySlotIsDefinedByUsAndSetInDmSans() {
        slots.forEach { (name, style) ->
            assertTrue("$name has no font size", style.fontSize.isSp)
            assertTrue("$name has no line height", style.lineHeight.isSp)
            assertNotNull("$name has no font family", style.fontFamily)
            assertEquals("$name should use the DM Sans family for its size", dmSansFor(size(style).toInt()), style.fontFamily)
            assertTrue("$name should have an explicit weight", style.fontWeight != null)
        }
    }

    @Test
    fun readingTextIsNeverBelow16sp() {
        readingStyles.forEach { name ->
            assertTrue("$name is ${size(slots.getValue(name))}sp, below 16sp", size(slots.getValue(name)) >= 16f)
        }
    }

    @Test
    fun theCaptionIsTheOnlyStyleBelow16sp() {
        val small = slots.filter { size(it.value) < 16f }.keys
        assertEquals(setOf("labelSmall"), small)
        assertEquals(12f, size(t.labelSmall), 0f)
    }

    @Test
    fun readingStylesHaveAtLeast1_5LineHeightAndHeadingsKeepTheSpecRatios() {
        readingStyles.forEach { name ->
            val r = ratio(slots.getValue(name))
            assertTrue("$name line height is ${"%.2f".format(r)}x, below 1.5x", r >= 1.5f - 0.001f)
        }
        assertTrue("caption line height", ratio(t.labelSmall) >= 1.5f - 0.001f)
        // Headings keep the locked spec ratios (1.2 to 1.5).
        listOf("displayLarge", "displayMedium", "displaySmall", "headlineLarge", "headlineMedium", "headlineSmall", "titleLarge")
            .forEach { name ->
                val r = ratio(slots.getValue(name))
                assertTrue("$name line height ${"%.2f".format(r)}x is outside 1.2-1.5", r in 1.2f..1.5f)
            }
    }

    @Test
    fun theFourWeightsTheUiUsesAreAllInTheFamily() {
        val family = t.bodyMedium.fontFamily as FontFamily
        // FontListFontFamily exposes its fonts; the weights are what the screens ask for.
        val fonts = (family as androidx.compose.ui.text.font.FontListFontFamily).fonts
        assertEquals(
            setOf(400, 500, 600, 700),
            fonts.map { it.weight.weight }.toSet()
        )
    }

    private val projectRoot: File = listOf("src/main", "app/src/main").map(::File).first { it.isDirectory }

    @Test
    fun theFontFileAndItsLicenceAreBundled() {
        val font = File(projectRoot, "res/font/dm_sans.ttf")
        assertTrue("missing ${font.path}", font.isFile)
        assertTrue("font file is suspiciously small: ${font.length()} bytes", font.length() > 100_000)
        val bytes = font.readBytes()
        assertEquals("not a TrueType file", 0x00010000, java.nio.ByteBuffer.wrap(bytes, 0, 4).int)
        assertTrue("expected a variable font (fvar table)", String(bytes, Charsets.ISO_8859_1).contains("fvar"))

        val licence = File(projectRoot, "assets/licenses/DMSans-OFL.txt")
        assertTrue("missing ${licence.path}", licence.isFile)
        val text = licence.readText()
        assertTrue("licence text missing", "SIL OPEN FONT LICENSE" in text)
        assertTrue("copyright holder missing", "DM Sans Project Authors" in text)
    }
}
