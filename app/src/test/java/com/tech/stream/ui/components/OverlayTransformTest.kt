package com.tech.stream.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The overlay mapping for a 3:4 frame (480 x 640, what the analysis gives in portrait) over camera
 * areas of different shapes, mirrored and not, with the numbers worked out by hand.
 */
class OverlayTransformTest {

    private val d = 0.001f

    private fun t(viewW: Float, viewH: Float, mirrored: Boolean = false, frameW: Int = 480, frameH: Int = 640) =
        OverlayTransform(frameW, frameH, viewW, viewH, mirrored)

    // ------------------------------------------------------------------ 3:4 area: the old formula was right

    @Test
    fun anAreaOfTheSameShapeNeedsNoCropAndMapsStraightThrough() {
        val tr = t(360f, 480f) // 3:4
        assertEquals(0.75f, tr.scale, d)
        assertEquals(0f, tr.offsetX, d)
        assertEquals(0f, tr.offsetY, d)
        val p = tr.map(0.25f, 0.5f)
        assertEquals(90f, p.x, d)
        assertEquals(240f, p.y, d)
    }

    @Test
    fun mirroringFlipsOnlyX() {
        val tr = t(360f, 480f, mirrored = true)
        val p = tr.map(0.25f, 0.5f)
        assertEquals(270f, p.x, d)
        assertEquals(240f, p.y, d)
    }

    // ------------------------------------------------------------------ taller (narrower) area: sides are cropped

    @Test
    fun aTallerAreaScalesByHeightAndCropsTheSides() {
        val tr = t(360f, 600f) // aspect 0.6, narrower than 3:4
        assertEquals(600f / 640f, tr.scale, d) // 0.9375
        assertEquals(-45f, tr.offsetX, d)      // (360 - 480 * 0.9375) / 2
        assertEquals(0f, tr.offsetY, d)
        assertEquals(180f, tr.map(0.5f, 0.5f).x, d)  // the middle stays in the middle
        assertEquals(-45f, tr.map(0f, 0.5f).x, d)    // the left edge of the frame is off the view
        assertEquals(405f, tr.map(1f, 0.5f).x, d)
        assertFalse(tr.isVisible(0.02f, 0.5f))
        assertTrue(tr.isVisible(0.5f, 0.5f))
    }

    @Test
    fun aTallerAreaMirrored() {
        val tr = t(360f, 600f, mirrored = true)
        assertEquals(405f, tr.map(0f, 0.5f).x, d)  // frame left edge becomes the right, beyond the view
        assertEquals(-45f, tr.map(1f, 0.5f).x, d)
        assertEquals(180f, tr.map(0.5f, 0.5f).x, d)
        assertEquals(300f, tr.map(0.5f, 0.5f).y, d)
    }

    // ------------------------------------------------------------------ wider (shorter) area: top and bottom are cropped

    @Test
    fun aWiderAreaScalesByWidthAndCropsTopAndBottom() {
        val tr = t(360f, 400f) // aspect 0.9, wider than 3:4
        assertEquals(0.75f, tr.scale, d)
        assertEquals(0f, tr.offsetX, d)
        assertEquals(-40f, tr.offsetY, d)          // (400 - 640 * 0.75) / 2
        assertEquals(200f, tr.map(0.5f, 0.5f).y, d)
        assertEquals(-40f, tr.map(0.5f, 0f).y, d)
        assertEquals(440f, tr.map(0.5f, 1f).y, d)
        assertFalse(tr.isVisible(0.5f, 0.02f))
    }

    @Test
    fun aVeryWideAreaMirrored() {
        val tr = t(360f, 200f, mirrored = true)
        assertEquals(0.75f, tr.scale, d)
        assertEquals(-140f, tr.offsetY, d)
        val p = tr.map(0.2f, 0.5f)
        assertEquals(288f, p.x, d)  // (1 - 0.2) * 360
        assertEquals(100f, p.y, d)
    }

    // ------------------------------------------------------------------ the frame size is a parameter

    @Test
    fun aDifferentFrameShapeGivesADifferentMappingNotTheAssumed640x480() {
        // 720 x 1280 (9:16) over the same 3:4 area: scale by width, top and bottom cropped
        val tall = t(360f, 480f, frameW = 720, frameH = 1280)
        assertEquals(0.5f, tall.scale, d)
        assertEquals(0f, tall.offsetX, d)
        assertEquals(-80f, tall.offsetY, d)
        val assumed = t(360f, 480f)
        assertTrue("the two frame shapes must not map alike", tall.map(0.5f, 0.1f).y != assumed.map(0.5f, 0.1f).y)
    }

    @Test
    fun aLandscapeFrameWouldBeHandledToo() {
        val tr = t(360f, 480f, frameW = 640, frameH = 480)
        assertEquals(1f, tr.scale, d)
        assertEquals(-140f, tr.offsetX, d)
        assertEquals(0f, tr.offsetY, d)
    }

    @Test
    fun theCentreOfTheFrameIsAlwaysTheCentreOfTheViewAndScaleCoversTheView() {
        listOf(360f to 480f, 360f to 600f, 360f to 400f, 360f to 200f, 411f to 523f).forEach { (w, h) ->
            listOf(false, true).forEach { mirrored ->
                val tr = t(w, h, mirrored)
                val c = tr.map(0.5f, 0.5f)
                assertEquals(w / 2f, c.x, d)
                assertEquals(h / 2f, c.y, d)
                assertTrue("scaled frame covers the view", tr.frameWidth * tr.scale >= w - d && tr.frameHeight * tr.scale >= h - d)
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun anInvalidFrameSizeIsRejected() {
        t(360f, 480f, frameW = 0)
    }
}
