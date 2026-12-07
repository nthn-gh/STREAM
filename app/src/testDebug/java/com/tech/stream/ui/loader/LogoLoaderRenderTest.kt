package com.tech.stream.ui.loader

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real loader drawing (drawLogoLoader, the code the app runs) at the stages the web version is
 * checked at, on the app screen colour, at phone size, and writes PNGs to app/build/loader-frames/ so they
 * can be looked at and compared with the web. Also checks, from the pixels, that the stages really differ.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class LogoLoaderRenderTest {
    private val density = 2.75f
    private val screenW = (360 * density).toInt()
    private val screenH = (640 * density).toInt()
    private val boxW = (223 * density).toInt() // 62% of the short side, like StartupLoaderScreen
    private val boxH = (boxW * LogoPaths.VIEW_HEIGHT / LogoPaths.VIEW_WIDTH).toInt()
    private val bg = 0xFFF8FAFC.toInt() // Slate50
    private val shapes = LogoShapes()
    private var now = 1_000.0

    private fun engineAt(progress: Float, settleMs: Int = 1200, speed: Float = 1f): LogoLoaderEngine {
        val e = LogoLoaderEngine(speedScale = speed, random = Random(3))
        e.advance(now)
        e.setProgress(progress)
        var waited = 0
        // glide there, then let the pops and pulses settle as they would on screen
        while (e.state().visual < progress - 0.01f || waited < settleMs) {
            now += 16.0
            e.advance(now)
            if (e.state().visual >= progress - 0.01f) waited += 16
        }
        return e
    }

    private fun step(e: LogoLoaderEngine, frames: Int) {
        repeat(frames) {
            now += 16.0
            e.advance(now)
        }
    }

    private fun render(name: String, engine: LogoLoaderEngine): Bitmap {
        val image = ImageBitmap(screenW, screenH)
        CanvasDrawScope().draw(Density(density), LayoutDirection.Ltr, Canvas(image), Size(screenW.toFloat(), screenH.toFloat())) {
            drawRect(Color(bg))
            inset(left = (screenW - boxW) / 2f, top = (screenH - boxH) / 2f, right = (screenW - boxW) / 2f, bottom = (screenH - boxH) / 2f) {
                drawLogoLoader(engine, shapes)
            }
        }
        val bmp = image.asAndroidBitmap()
        val dir = File("build/loader-frames").also { it.mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bmp
    }

    private fun distance(p: Int) = abs((p shr 16 and 0xFF) - 0xF8) + abs((p shr 8 and 0xFF) - 0xFA) + abs((p and 0xFF) - 0xFC)

    private fun isInk(p: Int) = distance(p) > 40

    private fun inkPixels(bmp: Bitmap, minDistance: Int = 40): Int {
        var n = 0
        for (y in 0 until bmp.height step 2) for (x in 0 until bmp.width step 2) if (distance(bmp.getPixel(x, y)) > minDistance) n++
        return n
    }

    /** The heartbeat / brain teal (#19A99D) and its glows. */
    private fun tealPixels(bmp: Bitmap): Int {
        var n = 0
        for (y in 0 until bmp.height step 2) for (x in 0 until bmp.width step 2) {
            val p = bmp.getPixel(x, y)
            val r = p shr 16 and 0xFF
            val g = p shr 8 and 0xFF
            val b = p and 0xFF
            if (g > 130 && g > r + 60 && b > 110 && b < g + 10) n++
        }
        return n
    }

    @Test
    fun rendersEveryStageToAFrameAndEachStageDrawsMore() {
        val stages = listOf(0f, 10f, 25f, 50f, 70f, 80f, 90f, 99f)
        val frames = stages.map { render("progress-%03d".format(it.toInt()), engineAt(it)) }
        val faint = frames.map { inkPixels(it) }
        val strong = frames.map { inkPixels(it, minDistance = 250) } // fully saturated brand colour
        assertTrue("the dormant logo is faint but present: $faint", faint.first() > 500)
        assertTrue("and has no saturated colour yet: $strong", strong.first() < 50)
        assertTrue("by 99 the logo is fully lit: $strong", strong.last() > 5_000)
        assertTrue("saturated ink never shrinks as progress rises: $strong", strong.zipWithNext().all { (a, b) -> b >= a - 150 })
    }

    @Test
    fun theHeartbeatAndBrainAreTealOnlyOnceTheyHaveBeenReached() {
        val early = tealPixels(render("teal-check-25", engineAt(25f)))
        val late = tealPixels(render("teal-check-99", engineAt(99f)))
        assertTrue("teal appears with the heartbeat and brain: $early -> $late", late > early * 3)
    }

    @Test
    fun rendersTheCompletionAndTheErrorState() {
        val e = engineAt(99f, settleMs = 300, speed = 4f)
        e.setProgress(100f)
        while (e.state().phase != LogoLoaderEngine.Phase.Completing) step(e, 1)
        step(e, 22) // about 350 ms into the 760 ms animation
        val during = render("completion-mid", e)
        while (e.state().phase != LogoLoaderEngine.Phase.Complete) step(e, 1)
        val after = render("completion-end", e)
        assertTrue(inkPixels(during) > 0 && inkPixels(after) > 0)
        assertEquals(1f, e.logoScale, 0.001f)

        val err = engineAt(50f)
        err.setStatus(LogoLoaderEngine.Status.Error)
        step(err, 110)
        render("error-50", err)
        assertEquals(LogoLoaderEngine.Phase.Error, err.state().phase)
    }

    @Test
    fun theLoaderPaintsNoBackgroundOfItsOwn() {
        val bmp = render("background-check", engineAt(99f))
        assertEquals(bg, bmp.getPixel(4, 4))
        assertEquals(bg, bmp.getPixel(bmp.width - 5, bmp.height - 5))
    }

    @Test
    fun theLogoIsCentredAndKeepsItsAspectRatio() {
        val bmp = render("centre-check", engineAt(99f))
        var minX = bmp.width
        var maxX = 0
        var minY = bmp.height
        var maxY = 0
        for (y in 0 until bmp.height step 2) for (x in 0 until bmp.width step 2) {
            if (isInk(bmp.getPixel(x, y))) {
                minX = minOf(minX, x); maxX = maxOf(maxX, x); minY = minOf(minY, y); maxY = maxOf(maxY, y)
            }
        }
        assertEquals("horizontally centred", bmp.width / 2f, (minX + maxX) / 2f, bmp.width * 0.03f)
        assertEquals("vertically centred", bmp.height / 2f, (minY + maxY) / 2f, bmp.height * 0.03f)
        val ratio = (maxX - minX).toFloat() / (maxY - minY)
        assertEquals("the logo keeps its proportions", LogoPaths.VIEW_WIDTH / LogoPaths.VIEW_HEIGHT, ratio, 0.12f)
    }
}
