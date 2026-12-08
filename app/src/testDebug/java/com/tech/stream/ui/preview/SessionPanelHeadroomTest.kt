package com.tech.stream.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.screens.session.ReplayOptInControl
import com.tech.stream.ui.screens.session.SessionScreenLayout
import com.tech.stream.ui.screens.session.SessionCameraOverlays
import com.tech.stream.ui.theme.StreamTheme
import com.tech.stream.viewmodel.ExerciseSessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val VIEWPORT_HEIGHT_DP = 800f

/**
 * The exercise-session layout on a fixed 360 x 800 dp phone, in every state at font scale 1.0, 1.3
 * and 2.0. Pass conditions:
 *  - Pause and Finish, and their labels, are fully visible (not clipped, inside the viewport);
 *  - the camera area is at least 40% of the viewport;
 *  - saving / error banners are shown over the camera area, not in the panel, and any text that
 *    does not fit there can be scrolled to (it is never cut off with no way to reach it);
 *  - the emergency strip and its Call 911 button are visible.
 * Each case prints a HEADROOM line (read it in the test output) for reporting.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class SessionPanelHeadroomTest(
    private val stateName: String,
    private val fontScale: Float
) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} @ {1}x")
        fun parameters(): List<Array<Any>> =
            SessionPanelFixtures.all.flatMap { (name, _) ->
                listOf(1.0f, 1.3f, 2.0f).map { scale -> arrayOf<Any>(name, scale) }
            }
    }

    @get:Rule
    val rule = createComposeRule()

    private fun SemanticsNodeInteraction.assertFullyVisible(what: String) {
        assertIsDisplayed()
        val clipped = getBoundsInRoot()
        val full = getUnclippedBoundsInRoot()
        assertEquals("$what is clipped at the top", full.top.value, clipped.top.value, 0.5f)
        assertEquals("$what is clipped at the bottom", full.bottom.value, clipped.bottom.value, 0.5f)
        assertTrue("$what runs off the bottom of the viewport", full.bottom.value <= VIEWPORT_HEIGHT_DP + 0.5f)
        assertTrue("$what starts above the viewport", full.top.value >= -0.5f)
    }

    /**
     * One-word labels ("Saving...", "Pause") must stay on one line. When the box is too narrow
     * Compose breaks the word in the middle ("Savin" / "g..."), which in a fixed-height button
     * showed up as a cut-off label.
     */
    private fun SemanticsNodeInteraction.assertOneLine(what: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("$what has no text layout", layouts.isNotEmpty())
        assertEquals("$what is broken across lines", 1, layouts.first().lineCount)
    }

    @Test
    fun layoutHolds() {
        val state = SessionPanelFixtures.all.first { it.first == stateName }.second
        var cameraDp = 0f
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                // StreamTheme matters: without it Material's default type sizes are used and the
                // measurement does not match the real screen.
                StreamTheme { SessionPanelViewportWithReplay(state = state, onCameraAreaMeasured = { cameraDp = it }) }
            }
        }
        rule.waitForIdle()

        rule.onNodeWithTag("session_replay_opt_in").assertExists()
        rule.onNodeWithText("Record this set for your therapist").assertExists()

        val pause = rule.onNodeWithTag("session_pause")
        val finish = rule.onNodeWithTag("session_finish")
        pause.assertFullyVisible("Pause")
        finish.assertFullyVisible("Finish")

        // The labels inside the buttons must not be cut off either ("Saving..." became "Savin").
        val finishLabel = if (state.isPersisting) "Saving..." else "Finish"
        // Labels stay on one line and inside their button ("Saving..." used to become "Savin").
        rule.onNodeWithText("Pause", useUnmergedTree = true).assertOneLine("Pause label")
        rule.onNodeWithText(finishLabel, useUnmergedTree = true).assertOneLine("$finishLabel label")

        // The emergency button is never hidden, at any font size.
        rule.onNodeWithText("Call 911").assertIsDisplayed()

        // Banners live on the camera, above the panel. If their text is taller than the room the
        // camera area leaves, the banner area must be scrollable (not just cut off).
        val cameraBottom = rule.onNodeWithTag("camera_area").getBoundsInRoot().bottom.value
        var bannersScroll = false
        val bannerTexts = listOfNotNull(
            state.error,
            "Saving session...".takeIf { state.isPersisting }
        )
        if (bannerTexts.isNotEmpty()) {
            val container = rule.onNodeWithTag("session_banners")
            container.assertIsDisplayed()
            assertTrue(
                "banner area must sit inside the camera area",
                container.getBoundsInRoot().bottom.value <= cameraBottom + 0.5f
            )
            bannerTexts.forEach { text ->
                val node = rule.onNodeWithText(text, useUnmergedTree = true)
                node.assertIsDisplayed()
                val clipped = node.getBoundsInRoot()
                val full = node.getUnclippedBoundsInRoot()
                assertEquals("start of \"$text\" is cut off", full.top.value, clipped.top.value, 0.5f)
                if (kotlin.math.abs(full.bottom.value - clipped.bottom.value) > 0.5f) {
                    container.assert(hasScrollAction())
                    bannersScroll = true
                }
            }
            // The fade at the bottom edge says "there is more": it shows exactly when the list scrolls.
            val fade = rule.onNodeWithTag("session_banners_fade")
            if (bannersScroll) fade.assertExists() else fade.assertDoesNotExist()
        }

        // Both languages up to (not including) 2.0x; from 2.0x the sentence is shown once (English on
        // this English phone).
        val englishLine = rule.onNodeWithText("Stop if you feel pain or dizziness.")
        val filipinoLine = rule.onNodeWithText("Huminto kung may nararamdamang pananakit o pagkahilo.")
        englishLine.assertIsDisplayed()
        rule.onNodeWithText("Call 911", useUnmergedTree = true).assertOneLine("Call 911 label")
        // The emergency button must be fully on screen, not partly scrolled out of the panel.
        rule.onNodeWithText("Call 911").assertFullyVisible("Call 911 button")
        if (fontScale >= 2.0f) filipinoLine.assertDoesNotExist() else filipinoLine.assertIsDisplayed()

        // Pass condition (since B6): the main figure, the rep counter, is visible without scrolling.
        val mainFigure = if (state.isTrackingSupported) "${state.repsCompleted} / ${state.targetReps} reps"
        else "Target: ${state.targetSets} sets \u00d7 ${state.targetReps} reps"
        val figureVisible = try {
            rule.onNodeWithText(mainFigure).assertFullyVisible("Main figure")
            true
        } catch (e: AssertionError) {
            false
        }
        val pauseBounds = pause.getUnclippedBoundsInRoot()
        val finishBounds = finish.getUnclippedBoundsInRoot()
        println(
            "HEADROOM state=$stateName fontScale=$fontScale cameraDp=${"%.1f".format(cameraDp)} " +
                "cameraPct=${"%.0f".format(cameraDp / VIEWPORT_HEIGHT_DP * 100)} " +
                "panelDp=${"%.1f".format(VIEWPORT_HEIGHT_DP - cameraDp)} " +
                "buttonsBottomDp=${"%.1f".format(maxOf(pauseBounds.bottom.value, finishBounds.bottom.value))} " +
                "bannersNeedScroll=$bannersScroll mainFigureVisibleWithoutScroll=$figureVisible " +
                "mainFigure=${rule.onNodeWithText(mainFigure).getUnclippedBoundsInRoot().let { "${it.top.value.toInt()}-${it.bottom.value.toInt()}" }} " +
                "call911=${rule.onNodeWithText("Call 911").getUnclippedBoundsInRoot().let { "${it.top.value.toInt()}-${it.bottom.value.toInt()}" }} " +
                "pause=${pauseBounds.top.value.toInt()}-${pauseBounds.bottom.value.toInt()}"
        )

        assertTrue("the rep counter (\"$mainFigure\") must be visible without scrolling", figureVisible)

        // Over the camera: the info card and the form pill never cover more than half the camera area.
        val cameraHeightDp = rule.onNodeWithTag("camera_area").getBoundsInRoot().height.value
        val info = rule.onNodeWithTag("session_info_card").getBoundsInRoot()
        val pillHeight = if (state.isCorrectForm) 0f else rule.onNodeWithTag("form_pill").getBoundsInRoot().height.value
        assertTrue(
            "info card + pill cover ${info.height.value + pillHeight}dp of a ${cameraHeightDp}dp camera area",
            info.height.value + pillHeight <= cameraHeightDp * 0.5f + 0.5f
        )
        if (!state.isCorrectForm && state.isTrackingSupported) {
            rule.onNodeWithTag("form_pill").assertIsDisplayed()
            // Pass condition: the pill shows all of its text, never ending in "..." (checked per sentence in PillFitTest)
            val pillText = rule.onNodeWithText("Adjust: elbow to your side", useUnmergedTree = true)
            pillText.assertIsDisplayed()
            val layouts = mutableListOf<TextLayoutResult>()
            pillText.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val layout = layouts.first()
            assertTrue(
                "the pill text is cut off",
                !layout.didOverflowHeight && (0 until layout.lineCount).none { layout.isLineEllipsized(it) }
            )
        }
        // From 1.3x the card starts collapsed to its one row.
        if (fontScale >= 1.3f) {
            rule.onNodeWithTag("session_info_toggle").assertIsDisplayed()
            rule.onNodeWithText("About this exercise").assertIsDisplayed()
        } else {
            rule.onNodeWithTag("session_info_toggle").assertDoesNotExist()
        }

        assertTrue(
            "camera area must stay at least 40% of the viewport but is ${cameraDp}dp",
            cameraDp >= VIEWPORT_HEIGHT_DP * 0.4f - 0.5f
        )

        // The row may need scrolling at large text sizes, but its switch must remain reachable.
        rule.onNodeWithTag("session_replay_opt_in")
            .performScrollTo()
            .assertFullyVisible("Replay opt-in switch")
    }
}

/** Measures the real opt-in row inside the same session layout used by the app. */
@Composable
private fun SessionPanelViewportWithReplay(
    state: ExerciseSessionUiState,
    onCameraAreaMeasured: (Float) -> Unit
) {
    val density = LocalDensity.current.density
    Box(Modifier.size(width = 360.dp, height = 800.dp)) {
        SessionScreenLayout(
            uiState = state,
            onTogglePause = {},
            onFinish = {},
            replayControl = { ReplayOptInControl(state, {}) }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("camera_area")
                    .onSizeChanged { onCameraAreaMeasured(it.height / density) }
            )
            SessionCameraOverlays(
                uiState = state,
                cameraError = null,
                cameraHeight = maxHeight,
                onBack = {},
                onRetryCalibration = {},
                onUseStandardThresholds = {}
            )
        }
    }
}
