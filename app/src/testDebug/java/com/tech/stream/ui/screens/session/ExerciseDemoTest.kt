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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.tech.stream.ui.preview.SessionPanelViewport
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
 * The exercise demo: the details card (with and without a demo address), the demo under the rep counter
 * in the session's control panel, and the demo in the get-ready card. The address used here does not exist, so these tests check
 * the screens and the controls, never the picture itself (no network, no animation is judged).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class ExerciseDemoTest {

    private val demoUrl = "https://demo.invalid/exercise-demos/elbow-flexion.gif"

    private fun run(
        content: @Composable () -> Unit,
        width: androidx.compose.ui.unit.Dp = 360.dp,
        height: androidx.compose.ui.unit.Dp = 800.dp,
        block: AndroidComposeUiTest<ComponentActivity>.() -> Unit
    ) {
        runAndroidComposeUiTest<ComponentActivity> {
            setContent { StreamTheme { Box(Modifier.width(width).height(height)) { content() } } }
            waitForIdle()
            block()
        }
    }

    // ------------------------------------------------------------------ details screen

    @Test
    fun detailWithoutADemoAddressSaysComingSoonAndShowsNoImageOrButton() = run({
        ExerciseDetailContent(ExerciseFixtures.wristSparse, onNavigateBack = {}, onStartSession = { _, _, _ -> })
    }) {
        onNodeWithText("Demo coming soon").performScrollTo().assertIsDisplayed()
        onAllNodesWithTag("detail_demo").assertCountEquals(0)
        onAllNodesWithTag("detail_demo_toggle").assertCountEquals(0)
    }

    @Test
    fun aBlankDemoAddressIsTheSameAsNone() = run({
        ExerciseDetailContent(ExerciseFixtures.wristSparse.copy(demoUrl = "   "), onNavigateBack = {}, onStartSession = { _, _, _ -> })
    }) {
        onNodeWithText("Demo coming soon").performScrollTo().assertIsDisplayed()
        onAllNodesWithTag("detail_demo").assertCountEquals(0)
    }

    @Test
    fun detailWithADemoShowsItBeforeStartAndThePauseButtonSwitchesToPlay() = run({
        ExerciseDetailContent(ExerciseFixtures.shoulder.copy(demoUrl = demoUrl), onNavigateBack = {}, onStartSession = { _, _, _ -> })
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

    // ------------------------------------------------------------------ session panel (reps phase)

    private val repsWithDemo get() = SessionPanelFixtures.normal.copy(demoUrl = demoUrl)
    private val getReadyWithDemo get() = SessionPanelFixtures.calibrating.copy(demoUrl = demoUrl)

    @Test
    fun sessionPanelWithoutADemoHasNoDemoControlsAndKeepsTheCounter() = run({
        SessionControlPanel(uiState = SessionPanelFixtures.normal, onTogglePause = {}, onFinish = {})
    }) {
        listOf("session_demo", "session_demo_toggle").forEach { onAllNodesWithTag(it).assertCountEquals(0) }
        onAllNodesWithText("Hide demo").assertCountEquals(0)
        onAllNodesWithText("Show demo").assertCountEquals(0)
        onNodeWithTag("session_rep_counter").assertIsDisplayed()
        onNodeWithTag("session_pause").assertIsDisplayed()
        onNodeWithTag("session_finish").assertIsDisplayed()
    }

    @Test
    fun theRepsPhaseDemoStartsHiddenWithALabelledShowButtonBesideTheCounter() = run({
        SessionControlPanel(uiState = repsWithDemo, onTogglePause = {}, onFinish = {})
    }) {
        onAllNodesWithTag("session_demo").assertCountEquals(0)
        // No icon-only demo controls, no demo pause: the one control is the labelled button.
        onAllNodesWithContentDescription("Pause demo").assertCountEquals(0)
        onAllNodesWithContentDescription("Play demo").assertCountEquals(0)
        val counter = onNodeWithTag("session_rep_counter").assertIsDisplayed().getBoundsInRoot()
        val show = onNodeWithText("Show demo").assertIsDisplayed().assertHasClickAction()
        assertTrue("Show demo is ${show.getBoundsInRoot().height} tall", show.getBoundsInRoot().height >= 48.dp)
        assertTrue("Show demo is beside the counter", show.getBoundsInRoot().left >= counter.right)
        val pause = onNodeWithTag("session_pause").getBoundsInRoot()
        assertTrue("Show demo is too close to Pause", pause.top - show.getBoundsInRoot().bottom >= 8.dp)
        onNodeWithTag("session_finish").assertIsDisplayed()
    }

    @Test
    fun showingTheRepsDemoPutsItUnderTheCounterAndHidingTakesItAwayAgain() = run({
        SessionControlPanel(uiState = repsWithDemo, onTogglePause = {}, onFinish = {})
    }) {
        onNodeWithText("Show demo").performClick()
        val counter = onNodeWithTag("session_rep_counter").getBoundsInRoot()
        val demo = onNodeWithTag("session_demo").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("the demo is under the counter", demo.top >= counter.bottom)
        assertTrue("the reps demo is a reminder, at most 128 dp: ${demo.width}", demo.width.value <= 128.5f)
        onNodeWithText("Hide demo").assertIsDisplayed()
        onNodeWithTag("session_pause").assertIsDisplayed()
        onNodeWithTag("session_finish").assertIsDisplayed()
        onNodeWithTag("session_rep_counter").assertIsDisplayed()

        onNodeWithText("Hide demo").performClick()
        onAllNodesWithTag("session_demo").assertCountEquals(0)
        onNodeWithText("Show demo").assertIsDisplayed()
    }

    @Test
    fun theCameraAreaDoesNotChangeWhenTheRepsStart() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            val heights = listOf(getReadyWithDemo, repsWithDemo).map { state ->
                var cameraDp = 0f
                runAndroidComposeUiTest<ComponentActivity> {
                    setContent {
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, scale)
                        ) { StreamTheme { SessionPanelViewport(state, onCameraAreaMeasured = { cameraDp = it }) } }
                    }
                    waitForIdle()
                }
                cameraDp
            }
            println("DEMOSIZE camera get-ready=${heights[0]} reps=${heights[1]} @${scale}x")
            assertTrue("camera changes from ${heights[0]} to ${heights[1]} dp at ${scale}x", kotlin.math.abs(heights[0] - heights[1]) < 0.5f)
        }
    }

    // ------------------------------------------------------------------ get-ready card

    /** The real layout on a 412 x 915 dp phone (the camera area is whatever the panel leaves). */
    @Composable
    private fun TallPhone(state: com.tech.stream.viewmodel.ExerciseSessionUiState, demoState: SessionDemoState = rememberSessionDemoState()) {
        SessionScreenLayout(uiState = state, demoState = demoState, onTogglePause = {}, onFinish = {}) {
            Box(Modifier.fillMaxSize().testTag("camera_area"))
            SessionCameraOverlays(
                uiState = state, cameraError = null, cameraHeight = maxHeight, onBack = {},
                onRetryCalibration = {}, onUseStandardThresholds = {}, demoState = demoState
            )
        }
    }


    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun theGetReadyCardPutsTheDemoOnTheLeftAndTheInstructionOnTheRight() = run({
        TallPhone(getReadyWithDemo)
    }, width = 412.dp, height = 915.dp) {
        onNodeWithTag("calibration_frame_hint").assertIsDisplayed()
        onNodeWithText("Watch, then copy").assertIsDisplayed()
        val demo = onNodeWithTag("calibration_demo").assertIsDisplayed().getUnclippedBoundsInRoot()
        val instruction = onNodeWithText("Get into your starting position").getUnclippedBoundsInRoot()
        println("DEMOSIZE getReady412x915(left/right) ${demo.width.value.toInt()} x ${demo.height.value.toInt()}")
        assertTrue("the demo ($demo) is left of the instruction ($instruction)", demo.right <= instruction.left)
        val hide = onNodeWithText("Hide demo").assertIsDisplayed().assertHasClickAction()
        assertTrue("Hide demo is ${hide.getBoundsInRoot().height} tall", hide.getBoundsInRoot().height >= 48.dp)
        // Under the picture, inside the same column, and the panel does not draw the demo a second time.
        assertTrue("Hide demo is under the demo", hide.getBoundsInRoot().top >= demo.bottom)
        onAllNodesWithTag("session_demo").assertCountEquals(0)
        onNodeWithTag("session_pause").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun theInfoCardStaysWithTheArmAndTheTherapistNoteAndTheCardNeverOverlapsIt() = run({
        TallPhone(
            getReadyWithDemo.copy(
                assignedArm = com.tech.stream.ml.RepCounter.ArmSide.LEFT,
                therapistInstructions = "Keep your elbow at your side."
            )
        )
    }, width = 412.dp, height = 915.dp) {
        onNodeWithTag("session_info_card").assertIsDisplayed()
        onNodeWithText("Keep your elbow at your side.", substring = true).assertExists()
        onNodeWithText("Arm to use: Left arm", substring = true).assertExists()
        val card = onNodeWithTag("calibration_card").getUnclippedBoundsInRoot()
        val info = onNodeWithTag("session_info_card").getUnclippedBoundsInRoot()
        assertTrue("the get-ready card ($card) runs into the info card ($info)", card.bottom <= info.top + 0.5.dp)
    }

    @Test
    fun onA360x800PhoneTheGetReadyCardHasNoRoomForTheDemoSoItStartsHiddenAndNeverOverlapsTheInfoCard() = run({
        SessionPanelViewport(
            getReadyWithDemo.copy(
                assignedArm = com.tech.stream.ml.RepCounter.ArmSide.LEFT,
                therapistInstructions = "Keep your elbow at your side."
            )
        )
    }) {
        onAllNodesWithTag("calibration_demo").assertCountEquals(0)
        onNodeWithText("Get into your starting position").assertIsDisplayed()
        onNodeWithTag("calibration_frame_hint").assertIsDisplayed()
        onNodeWithTag("session_info_card").assertIsDisplayed()
        // The card keeps to the room above the info card, so the button may need a scroll of the card here.
        onNodeWithText("Show demo").performScrollTo().assertIsDisplayed()
        val countdown = onNodeWithText("3").getUnclippedBoundsInRoot()
        val cardBounds = onNodeWithTag("calibration_card").getUnclippedBoundsInRoot()
        println("DEMOSIZE getReady360x800 hidden: card=${cardBounds.height.value.toInt()}dp countdown=${countdown.top.value.toInt()}-${countdown.bottom.value.toInt()} cardBottom=${cardBounds.bottom.value.toInt()}")
        val card = onNodeWithTag("calibration_card").getUnclippedBoundsInRoot()
        val info = onNodeWithTag("session_info_card").getUnclippedBoundsInRoot()
        assertTrue("the get-ready card ($card) runs into the info card ($info)", card.bottom <= info.top + 0.5.dp)
        // Tapping Show demo is respected even though it will need scrolling.
        onNodeWithText("Show demo").performClick()
        waitForIdle()
        onNodeWithTag("calibration_demo").assertExists()
    }

    @Test
    fun withoutADemoGetReadyKeepsItsInfoCard() = run({
        SessionPanelViewport(SessionPanelFixtures.calibrating)
    }) {
        onNodeWithTag("session_info_card").assertIsDisplayed()
    }

    @Test
    fun getReadyWithoutADemoHasNoCaptionAndNoDemo() = run({
        SessionPanelViewport(SessionPanelFixtures.calibrating)
    }) {
        onNodeWithText("Get into your starting position").assertIsDisplayed()
        onAllNodesWithText("Watch, then copy").assertCountEquals(0)
        onAllNodesWithTag("calibration_demo").assertCountEquals(0)
        onAllNodesWithText("Hide demo").assertCountEquals(0)
    }

    @Test
    fun theCaptionAndTheDemoOnlyShowWhileGettingReady() = run({
        SessionPanelViewport(repsWithDemo)
    }) {
        onAllNodesWithText("Watch, then copy").assertCountEquals(0)
        onAllNodesWithTag("calibration_demo").assertCountEquals(0)
        onAllNodesWithTag("session_demo").assertCountEquals(0)
        onNodeWithText("Show demo").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun theGetReadyDemoAndTheRepsDemoAreSeparateChoices() {
        var state by mutableStateOf(getReadyWithDemo)
        run({ TallPhone(state) }, width = 412.dp, height = 915.dp) {
            onNodeWithTag("calibration_demo").assertIsDisplayed()
            onNodeWithText("Hide demo").performClick()
            onAllNodesWithTag("calibration_demo").assertCountEquals(0)
            onNodeWithText("Show demo").assertIsDisplayed()

            // the reps start: the panel's demo has its own state (hidden), the card is gone
            state = repsWithDemo
            waitForIdle()
            onAllNodesWithTag("session_demo").assertCountEquals(0)
            onNodeWithText("Show demo").performClick()
            onNodeWithTag("session_demo").assertIsDisplayed()
            onNodeWithTag("session_rep_counter").assertIsDisplayed()
        }
    }

    // ------------------------------------------------------------------ the session's own Pause drives the demo

    @Test
    fun theDemoPlaysWhileTheSessionRunsAndStopsWhileItIsPaused() {
        var running = false
        var paused = true
        run({
            running = sessionDemoPlaying(sessionPaused = false)
            paused = sessionDemoPlaying(sessionPaused = true)
            Text("$running $paused")
        }) {}
        assertTrue("plays while the session runs", running)
        assertFalse("stops while the session is paused", paused)
    }

    @Test
    fun withAnimationsOffTheSessionDemoStaysAStillFrame() {
        var playing = true
        runAndroidComposeUiTest<ComponentActivity> {
            android.provider.Settings.Global.putFloat(
                activity!!.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f
            )
            setContent { StreamTheme { playing = sessionDemoPlaying(sessionPaused = false); Text("x") } }
            waitForIdle()
        }
        assertFalse("reduced motion: no autoplay", playing)
    }

    // ------------------------------------------------------------------ layout at every text size

    @Test
    fun withADemoPauseAndFinishAndTheCounterStayInViewAndTheDemoNeverSitsBelowTheFold() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            listOf("reps" to repsWithDemo, "getReady" to getReadyWithDemo).forEach { (name, state) ->
                var cameraDp = 0f
                runAndroidComposeUiTest<ComponentActivity> {
                    setContent {
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, scale)
                        ) { StreamTheme { SessionPanelViewport(state, onCameraAreaMeasured = { cameraDp = it }) } }
                    }
                    waitForIdle()
                    listOf("session_pause", "session_finish").forEach { tag ->
                        val full = onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
                        val clipped = onNodeWithTag(tag).getBoundsInRoot()
                        assertTrue("$name @${scale}x $tag clipped", kotlin.math.abs(full.bottom.value - clipped.bottom.value) < 0.5f)
                        assertTrue("$name @${scale}x $tag off screen", full.bottom.value <= 800.5f)
                    }
                    onNodeWithTag("session_rep_counter").assertIsDisplayed()
                    onNodeWithText("Call 911").assertIsDisplayed()
                    assertTrue("$name @${scale}x camera ${cameraDp}dp", cameraDp >= 800f * 0.4f - 0.5f)
                    val tag = if (name == "reps") "session_demo" else "calibration_demo"
                    if (name == "reps") {
                        // The panel keeps its get-ready height, which has no spare room: the demo starts hidden.
                        onAllNodesWithTag(tag).assertCountEquals(0)
                        val onScreen = runCatching { onNodeWithText("Show demo").assertIsDisplayed() }.isSuccess
                        onNodeWithText("Show demo").performScrollTo().assertIsDisplayed()
                        println("DEMOSIZE reps @${scale}x hidden, Show demo on screen without scrolling=$onScreen, camera=${cameraDp.toInt()}dp")
                    } else if (scale >= 1.3f) {
                        // Large text: no room for the picture without scrolling to it, so it starts hidden.
                        onAllNodesWithTag(tag).assertCountEquals(0)
                        val onScreen = runCatching { onNodeWithText("Show demo").assertIsDisplayed() }.isSuccess
                        onNodeWithText("Show demo").performScrollTo().assertIsDisplayed()
                        println("DEMOSIZE $name @${scale}x hidden, Show demo on screen without scrolling=$onScreen, camera=${cameraDp.toInt()}dp")
                    } else if (name == "getReady") {
                        // 360 x 800: too little room beside the info card, so it starts hidden (see the test above).
                        onAllNodesWithTag(tag).assertCountEquals(0)
                        onNodeWithText("Show demo").performScrollTo().assertIsDisplayed()
                        println("DEMOSIZE getReady @1.0x hidden, Show demo on screen, camera=${cameraDp.toInt()}dp")
                    } else {
                        val demo = onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
                        val clipped = onNodeWithTag(tag).getBoundsInRoot()
                        println("DEMOSIZE $name @${scale}x ${demo.width.value.toInt()} x ${demo.height.value.toInt()} camera=${cameraDp.toInt()}dp")
                        if (name == "reps") {
                            assertTrue("reps demo is cut off by the fold: $clipped of $demo", kotlin.math.abs(demo.height.value - clipped.height.value) < 0.5f)
                        }
                        assertTrue("$name @${scale}x demo is ${demo.width} x ${demo.height}", demo.width.value >= 90f && demo.height.value >= 90f)
                    }
                }
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun onATallerPhoneTheGetReadyDemoIsAtLeast160dpAndTheCardClearsTheInfoCard() {
        runAndroidComposeUiTest<ComponentActivity> {
            setContent {
                StreamTheme {
                    val state = getReadyWithDemo.copy(
                        assignedArm = com.tech.stream.ml.RepCounter.ArmSide.LEFT,
                        therapistInstructions = "Keep your elbow at your side."
                    )
                    SessionScreenLayout(uiState = state, onTogglePause = {}, onFinish = {}) {
                        Box(Modifier.fillMaxSize().testTag("camera_area"))
                        SessionCameraOverlays(
                            uiState = state, cameraError = null, cameraHeight = maxHeight, onBack = {},
                            onRetryCalibration = {}, onUseStandardThresholds = {}
                        )
                    }
                }
            }
            waitForIdle()
            val demo = onNodeWithTag("calibration_demo").assertIsDisplayed().getUnclippedBoundsInRoot()
            val card = onNodeWithTag("calibration_card").getUnclippedBoundsInRoot()
            val info = onNodeWithTag("session_info_card").getUnclippedBoundsInRoot()
            val camera = onNodeWithTag("camera_area").getUnclippedBoundsInRoot()
            println("DEMOSIZE getReady412x915 ${demo.width.value.toInt()} x ${demo.height.value.toInt()} camera=${camera.height.value.toInt()}dp card=${card.height.value.toInt()}dp")
            assertTrue("the get-ready demo is ${demo.width} wide", demo.width.value >= 160f)
            assertTrue("the card ($card) runs into the info card ($info)", card.bottom <= info.top + 0.5.dp)
            onNodeWithText("Hide demo").assertIsDisplayed()
            onNodeWithText("Get into your starting position").assertIsDisplayed()
            onNodeWithTag("calibration_frame_hint").assertIsDisplayed()
        }
    }

    // ------------------------------------------------------------------ source rules

    @Test
    fun theSessionDemoHasNoIconOnlyControlsAndItsButtonIsAtLeast48dp() {
        val ui = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
            .map(::File).first { it.isDirectory }
        val sections = File(ui, "screens/session/ExerciseDemoSections.kt").readText()
        val height = Regex("""DEMO_BUTTON_MIN_HEIGHT\s*=\s*(\d+)\.dp""").find(sections)!!.groupValues[1].toInt()
        assertTrue("the demo button is $height dp", height >= 48)
        val session = sections.substring(sections.indexOf("internal fun SessionDemoBlock"))
        listOf("StreamIcons.Pause", "StreamIcons.Play", "StreamIcons.Close", "IconButton").forEach {
            assertFalse("the session demo must not use $it", session.contains(it))
        }
        assertFalse("the demo media file no longer carries icon buttons", File(ui, "components/ExerciseDemoMedia.kt").readText().contains("DemoIconButton"))
    }
}
