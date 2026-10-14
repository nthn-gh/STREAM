package com.tech.stream.ui.screens.session

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.tech.stream.ml.RepCounter
import com.tech.stream.ui.components.drawSkeleton
import com.tech.stream.ui.preview.SessionSamples
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * F-10 on a real render: the skeleton for "good form" and for "adjust" must be tell-apart-able with
 * no colour at all. Both are drawn over black (so only the skeleton is lit) and looked at as
 * luminance only, which is what a greyscale view keeps: the dashed "adjust" line and its hollow joints
 * light clearly fewer pixels than the solid "good" line and its filled joints, while the two colours
 * themselves come out almost the same grey. (The pictures: session_skeleton_pair_greyscale.)
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SkeletonShapeTest {

    private class Lit(val count: Int, val averageGrey: Double)

    /** Pixels brighter than the passive (white, translucent) body lines, so only the tracked arm counts. */
    private fun render(good: Boolean): Lit {
        val width = 510
        val height = 678
        val image = ImageBitmap(width, height)
        CanvasDrawScope().draw(Density(3f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
            drawRect(Color.Black)
            drawSkeleton(
                pose = SessionSamples.pose, hands = emptyList(),
                imageWidth = SessionSamples.FRAME_WIDTH, imageHeight = SessionSamples.FRAME_HEIGHT,
                isGoodForm = good, trackedArm = RepCounter.ArmSide.LEFT, trackedHandIndex = null, mirrored = false
            )
        }
        val pixels = image.toPixelMap()
        var count = 0
        var sum = 0.0
        for (y in 0 until height) for (x in 0 until width) {
            val c = pixels[x, y]
            val luma = 0.2126 * c.red + 0.7152 * c.green + 0.0722 * c.blue
            if (luma > 0.45) {
                count++
                sum += luma
            }
        }
        return Lit(count, if (count == 0) 0.0 else sum / count)
    }

    @Test
    fun theAdjustSkeletonLightsClearlyFewerPixelsThanTheGoodOne() {
        val good = render(good = true)
        val adjust = render(good = false)
        assertTrue("good lights ${good.count} pixels", good.count > 400)
        assertTrue("adjust must be dashed and hollow: good ${good.count} vs adjust ${adjust.count}", adjust.count < good.count * 0.85)
    }

    @Test
    fun yetTheTwoColoursAreNearlyTheSameGreySoOnlyTheShapeTellsThemApart() {
        val good = render(good = true)
        val adjust = render(good = false)
        assertTrue("greys ${good.averageGrey} vs ${adjust.averageGrey}", abs(good.averageGrey - adjust.averageGrey) < 0.15)
    }
}
