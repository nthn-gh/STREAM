package com.tech.stream.ui.screens.session

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tech.stream.ml.RepCounter
import com.tech.stream.ui.preview.SessionPanelFixtures
import com.tech.stream.ui.theme.StreamTheme
import com.tech.stream.viewmodel.ExerciseSessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** B6: the form pill, the throttled announcements, the collapsible info card, the rep counter and the two questions. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class SessionOverlaysTest {

    private fun run(
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit,
        block: AndroidComposeUiTest<ComponentActivity>.() -> Unit
    ) {
        runAndroidComposeUiTest<ComponentActivity> {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    StreamTheme { Box(Modifier.width(360.dp).height(800.dp)) { content() } }
                }
            }
            waitForIdle()
            block()
        }
    }

    /** Moves the test clock on in small steps, letting recomposition and effects run between them. */
    private fun AndroidComposeUiTest<ComponentActivity>.settle(millis: Long) {
        var left = millis
        while (left > 0) {
            val step = minOf(100L, left)
            mainClock.advanceTimeBy(step)
            waitForIdle()
            left -= step
        }
    }

    private fun AndroidComposeUiTest<ComponentActivity>.description(tag: String): String? =
        onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()

    // ------------------------------------------------------------------ F-10: form feedback is not only colour

    @Test
    fun goodFormAndAdjustDifferInWordsAndIconAsWellAsColour() {
        var good by mutableStateOf(true)
        run(content = { FormStatusPill(isGoodForm = good, coaching = "Keep your left elbow close to your side") }) {
            onNodeWithText("Good form", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithTag("form_icon_good", useUnmergedTree = true).assertExists()
            onNodeWithTag("form_icon_adjust", useUnmergedTree = true).assertDoesNotExist()

            good = false
            waitForIdle()
            onNodeWithText("Adjust: elbow to your side", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithTag("form_icon_adjust", useUnmergedTree = true).assertExists()
            onNodeWithTag("form_icon_good", useUnmergedTree = true).assertDoesNotExist()
        }
    }

    // ------------------------------------------------------------------ item 4: announcements

    @Test
    fun thePillIsShortButTheCardAndTheScreenReaderKeepTheWholeSentence() {
        val sentence = "Keep your left elbow close to your side"
        run(content = {
            FormStatusPill(isGoodForm = false, coaching = sentence)
            ExerciseInfoCard(SessionPanelFixtures.formAdjust)
        }) {
            onNodeWithText("Adjust: elbow to your side", useUnmergedTree = true).assertIsDisplayed()
            assertEquals("Adjust: $sentence", description("form_pill"))
            onNodeWithText(sentence).assertIsDisplayed()
        }
    }

    @Test
    fun thePillIsAPoliteLiveRegionAndReadsOutAsOneSentence() {
        run(content = { FormStatusPill(isGoodForm = true, coaching = "Keep going") }) {
            val config = onNodeWithTag("form_pill").fetchSemanticsNode().config
            assertEquals(LiveRegionMode.Polite, config.getOrNull(SemanticsProperties.LiveRegion))
            assertEquals("Good form. Keep going", description("form_pill"))
        }
    }

    @Test
    fun aSentenceThatChangesEveryHalfSecondIsAnnouncedAtMostOnceEveryFewSeconds() {
        var sentence by mutableStateOf("Keep going")
        run(content = { FormStatusPill(isGoodForm = true, coaching = sentence) }) {
            mainClock.autoAdvance = false
            val heard = mutableListOf(description("form_pill"))
            val sentences = listOf("Control the return", "Keep going", "Nice. Return your left arm slowly", "Keep going", "Control the return")
            // 10 seconds, a different sentence every 500 ms
            repeat(20) { step ->
                sentence = sentences[step % sentences.size]
                mainClock.advanceTimeBy(500)
                waitForIdle()
                val now = description("form_pill")
                if (now != heard.last()) heard += now
            }
            assertTrue("announced ${heard.size} times in 10 s: $heard", heard.size in 2..4)
            // the first change comes only after the pause, not at once
            assertEquals("Good form. Keep going", heard.first())
        }
    }

    @Test
    fun theSameSentenceIsNeverAnnouncedAgain() {
        run(content = { FormStatusPill(isGoodForm = true, coaching = "Keep going") }) {
            mainClock.autoAdvance = false
            val first = description("form_pill")
            repeat(30) {
                mainClock.advanceTimeBy(1000)
                waitForIdle()
                assertEquals(first, description("form_pill"))
            }
        }
    }

    @Test
    fun theLatestSentenceWinsWhenThePauseIsOver() {
        var sentence by mutableStateOf("Keep going")
        run(content = { FormStatusPill(isGoodForm = true, coaching = sentence) }) {
            mainClock.autoAdvance = false
            // the first change after a quiet spell is heard straight away...
            sentence = "Control the return"; settle(300)
            assertEquals("Good form. Control the return", description("form_pill"))
            // ...then the reader is left alone for a few seconds, whatever the sentence does
            sentence = "Good control"; settle(300)
            sentence = "Excellent range"; settle(300)
            assertEquals("Good form. Control the return", description("form_pill"))
            // when the pause is over it hears the newest one, skipping the one in between
            settle(COACHING_ANNOUNCE_INTERVAL_MS + 200)
            assertEquals("Good form. Excellent range", description("form_pill"))
        }
    }

    @Test
    fun theRepCounterIsABigPoliteLiveRegionThatSaysItInWords() {
        var reps by mutableStateOf(4)
        run(content = {
            SessionControlPanel(
                uiState = SessionPanelFixtures.normal.copy(repsCompleted = reps),
                onTogglePause = {}, onFinish = {}
            )
        }) {
            val config = onNodeWithTag("session_rep_counter").fetchSemanticsNode().config
            assertEquals(LiveRegionMode.Polite, config.getOrNull(SemanticsProperties.LiveRegion))
            assertEquals("4 of 10 reps done", description("session_rep_counter"))
            onNodeWithText("4 / 10 reps").assertIsDisplayed()
            reps = 5
            waitForIdle()
            assertEquals("5 of 10 reps done", description("session_rep_counter"))
        }
    }

    @Test
    fun theCoachingSentenceInTheCardIsNotReadTwiceWhileThePillReadsIt() {
        // counting, so the pill speaks: the card's copy is plain text
        run(content = { ExerciseInfoCard(SessionPanelFixtures.normal) }) {
            assertNull(onNodeWithTag("session_coaching").fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion))
        }
        // paused, so there is no pill: the card's sentence is the live region
        run(content = { ExerciseInfoCard(SessionPanelFixtures.normal.copy(isPaused = true)) }) {
            assertEquals(LiveRegionMode.Polite, onNodeWithTag("session_coaching").fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion))
        }
    }

    // ------------------------------------------------------------------ item 7: the info card

    @Test
    fun theInfoCardShowsEverythingAtNormalSizeWithNoToggle() {
        run(fontScale = 1.0f, content = { ExerciseInfoCard(SessionPanelFixtures.formAdjust) }) {
            onNodeWithText("Shoulder flexion").assertIsDisplayed()
            onNodeWithText("Arm to use: Left arm").assertIsDisplayed()
            onNodeWithTag("session_info_toggle").assertDoesNotExist()
        }
    }

    @Test
    fun fromOnePointThreeTheInfoCardIsOneRowUntilYouTapIt() {
        listOf(1.3f, 2.0f).forEach { scale ->
            run(fontScale = scale, content = { ExerciseInfoCard(SessionPanelFixtures.formAdjust) }) {
                onNodeWithText("About this exercise").assertIsDisplayed()
                onNodeWithText("Shoulder flexion").assertDoesNotExist()
                onNodeWithText("Arm to use: Left arm").assertDoesNotExist()

                onNodeWithTag("session_info_toggle").performClick()
                waitForIdle()
                onNodeWithText("Shoulder flexion").assertExists()
                onNodeWithText("Arm to use: Left arm").assertExists()
                // the open card also shows the whole sentence the pill may have cut short
                onNodeWithText("Keep your left elbow close to your side").assertExists()

                onNodeWithTag("session_info_toggle").performClick()
                waitForIdle()
                onNodeWithText("Shoulder flexion").assertDoesNotExist()
            }
        }
    }

    @Test
    fun theTogglesStateIsReadOutAsExpandedOrCollapsed() {
        run(fontScale = 1.3f, content = { ExerciseInfoCard(SessionPanelFixtures.normal) }) {
            fun state() = onNodeWithTag("session_info_toggle").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
            assertEquals("Collapsed", state())
            onNodeWithTag("session_info_toggle").performClick()
            waitForIdle()
            assertEquals("Expanded", state())
        }
    }

    // ------------------------------------------------------------------ item 6: ask before leaving

    private val started = SessionPanelFixtures.normal // active, has a session id, 4 of 10 reps

    @Test
    fun backNeedsAQuestionOnlyWhileASessionIsUnderWay() {
        assertTrue(leaveNeedsConfirm(started))
        assertTrue(leaveNeedsConfirm(started.copy(isPaused = true)))
        assertFalse("nothing started yet", leaveNeedsConfirm(started.copy(sessionId = null)))
        assertFalse("still starting", leaveNeedsConfirm(started.copy(isStarting = true)))
        assertFalse("already saving: the save carries on", leaveNeedsConfirm(started.copy(isPersisting = true)))
        assertFalse("finished", leaveNeedsConfirm(started.copy(isCompleted = true)))
    }

    @Test
    fun finishNeedsAQuestionOnlyBeforeTheRepGoalOfACountedExercise() {
        assertTrue(finishNeedsConfirm(started))
        assertTrue(finishNeedsConfirm(started.copy(repsCompleted = 0)))
        assertTrue(finishNeedsConfirm(started.copy(repsCompleted = 9)))
        assertFalse("goal reached", finishNeedsConfirm(started.copy(repsCompleted = 10)))
        assertFalse("past the goal", finishNeedsConfirm(started.copy(repsCompleted = 12)))
        assertFalse("not counted: there is no goal to miss", finishNeedsConfirm(SessionPanelFixtures.notTracked))
    }

    private fun dialogs(state: ExerciseSessionUiState, leave: Boolean, finish: Boolean, calls: MutableList<String>): @Composable () -> Unit = {
        SessionConfirmDialogs(
            uiState = state, showLeave = leave, showFinish = finish,
            onLeave = { calls += "leave" }, onStay = { calls += "stay" },
            onEnd = { calls += "end" }, onKeepGoing = { calls += "keep" }
        )
    }

    @Test
    fun leavingAsksAndSaysTruthfullyWhatHappensToTheProgress() {
        val calls = mutableListOf<String>()
        run(content = dialogs(started, leave = true, finish = false, calls)) {
            onNodeWithText("Leave this exercise?").assertIsDisplayed()
            onNodeWithText("Your reps and scores from this session will not be saved.").assertIsDisplayed()
            onNodeWithText("Keep exercising").performClick()
            assertEquals(listOf("stay"), calls)
        }
        calls.clear()
        run(content = dialogs(started, leave = true, finish = false, calls)) {
            onNodeWithText("Leave").performClick()
            assertEquals(listOf("leave"), calls)
        }
    }

    @Test
    fun finishingEarlyAsksWithTheRealNumbers() {
        val calls = mutableListOf<String>()
        run(content = dialogs(started, leave = false, finish = true, calls)) {
            onNodeWithText("End now?").assertIsDisplayed()
            onNodeWithText("You did 4 of 10 reps.").assertIsDisplayed()
            onNodeWithText("End session").performClick()
            assertEquals(listOf("end"), calls)
        }
        calls.clear()
        run(content = dialogs(started, leave = false, finish = true, calls)) {
            onNodeWithText("Keep exercising").performClick()
            assertEquals(listOf("keep"), calls)
        }
    }

    @Test
    fun noQuestionWhenThereIsNothingToAskAboutEvenIfTheFlagIsStillSet() {
        val calls = mutableListOf<String>()
        run(content = dialogs(started.copy(repsCompleted = 10), leave = false, finish = true, calls)) {
            onNodeWithText("End now?").assertDoesNotExist()
        }
        run(content = dialogs(started.copy(isPersisting = true), leave = true, finish = false, calls)) {
            onNodeWithText("Leave this exercise?").assertDoesNotExist()
        }
        run(content = dialogs(SessionPanelFixtures.notTracked, leave = false, finish = true, calls)) {
            onNodeWithText("End now?").assertDoesNotExist()
        }
    }

    // ------------------------------------------------------------------ the camera area keeps its own

    @Test
    fun theCountdownTellsYouToHoldThePhoneUprightAndStandBackSoTheHipsShow() {
        run(content = { SessionPanelViewport(SessionPanelFixtures.calibrating) }) {
            onNodeWithTag("calibration_frame_hint").assertIsDisplayed()
            onNodeWithText("Hold the phone upright and stand back so your head to your hips are in the picture.").assertIsDisplayed()
        }
    }

    @Test
    fun theFailurePromptNamesTheLandmarkThatFailed() {
        val hips = SessionPanelFixtures.calibrating.copy(
            calibrationPhase = com.tech.stream.viewmodel.CalibrationPhase.FAILED,
            calibrationFailure = com.tech.stream.viewmodel.CalibrationMessages.HIPS
        )
        run(content = { SessionPanelViewport(hips) }) {
            onNodeWithText("Can't see your hips. Step back so your head to your hips are in the picture.").assertIsDisplayed()
        }
        val arm = hips.copy(calibrationFailure = com.tech.stream.viewmodel.CalibrationMessages.ARM)
        run(content = { SessionPanelViewport(arm) }) {
            onNodeWithText("Can't see your arm. Keep your whole arm in the picture.").assertIsDisplayed()
        }
    }

    @Test
    fun theCalibrationPromptAndTheStatusLineUsePlainWords() {
        run(content = { SessionPanelViewport(SessionPanelFixtures.calibrating) }) {
            onNodeWithText("Get into your starting position").assertIsDisplayed()
        }
        run(fontScale = 1.0f, content = { ExerciseInfoCard(SessionPanelFixtures.formAdjust.copy(isCorrectForm = true)) }) {
            onNodeWithText("How far you moved: 95° • Movement score: 82%").assertIsDisplayed()
            onNodeWithText("Counting with standard settings • Watching your left arm • show your left hand").assertIsDisplayed()
        }
        run(content = { ExerciseInfoCard(SessionPanelFixtures.notTracked) }) {
            onNodeWithText("Reps are not counted automatically").assertIsDisplayed()
        }
    }

    @Suppress("unused")
    private val sides = RepCounter.ArmSide.values()
}

@Composable
private fun SessionPanelViewport(state: ExerciseSessionUiState) =
    com.tech.stream.ui.preview.SessionPanelViewport(state = state)
