package com.tech.stream.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/** The colours drawn over the live camera: the scrim behind text, and the good/adjust skeleton pair. */
class CameraTokensTest {

    @Test
    fun theScrimBehindEveryCameraTextIsAtLeastSeventyFivePercent() {
        assertTrue("CameraScrim alpha is ${CameraScrim.alpha}", CameraScrim.alpha >= 0.75f)
        assertEquals(Black.red, CameraScrim.red, 0f)
    }

    @Test
    fun everyColourPairOnTheCameraScrimIsInTheContrastCatalogue() {
        val onScrim = ColorPairs.all.filter { it.background == CameraScrim }
        val textOnScrim = onScrim.filter { it.foreground == White && it.minRatio >= ContrastPair.TEXT }
        assertTrue("white text on the scrim must be a 4.5:1 pair", textOnScrim.isNotEmpty())
        assertTrue(onScrim.any { it.foreground == FormGood && it.minRatio >= ContrastPair.GRAPHIC })
        assertTrue(onScrim.any { it.foreground == FormAdjust && it.minRatio >= ContrastPair.GRAPHIC })
        // checked against a white wall behind the scrim, the worst case
        onScrim.forEach { assertEquals(White, it.behind) }
    }

    // ------------------------------------------------------------------ colour-blind safety of the skeleton pair

    private fun linear(c: Float): Double = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun lab(r: Double, g: Double, b: Double): Triple<Double, Double, Double> {
        val x = 0.4124 * r + 0.3576 * g + 0.1805 * b
        val y = 0.2126 * r + 0.7152 * g + 0.0722 * b
        val z = 0.0193 * r + 0.1192 * g + 0.9505 * b
        fun f(t: Double) = if (t > 0.008856) Math.cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f(x / 0.95047); val fy = f(y); val fz = f(z / 1.08883)
        return Triple(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    /** Machado et al. (2009), severity 1.0, applied in linear RGB. */
    private val simulations = mapOf(
        "none" to arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0)),
        "protanopia" to arrayOf(doubleArrayOf(0.152286, 1.052583, -0.204868), doubleArrayOf(0.114503, 0.786281, 0.099216), doubleArrayOf(-0.003882, -0.048116, 1.051998)),
        "deuteranopia" to arrayOf(doubleArrayOf(0.367322, 0.860646, -0.227968), doubleArrayOf(0.280085, 0.672501, 0.047413), doubleArrayOf(-0.011820, 0.042940, 0.968881)),
        "tritanopia" to arrayOf(doubleArrayOf(1.255528, -0.076749, -0.178779), doubleArrayOf(-0.078411, 0.930809, 0.147602), doubleArrayOf(0.004733, 0.691367, 0.303900))
    )

    private fun seen(color: Color, matrix: Array<DoubleArray>): Triple<Double, Double, Double> {
        val rgb = doubleArrayOf(linear(color.red), linear(color.green), linear(color.blue))
        val out = DoubleArray(3) { row -> (0 until 3).sumOf { matrix[row][it] * rgb[it] }.coerceIn(0.0, 1.0) }
        return lab(out[0], out[1], out[2])
    }

    private fun distance(a: Triple<Double, Double, Double>, b: Triple<Double, Double, Double>) =
        sqrt((a.first - b.first).pow(2) + (a.second - b.second).pow(2) + (a.third - b.third).pow(2))

    @Test
    fun goodAndAdjustStayApartForRedGreenAndBlueYellowColourBlindness() {
        simulations.forEach { (name, matrix) ->
            val apart = distance(seen(FormGood, matrix), seen(FormAdjust, matrix))
            assertTrue("good/adjust colours are only ${"%.0f".format(apart)} apart (CIE76) for $name", apart >= 40)
        }
    }

    @Test
    fun withoutColourAtAllTheTwoAreNearlyTheSameGreyWhichIsWhyTheShapeCarriesTheMessage() {
        val a = seen(FormGood, simulations.getValue("none")).first
        val b = seen(FormAdjust, simulations.getValue("none")).first
        // lightness (L*) differs by only a few points: in a greyscale view colour cannot tell them apart.
        // The skeleton therefore also differs in line (solid vs dashed) and joint (disc vs ring),
        // checked on a real render in SkeletonShapeTest.
        assertTrue("L* ${a.toInt()} vs ${b.toInt()}", abs(a - b) < 15)
    }
}
