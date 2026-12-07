package com.tech.stream.ui.loader

import com.tech.stream.ui.loader.LogoLoaderEngine.Phase
import com.tech.stream.ui.loader.LogoLoaderEngine.Status
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The loader motion rules, with a fake clock. Mirrors the checks run on the web portal loader. */
class LogoLoaderEngineTest {

    private var now = 1_000.0
    private var completions = 0

    private fun engine(speed: Float = 1f, reduced: Boolean = false) =
        LogoLoaderEngine(speedScale = speed, random = Random(7), reducedMotion = reduced).also {
            it.onComplete = { completions++ }
            it.advance(now)
        }

    /** Advance [ms] of fake time in 16 ms frames, calling [each] after every frame. */
    private fun LogoLoaderEngine.run(ms: Int, each: (LogoLoaderEngine) -> Unit = {}) {
        var t = 0
        while (t < ms) {
            now += 16.0
            advance(now)
            each(this)
            t += 16
        }
    }

    @Test
    fun visibleProgressGlidesUpwardsAndNeverPassesTheRealValue() {
        val e = engine()
        var prev = 0f
        for ((value, hold) in listOf(20f to 600, 47f to 900, 71f to 1200, 93f to 1500)) {
            e.setProgress(value)
            e.run(hold) {
                val s = it.state()
                assertTrue("never backwards", s.visual >= prev)
                assertTrue("never ahead of the real value", s.visual <= s.target + 1e-4f)
                prev = s.visual
            }
        }
        e.run(20_000)
        assertEquals(93f, e.state().visual, 0.01f)
    }

    @Test
    fun aLowerRealValueNeverMovesTheAnimationBack() {
        val e = engine()
        e.setProgress(40f)
        e.run(3000)
        e.setProgress(10f)
        e.run(500)
        assertEquals(40f, e.state().target, 0f)
        assertEquals(40f, e.state().visual, 0.01f)
    }

    @Test
    fun nothingCompletesBeforeTheRealValueIsOneHundred() {
        val e = engine()
        e.setProgress(99f)
        e.run(30_000)
        assertEquals(0, completions)
        assertEquals(Phase.Loading, e.state().phase)
        assertEquals(99f, e.state().visual, 0.01f)
    }

    @Test
    fun completionPlaysExactlyOnceAndRepeatedHundredsDoNotReplayIt() {
        val e = engine()
        e.setProgress(100f)
        e.run(12_000)
        assertEquals(1, completions)
        assertEquals(Phase.Complete, e.state().phase)
        e.setProgress(100f)
        e.setStatus(Status.Complete)
        e.run(5_000)
        assertEquals(1, completions)
    }

    @Test
    fun completionLastsTheApprovedAnticipationPlusNineHundredMs() {
        val e = engine(speed = 4f)
        e.setProgress(100f)
        var reachedAt = -1.0
        var doneAt = -1.0
        e.onComplete = { doneAt = now }
        e.run(12_000) { if (reachedAt < 0 && it.state().visual >= 100f) reachedAt = now }
        assertTrue(reachedAt > 0 && doneAt > 0)
        // 140 ms pause + 760 ms animation, to within a frame or two
        assertEquals(900.0, doneAt - reachedAt, 40.0)
    }

    @Test
    fun theCompletionScalesUpAboutSevenPercentAndSettlesBack() {
        val e = engine(speed = 4f)
        e.setProgress(100f)
        var maxScale = 1f
        var maxBrightness = 1f
        e.run(12_000) {
            maxScale = maxOf(maxScale, it.logoScale)
            maxBrightness = maxOf(maxBrightness, it.logoBrightness)
        }
        assertEquals(1.07f, maxScale, 0.01f)
        assertTrue(maxBrightness > 1.2f)
        assertEquals(1f, e.logoScale, 0.001f)
    }

    @Test
    fun errorBlocksCompletionAndLoadingRecoversIt() {
        val e = engine()
        e.setProgress(50f)
        e.run(4000)
        e.setStatus(Status.Error)
        e.setProgress(100f)
        e.run(3000)
        assertEquals(Phase.Error, e.state().phase)
        assertEquals(0, completions)
        assertTrue("the glide slows in error", e.state().visual < 70f)
        e.setStatus(Status.Loading)
        e.run(12_000)
        assertEquals(1, completions)
    }

    @Test
    fun errorIsIgnoredOnceCompletionHasFinished() {
        val e = engine(speed = 4f)
        e.setProgress(100f)
        e.run(12_000)
        e.setStatus(Status.Error)
        assertEquals(Phase.Complete, e.state().phase)
    }

    @Test
    fun resetStartsANewCycleAtZeroAndRearmsCompletion() {
        val e = engine()
        e.setProgress(100f)
        e.run(12_000)
        assertEquals(1, completions)
        e.resetLoader()
        assertEquals(0f, e.state().target, 0f)
        assertEquals(0f, e.state().visual, 0f)
        assertEquals(Phase.Loading, e.state().phase)
        e.run(200)
        assertTrue("every node dormant again", e.nodes.all { it.opacity == 0f })
        e.setProgress(100f)
        e.run(12_000)
        assertEquals(2, completions)
    }

    @Test
    fun immediateProgressBelowTheCurrentOneResetsFirst() {
        val e = engine()
        e.setProgress(60f, immediate = true)
        e.run(100)
        assertEquals(60f, e.state().visual, 0f)
        e.setProgress(30f, immediate = true)
        e.run(100)
        assertEquals(30f, e.state().visual, 0f)
        assertEquals("a late node is dormant again", 0f, e.nodes[6].opacity, 0f)
    }

    @Test
    fun idleMotionNeverChangesTheVisibleProgress() {
        val e = engine()
        e.setProgress(50f)
        e.run(6000)
        val before = e.state().visual
        assertTrue(e.state().idle)
        var pulses = 0
        e.run(20_000) { if (it.nodes.any { n -> n.scale > 1.001f } || it.lines.any { l -> l.headOpacity > 0f }) pulses++ }
        assertEquals(before, e.state().visual, 0f)
        assertEquals(0, completions)
        assertTrue("the logo is not frozen while it waits", pulses > 0)
    }

    @Test
    fun reducedMotionHasNoTravellingSignalsNoScalingAndStillCompletesOnce() {
        val e = engine(reduced = true)
        e.setProgress(100f)
        var maxScale = 1f
        var maxPop = 1f
        var anyHead = false
        e.run(12_000) {
            maxScale = maxOf(maxScale, it.logoScale)
            it.nodes.forEach { n -> maxPop = maxOf(maxPop, n.scale) }
            if (it.lines.any { l -> l.headOpacity > 0f } || it.pulseOpacity > 0f || it.energyOpacity > 0f) anyHead = true
        }
        assertEquals(1f, maxScale, 0f)
        assertEquals(1f, maxPop, 0f)
        assertFalse(anyHead)
        assertEquals(1, completions)
    }

    @Test
    fun nodesActivateAlongTheNetworkNotLeftToRight() {
        fun active(at: Float): List<Int> {
            val e = engine()
            e.setProgress(at, immediate = true)
            e.run(100)
            return e.nodes.indices.filter { e.nodes[it].opacity > 0.5f }.map { it + 1 }
        }
        assertEquals(emptyList<Int>(), active(9f))
        assertEquals(listOf(2), active(12f)) // the seed first
        assertEquals(listOf(2, 3), active(15.5f)) // then its neighbour along line 4
        assertEquals(listOf(2, 3, 4), active(17f))
        assertFalse("the centre node comes last", 7 in active(50f))
        assertEquals((1..12).toList(), active(56f))
    }

    @Test
    fun heartbeatRevealsLeftToRightAlongTheOriginalPathAndTheBrainFollows() {
        val e = engine()
        e.setProgress(70f, immediate = true)
        e.run(100)
        assertEquals(0f, e.heartbeatDrawn, 0f)
        var prevDrawn = 0f
        var prevX = e.pulseX
        for (p in listOf(75f, 80f, 85f)) {
            e.setProgress(p, immediate = true)
            e.run(100)
            assertTrue(e.heartbeatDrawn >= prevDrawn)
            prevDrawn = e.heartbeatDrawn
            assertTrue("the pulse travels to the right while the path is revealed", e.pulseX >= prevX - 0.001f)
            prevX = e.pulseX
        }
        assertEquals("a quarter of the way through the 70-90 range", 0.75f, prevDrawn, 0.01f)
        e.setProgress(90f, immediate = true)
        e.run(100)
        assertEquals("fully revealed at 90", 1f, e.heartbeatDrawn, 0.001f)
        e.setProgress(99f, immediate = true)
        e.run(100)
        assertEquals(1f, e.brainActiveOpacity, 0.05f)
    }

    @Test
    fun energyColourGoesBlueToCyanToTeal() {
        assertEquals(LogoLoaderEngine.BLUE, LogoLoaderEngine.energyColorAt(0f))
        assertEquals(LogoLoaderEngine.CYAN, LogoLoaderEngine.energyColorAt(0.5f))
        assertEquals(LogoLoaderEngine.TEAL, LogoLoaderEngine.energyColorAt(1f))
    }

    @Test
    fun speedScaleOnlyChangesHowFastTheGlideCatchesUp() {
        fun framesToReach(speed: Float): Int {
            val e = engine(speed)
            e.setProgress(100f)
            var n = 0
            while (e.state().visual < 100f && n < 100_000) {
                now += 16.0
                e.advance(now)
                n++
            }
            return n
        }
        val slow = framesToReach(1f)
        val fast = framesToReach(1.8f)
        assertTrue("1.8x is faster", fast < slow)
        assertEquals(slow / 1.8, fast.toDouble(), slow * 0.05)
    }
}
