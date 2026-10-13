package com.tech.stream.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * WCAG 2.1 AA contrast for every colour pairing the app uses: the catalog in [ColorPairs] (text
 * 4.5:1, shapes and borders 3:1) and every on-colour / container pair in the Material colour scheme.
 * A token change that breaks contrast fails the build.
 */
class ColorContrastTest {

    private fun linear(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(c: Color): Double =
        0.2126 * linear(c.red) + 0.7152 * linear(c.green) + 0.0722 * linear(c.blue)

    /** [top] drawn over [bottom]: an opaque result. */
    private fun over(top: Color, bottom: Color): Color {
        val a = top.alpha
        return Color(
            red = top.red * a + bottom.red * (1 - a),
            green = top.green * a + bottom.green * (1 - a),
            blue = top.blue * a + bottom.blue * (1 - a),
            alpha = 1f
        )
    }

    private fun ratio(a: Color, b: Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    private fun ratio(pair: ContrastPair): Double {
        val background = over(pair.background, pair.behind)
        val foreground = over(pair.foreground, background)
        return ratio(foreground, background)
    }

    @Test
    fun theRatioHelperMatchesKnownValues() {
        assertEquals(21.0, ratio(White, Black), 0.01)
        assertEquals(1.0, ratio(White, White), 0.001)
        // The reason the role tokens exist: the brand colours fail with white text.
        assertEquals(2.77, ratio(White, PrimaryBlue), 0.01)
        assertEquals(2.54, ratio(White, SuccessGreen), 0.01)
        assertEquals(4.83, ratio(White, PrimaryBlueSolid), 0.01)
    }

    @Test
    fun theBrandColoursReallyDoFailAsTextFills() {
        // If these ever started passing, the Solid / Text role tokens would be unnecessary.
        assertTrue(ratio(White, PrimaryBlue) < 4.5)
        assertTrue(ratio(White, SuccessGreen) < 4.5)
        assertTrue(ratio(White, Teal500) < 4.5)
        assertTrue(ratio(Slate400, White) < 4.5)
        assertTrue(ratio(Slate300, Slate50) < 3.0)
    }

    @Test
    fun everyApprovedPairMeetsItsMinimumRatio() {
        val rows = ColorPairs.all.map { it to ratio(it) }
        rows.forEach { (pair, r) ->
            println("CONTRAST %5.2f (min %.1f) %s".format(r, pair.minRatio, pair.name))
        }
        val failures = rows.filter { (pair, r) -> r < pair.minRatio }
            .map { (pair, r) -> "%s: %.2f:1, needs %.1f:1".format(pair.name, r, pair.minRatio) }
        assertTrue("Colour pairs below their minimum contrast:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun pairNamesAreUnique() {
        val duplicates = ColorPairs.all.groupBy { it.name }.filter { it.value.size > 1 }.keys
        assertTrue("Duplicate pair names: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun theMaterialColourSchemeMeetsContrast() {
        val s = StreamColorScheme
        val textPairs = listOf(
            "primary / onPrimary" to (s.onPrimary to s.primary),
            "primaryContainer / onPrimaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
            "secondary / onSecondary" to (s.onSecondary to s.secondary),
            "secondaryContainer / onSecondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
            "tertiary / onTertiary" to (s.onTertiary to s.tertiary),
            "tertiaryContainer / onTertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
            "error / onError" to (s.onError to s.error),
            "errorContainer / onErrorContainer" to (s.onErrorContainer to s.errorContainer),
            "background / onBackground" to (s.onBackground to s.background),
            "surface / onSurface" to (s.onSurface to s.surface),
            "surfaceVariant / onSurfaceVariant" to (s.onSurfaceVariant to s.surfaceVariant),
            "inverseSurface / inverseOnSurface" to (s.inverseOnSurface to s.inverseSurface),
            "onSurfaceVariant on surfaceContainerLow" to (s.onSurfaceVariant to s.surfaceContainerLow),
            "onSurfaceVariant on surfaceContainerHighest" to (s.onSurfaceVariant to s.surfaceContainerHighest),
            "primary text (text buttons, links) on surface" to (s.primary to s.surface),
            "primary text on background" to (s.primary to s.background),
            "error text on surface" to (s.error to s.surface)
        )
        val shapePairs = listOf(
            "outline on surface (field borders)" to (s.outline to s.surface),
            "outline on background" to (s.outline to s.background),
            "primary on surface (focus ring, progress)" to (s.primary to s.surface)
        )
        val failures = textPairs.filter { (_, p) -> ratio(p.first, p.second) < 4.5 }.map { it.first } +
            shapePairs.filter { (_, p) -> ratio(p.first, p.second) < 3.0 }.map { it.first }
        assertTrue("Material colour roles below their contrast minimum: $failures", failures.isEmpty())
    }

    @Test
    fun theSurfaceTintIsNeutralOnWhite() {
        // Material blends surfaceTint into elevated surfaces (the bottom bar turned light blue with the
        // default). Our surfaces are white, so the tint must be white. Color.Transparent would be wrong:
        // it is black with zero alpha and Material blends it in as grey.
        assertEquals(White, StreamColorScheme.surfaceTint)
        assertEquals(White, StreamColorScheme.surface)
    }
}
