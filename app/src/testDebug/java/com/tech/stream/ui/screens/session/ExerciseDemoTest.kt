package com.tech.stream.ui.screens.session

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.preview.ExerciseFixtures
import com.tech.stream.ui.preview.SessionPanelFixtures
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The exercise demo: the details card (with and without a demo address) and the demo beside the rep
 * counter in the session's control panel. The address used here does not exist, so these tests check
 * the screens and the controls, never the picture itself (no network, no animation is judged).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class ExerciseDemoTest {

    private val demoUrl = "https://demo.invalid/exercise-demos/elbow-flexion.gif"

    private fun run(content: @Composable () -> Unit, block: AndroidComposeUiTest<ComponentActivity>.() -> Unit) {
        runAndroidComposeUiTest<ComponentActivity> {
            setContent { StreamTheme { Box(Modifier.width(360.dp).height(800.dp)) { content() } } }
            waitForIdle()
            block()
        }
    }

    // ------------------------------------------------------------------ details screen

    @Test
    fun detailWithoutADemoAddressSaysComingSoonAndShowsNoImageOrButton() = run({
        ExerciseDetailContent(ExerciseFixtures.wristSparse, onNavigateBack = {}, onStartSession = {})
    }) {
        onNodeWithText("Demo coming soon").performScrollTo().assertIsDisplayed()
        onAllNodesWithTag("detail_demo").assertCountEquals(0)
        onAllNodesWithTag("detail_demo_toggle").assertCountEquals(0)
    }

    @Test
    fun aBlankDemoAddressIsTheSameAsNone() = run({
        ExerciseDetailContent(ExerciseFixtures.wristSparse.copy(demoUrl = "   "), onNavigateBack = {}, onStartSession = {})
    }) {
        onNodeWithText("Demo coming soon").performScrollTo().assertIsDisplayed()
        onAllNodesWithTag("detail_demo").assertCountEquals(0)
    }

    @Test
    fun detailWithADemoShowsItBeforeStartAndThePauseButtonSwitchesToPlay() = run({
        ExerciseDetailContent(ExerciseFixtures.shoulder.copy(demoUrl = demoUrl), onNavigateBack = {}, onStartSession = {})
    }) {
        onNodeWithTag("detail_demo").performScrollTo().assertIsDisplayed()
        onAllNodesWithTag("detail_demo_placeholder").assertCountEquals(0)
        onNodeWithText("Pause demo").performScrollTo().performClick()
        onNodeWithText("Play demo").assertIsDisplayed()
        onNodeWithText("Start session").assertIsDisplayed()
    }

    // ------------------------------------------------------------------ description

    @Test
    fun theScreenReaderLineNamesTheElbowMovementForElbowFlexionAndIsGenericOtherwise() {
        var elbow = ""
        var other = ""
        run({
            elbow = exerciseDemoDescription("Elbow Flexion")
            other = exerciseDemoDescription("Wrist Bend")
            Text("$elbow|$other")
        }) {}
        assertTrue(elbow, elbow == "Demo: bend your elbow, then lower it")
        assertTrue(other, other == "Demo: Wrist Bend")
    }

    // ------------------------------------------------------------------ session panel

    @Test
    fun sessionPanelWithoutADemoHasNoDemoControlsAndKeepsTheCounter() = run({
        SessionControlPanel(uiState = SessionPanelFixtures.normal, onTogglePause = {}, onFinish = {})
    }) {
        listOf("session_demo", "session_demo_show", "session_demo_toggle", "session_demo_hide").forEach {
            onAllNodesWithTag(it).assertCountEquals(0)
        }
        onNodeWithTag("session_rep_counter").assertIsDisplayed()
        onNodeWithTag("session_pause").assertIsDisplayed()
        onNodeWithTag("session_finish").assertIsDisplayed()
    }

    @Test
    fun sessionDemoCanBeHiddenShownAndPausedWithoutTouchingTheSessionButtons() = run({
        SessionControlPanel(uiState = SessionPanelFixtures.normal.copy(demoUrl = demoUrl), onTogglePause = {}, onFinish = {})
    }) {
        onNodeWithTag("session_demo").assertIsDisplayed()
        onNodeWithTag("session_rep_counter").assertIsDisplayed()
        onNodeWithTag("session_pause").assertIsDisplayed()
        onNodeWithTag("session_finish").assertIsDisplayed()

        onNodeWithContentDescription("Pause demo").performClick()
        onNodeWithContentDescription("Play demo").assertIsDisplayed()

        onNodeWithContentDescription("Hide demo").performClick()
        onAllNodesWithTag("session_demo").assertCountEquals(0)
        onNodeWithContentDescription("Show demo").assertIsDisplayed()
        onNodeWithTag("session_rep_counter").assertIsDisplayed()

        onNodeWithContentDescription("Show demo").performClick()
        onNodeWithTag("session_demo").assertIsDisplayed()
    }

    // ------------------------------------------------------------------ source rules

    @Test
    fun theDemoControlsAreAtLeast48dpAndTheDemoNeverSitsOverTheCamera() {
        val ui = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
            .map(::File).first { it.isDirectory }
        val media = File(ui, "components/ExerciseDemoMedia.kt").readText()
        val size = Regex("""DEMO_BUTTON_SIZE\s*=\s*(\d+)\.dp""").find(media)!!.groupValues[1].toInt()
        assertTrue("demo buttons are $size dp", size >= 48)
        // The camera overlays file must not mention the demo: it lives in the control panel only.
        val overlays = File(ui, "screens/session/SessionCameraOverlays.kt").readText()
        assertFalse(overlays.contains("Demo", ignoreCase = true))
    }
}
