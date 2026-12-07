package com.tech.stream.ui.loader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The startup splash as the app uses it: real progress in, one hand-over out. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class StartupLoaderScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private var done = 0
    private var progress by mutableIntStateOf(0)
    private var restoring by mutableStateOf(true)
    private var failed by mutableStateOf(false)

    private fun show() {
        rule.mainClock.autoAdvance = false // the loader runs a frame loop, so drive the clock by hand
        rule.setContent {
            StreamTheme {
                StartupLoaderScreen(progress = progress, restoring = restoring, failed = failed, onDone = { done++ })
            }
        }
    }

    private fun advance(ms: Long) {
        var t = 0L
        while (t < ms) {
            rule.mainClock.advanceTimeBy(16)
            t += 16
        }
    }

    @Test
    fun handsOverOnlyAfterTheRestoreEndsAndTheCompletionHasPlayed() {
        show()
        progress = 30
        advance(3_000)
        progress = 85
        advance(3_000)
        assertEquals("not while the restore is still running", 0, done)

        progress = 100
        restoring = false
        advance(400)
        assertEquals("the completion animation is still playing", 0, done)
        advance(8_000)
        assertEquals("handed over exactly once", 1, done)
        advance(10_000)
        assertEquals(1, done)
    }

    @Test
    fun neverCompletesWhileTheRestoreIsStillRunningEvenAtNinetyNine() {
        show()
        progress = 99
        advance(30_000)
        assertEquals(0, done)
    }

    @Test
    fun anInstantRestoreStillPlaysTheCompletionBeforeHandingOver() {
        show()
        progress = 100
        restoring = false
        advance(200)
        assertEquals(0, done)
        advance(8_000)
        assertEquals(1, done)
    }

    @Test
    fun aFailedRestoreShowsTheErrorStateThenCarriesOn() {
        show()
        progress = 30
        advance(1_000)
        failed = true
        restoring = false
        advance(1_400)
        assertEquals("the error state is held on screen first", 0, done)
        advance(600)
        assertEquals(1, done)
        advance(10_000)
        assertEquals(1, done)
    }

    @Test
    fun theSplashIsAnnouncedAsLoading() {
        show()
        rule.onNodeWithContentDescription("Loading…").assertExists()
        val region = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).fetchSemanticsNodes()
        assertTrue(region.isNotEmpty())
        assertEquals(LiveRegionMode.Polite, region.first().config[SemanticsProperties.LiveRegion])
    }
}
