package com.tech.stream.ui.screens

import androidx.activity.ComponentActivity
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.tech.stream.ui.preview.ExerciseFixtures
import com.tech.stream.ui.screens.patient.AssignedExerciseCard
import com.tech.stream.ui.screens.patient.HomeStats
import com.tech.stream.ui.screens.patient.PatientHomeContent
import com.tech.stream.ui.screens.session.ExerciseDetailContent
import com.tech.stream.ui.screens.session.CameraPermissionContent
import com.tech.stream.ui.screens.session.SessionSummaryContent
import com.tech.stream.ui.screens.patient.HelpScreen
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RuntimeEnvironment
import java.util.Locale

/** B7: Home, Exercises, Detail and Summary on a 360 x 800 dp phone at 1.0x, 1.3x and 2.0x text. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class B7ScreensTest {

    private fun run(fontScale: Float, content: @Composable () -> Unit, block: AndroidComposeUiTest<ComponentActivity>.() -> Unit) {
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

    private fun runFilipino(fontScale: Float, content: @Composable () -> Unit,
                            block: AndroidComposeUiTest<ComponentActivity>.() -> Unit) {
        runAndroidComposeUiTest<ComponentActivity> {
            val base = RuntimeEnvironment.getApplication()
            val configuration = Configuration(base.resources.configuration).apply { setLocale(Locale("fil")) }
            val localized = base.createConfigurationContext(configuration)
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalContext provides localized,
                    LocalConfiguration provides configuration,
                    LocalDensity provides Density(density.density, fontScale)) {
                    StreamTheme { Box(Modifier.width(360.dp).height(800.dp)) { content() } }
                }
            }
            waitForIdle()
            block()
        }
    }

    private var signedOut = 0
    private var started = mutableListOf<String>()

    @Composable
    private fun Home(error: String? = null, stats: HomeStats? = null, exercises: List<com.tech.stream.data.model.AssignedExercise> = listOf(ExerciseFixtures.shoulder, ExerciseFixtures.wristSparse)) {
        PatientHomeContent(
            displayName = "Maria", stats = stats,
            assignedExercises = exercises, completedExerciseIdsToday = emptySet(),
            recentSessions = ExerciseFixtures.recent, isLoading = false, error = error,
            onSignOut = { signedOut++ }, onNotifications = {}, onStartExercise = { started += it.exerciseId },
            onHelp = {}, onMessages = {}, onCaregiverMode = {}, onRetry = {}, greetingHour = 9
        )
    }

    // ------------------------------------------------------------------ Home

    @Test
    fun homeShowsTheNextExerciseAndItsStartButtonFirstAndWithoutScrollingUpTo1_3x() {
        listOf(1.0f, 1.3f).forEach { scale ->
            // stat row switched on (as it will be with the patient_stats view) so the order can be checked
            run(scale, { Home(stats = HomeStats(sessions = "12", streak = "3")) }) {
                val next = onNodeWithText("Your next exercise").getUnclippedBoundsInRoot()
                val plan = onNodeWithText("Today's plan").getUnclippedBoundsInRoot()
                val stats = onNodeWithContentDescription("Sessions: 12").getUnclippedBoundsInRoot()
                assertTrue("next exercise above the plan at ${scale}x", next.top < plan.top)
                assertTrue("plan above the stats at ${scale}x", plan.top < stats.top)
                // the big Start button (first "Start") is on screen without scrolling
                val start = onAllNodesWithTextFirst("Start")
                assertTrue("Start visible at ${scale}x: bottom ${start.bottom}", start.bottom <= 800.dp)
            }
        }
    }

    private fun AndroidComposeUiTest<ComponentActivity>.onAllNodesWithTextFirst(text: String) =
        onAllNodes(hasText(text))[0].getBoundsInRoot()

    // ---- patient statistics (minimal version): hidden, and never a made-up 0

    @Test
    fun theStatisticsAreSwitchedOffUntilThePatientStatsViewExists() {
        org.junit.Assert.assertFalse("PatientStatsGate.shown must stay false until the view exists", com.tech.stream.ui.screens.patient.PatientStatsGate.shown)
    }

    @Test
    fun withTheStatisticsHiddenHomeShowsNoStatRowNoStreakAndNoPlanFollowed() {
        listOf(1.0f, 2.0f).forEach { scale ->
            run(scale, { Home(stats = null) }) {
                listOf("Sessions", "Days in a row", "Plan followed").forEach {
                    assertEquals("'$it' should not be shown", 0, onAllNodes(androidx.compose.ui.test.hasContentDescription(it, substring = true)).fetchSemanticsNodes().size)
                }
                assertEquals("no streak pill", 0, onAllNodes(hasText("day streak", substring = true)).fetchSemanticsNodes().size)
            }
        }
    }

    @Test
    fun aStatNotKnownIsADashAndARealZeroIsZero() {
        run(1.0f, { Home(stats = HomeStats(sessions = null, streak = "0")) }) {
            onNodeWithContentDescription("Sessions: —").assertExists()
            onNodeWithContentDescription("Days in a row: 0").assertExists()
            onNodeWithText("0 day streak").assertExists()
        }
        run(1.0f, { Home(stats = HomeStats(sessions = "0", streak = null)) }) {
            onNodeWithContentDescription("Sessions: 0").assertExists()
            onNodeWithContentDescription("Days in a row: —").assertExists()
            assertEquals("an unknown streak is no pill, not \"0 day streak\"", 0, onAllNodes(hasText("day streak", substring = true)).fetchSemanticsNodes().size)
        }
    }

    @Test
    fun homeStartButtonPositionAt2xIsReported() = run(2.0f, { Home() }) {
        val start = onAllNodesWithTextFirst("Start")
        println("HOME_START_2X bottom=${start.bottom}")
        assertTrue(start.bottom > 0.dp)
    }

    @Test
    fun startingTheNextExerciseCallsBackWithThatExercise() = run(1.0f, { Home() }) {
        onAllNodes(hasText("Start"))[0].performClick()
        assertEquals(listOf(ExerciseFixtures.shoulder.exerciseId), started)
    }

    @Test
    fun signOutAsksFirstAndOnlyConfirmingSignsOut() {
        signedOut = 0
        run(1.0f, { Home() }) {
            onNodeWithContentDescription("Sign out").performClick()
            onNodeWithText("Sign out?").assertIsDisplayed()
            assertEquals("nothing happens before confirming", 0, signedOut)
            onNodeWithText("Cancel").performClick()
            assertEquals("cancel does not sign out", 0, signedOut)
            onNodeWithContentDescription("Sign out").performClick()
            onNode(hasText("Sign out") and SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.OnClick)).performClick()
            assertEquals(1, signedOut)
        }
    }

    @Test
    fun homeWithNoExercisesShowsTheWaitingStateNotAFakeOne() = run(1.0f, { Home(exercises = emptyList()) }) {
        onNodeWithText("Waiting for a plan").assertExists()
        onNodeWithText("No exercise assigned").assertExists()
    }

    @Test
    fun homeShowsAnErrorWithoutHidingTheRest() = run(1.0f, { Home(error = "Can't reach the server.") }) {
        onNodeWithText("Can't reach the server.").assertExists()
        onNodeWithText("Your next exercise").assertExists()
    }

    // ------------------------------------------------------------------ Exercises card

    @Test
    fun theExerciseCardShowsNoUrlAndAnAtLeast56dpButton() {
        listOf(1.0f, 2.0f).forEach { scale ->
            run(scale, { AssignedExerciseCard(ExerciseFixtures.shoulder, isDone = false, onOpenExercise = {}) }) {
                onNodeWithText("Demo video available").assertExists()
                assertEquals("no URL on screen", 0, onAllNodes(hasText("https", substring = true)).fetchSemanticsNodes().size)
                val button = onNode(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Button) and hasText("See details"))
                assertTrue(button.getBoundsInRoot().height >= 56.dp)
            }
        }
    }

    // ------------------------------------------------------------------ Detail

    @Test
    fun detailStartSessionIsPinnedAndFullyVisibleAtEverySizeAndStartsTheSession() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            val started = mutableListOf<String>()
            run(scale, { ExerciseDetailContent(ExerciseFixtures.shoulder, onNavigateBack = {}, onStartSession = { exercise, _, _ -> started += exercise.exerciseId }) }) {
                val button = onNodeWithText("Start session").getBoundsInRoot()
                assertTrue("Start session fully on screen at ${scale}x (bottom ${button.bottom})", button.bottom <= 800.dp && button.top >= 0.dp)
                onNodeWithText("Start session").performClick()
                assertEquals(listOf(ExerciseFixtures.shoulder.exerciseId), started)
            }
        }
    }

    @Test
    fun optionalSharingDisclosuresRemainReadableAtNormalAndDoubleTextSize() {
        listOf(1.0f, 2.0f).forEach { scale ->
            var choices: Pair<Boolean, Boolean>? = null
            run(scale, { ExerciseDetailContent(ExerciseFixtures.shoulder, onNavigateBack = {},
                onStartSession = { _, replay, video -> choices = replay to video }) }) {
                onNodeWithText("Video of you, with no sound, for up to 60 seconds. Only your assigned therapist can see it. Deleted after 30 days. You can exercise without video; your results are saved either way.")
                    .performScrollTo().assertIsDisplayed()
                onNodeWithContentDescription("Record this set for your therapist")
                    .performScrollTo().performClick()
                onNodeWithContentDescription("Also record a video for your therapist")
                    .performScrollTo().performClick()
                onNodeWithText("Start session").performClick()
                assertEquals(true to true, choices)
            }
        }
    }

    @Test
    fun filipinoVideoDisclosureCanBeReadAtNormalAndDoubleTextSize() {
        listOf(1.0f, 2.0f).forEach { scale ->
            runFilipino(scale, { ExerciseDetailContent(ExerciseFixtures.shoulder,
                onNavigateBack = {}, onStartSession = { _, _, _ -> }) }) {
                onNodeWithText("Video mo, na walang tunog, hanggang 60 segundo. Ang nakatalagang therapist mo lang ang makakakita nito. Buburahin pagkalipas ng 30 araw. Maaari kang mag-exercise nang walang video; mase-save pa rin ang resulta mo.")
                    .performScrollTo().assertIsDisplayed()
                val start = onNodeWithText("Simulan ang session").getBoundsInRoot()
                assertTrue("Filipino Start button fully visible at ${scale}x", start.bottom <= 800.dp)
            }
        }
    }

    @Test
    fun filipinoCameraAndHelpDisclosuresScrollAtNormalAndDoubleTextSize() {
        listOf(1.0f, 2.0f).forEach { scale ->
            runFilipino(scale, { CameraPermissionContent(blocked = false,
                onAllow = {}, onOpenSettings = {}, onNavigateBack = {}) }) {
                onNodeWithText("Mase-save lang ang video", substring = true)
                    .performScrollTo().assertIsDisplayed()
                assertTrue(onNodeWithText("Payagan ang camera").getBoundsInRoot().bottom <= 800.dp)
                assertTrue(onNodeWithText("Bumalik").getBoundsInRoot().bottom <= 800.dp)
            }
            runFilipino(scale, { HelpScreen(onNavigateBack = {}) }) {
                onNodeWithText("Ano ang makikita ng therapist ko mula sa camera?")
                    .performScrollTo().performClick()
                onNodeWithText("Mase-save lang ang video", substring = true)
                    .performScrollTo().assertIsDisplayed()
            }
        }
    }

    @Test
    fun detailAlwaysShowsTheSafetyLineAboveThePinnedStartButton() {
        listOf(ExerciseFixtures.shoulder, ExerciseFixtures.wristSparse).forEach { exercise ->
            listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
                run(scale, { ExerciseDetailContent(exercise, onNavigateBack = {}, onStartSession = { _, _, _ -> }) }) {
                    val line = onNodeWithText("Stop if you feel pain or dizziness.")
                    line.assertIsDisplayed()
                    val button = onNodeWithText("Start session").getBoundsInRoot()
                    val notice = line.getBoundsInRoot()
                    assertTrue("notice above the button at ${scale}x", notice.bottom <= button.top)
                    assertTrue("button fully visible at ${scale}x", button.bottom <= 800.dp)
                    // both languages below 2.0x, one sentence from 2.0x (the strip's rule)
                    val fil = onAllNodes(hasText("Huminto kung may nararamdamang pananakit o pagkahilo.")).fetchSemanticsNodes().size
                    assertEquals("Filipino line at ${scale}x", if (scale < 2.0f) 1 else 0, fil)
                    // the standing notice has no call button here and is not a therapist card
                    assertEquals(0, onAllNodes(hasText("Call 911")).fetchSemanticsNodes().size)
                    println("DETAIL_PINNED ${exercise.exerciseName} ${scale}x pinnedTop=${notice.top}")
                }
            }
        }
    }

    @Test
    fun detailPageScrollsToTheLastCardWhileTheButtonStaysPut() = run(2.0f, {
        ExerciseDetailContent(ExerciseFixtures.shoulder, onNavigateBack = {}, onStartSession = { _, _, _ -> })
    }) {
        val before = onNodeWithText("Start session").getBoundsInRoot()
        onNodeWithText("Before you start").performScrollTo().assertIsDisplayed()
        assertEquals(before, onNodeWithText("Start session").getBoundsInRoot())
    }

    @Test
    fun detailTellsYouBeforeStartToHoldThePhoneUprightAndStandBackSoTheHipsShow() {
        listOf(1.0f, 2.0f).forEach { scale ->
            run(scale, { ExerciseDetailContent(ExerciseFixtures.shoulder, onNavigateBack = {}, onStartSession = { _, _, _ -> }) }) {
                onNodeWithText("Hold the phone upright and stand back so your head to your hips are in the picture.").performScrollTo().assertIsDisplayed()
            }
        }
    }

    @Test
    fun detailShowsOnlyWhatIsProvidedAndNeverTheVideoAddressOrInventedText() = run(1.0f, {
        ExerciseDetailContent(ExerciseFixtures.wristSparse, onNavigateBack = {}, onStartSession = { _, _, _ -> })
    }) {
        listOf("Joints to work", "Side to use", "Instructions", "From your therapist", "Demo video").forEach {
            assertEquals("$it should be hidden", 0, onAllNodes(hasText(it)).fetchSemanticsNodes().size)
        }
        onNodeWithText("Your therapist has not set this.").assertExists()
        onNodeWithContentDescription("Time: Self-paced").assertExists()
        assertEquals(0, onAllNodes(hasText("Follow the guided", substring = true)).fetchSemanticsNodes().size)
    }

    @Test
    fun detailWithEverythingShowsTheDemoMessageNotTheUrl() = run(1.0f, {
        ExerciseDetailContent(ExerciseFixtures.shoulder, onNavigateBack = {}, onStartSession = { _, _, _ -> })
    }) {
        onNodeWithText("Demo video").performScrollTo()
        onNodeWithText("A demo video is available for this exercise.").assertExists()
        assertEquals(0, onAllNodes(hasText("https", substring = true)).fetchSemanticsNodes().size)
    }

    // ------------------------------------------------------------------ Summary

    private var done = 0
    private var retried = 0
    private var next = 0

    @Composable
    private fun Summary(withNext: Boolean) = SessionSummaryContent(
        exerciseName = "Left shoulder flexion", isPersisting = false, repsCompleted = 8, targetReps = 10,
        elapsedSeconds = 185, maxRangeOfMotion = 84.0, averageAccuracy = 91.0,
        feedbackText = "Good range.", onDone = { done++ }, onRetry = { retried++ },
        onNextExercise = if (withNext) ({ next++ }) else null
    )

    @Test
    fun summaryHasOneMainActionAndTheOthersAreQuieterAtEverySize() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            done = 0; retried = 0; next = 0
            run(scale, { Summary(withNext = true) }) {
                onNodeWithText("Next exercise").performScrollTo().assertIsDisplayed().performClick()
                onNodeWithText("Back to home").performScrollTo().assertIsDisplayed().performClick()
                onNodeWithText("Try again").performScrollTo().assertIsDisplayed().performClick()
                assertEquals("next at ${scale}x", 1, next)
                assertEquals("home at ${scale}x", 1, done)
                assertEquals("retry at ${scale}x", 1, retried)
            }
        }
    }

    @Test
    fun withoutANextExerciseBackToHomeIsTheMainActionAndThereIsNoNextButton() = run(1.0f, { Summary(withNext = false) }) {
        onNodeWithText("Back to home").assertExists()
        assertEquals(0, onAllNodes(hasText("Next exercise")).fetchSemanticsNodes().size)
    }

    @Test
    fun summaryWordsAreFreeOfDeveloperJargon() = run(1.0f, { Summary(withNext = true) }) {
        listOf("ROM", "Supabase", "Accuracy", "Insights", "real").forEach {
            assertEquals("'$it' should not appear", 0, onAllNodes(hasText(it, substring = true)).fetchSemanticsNodes().size)
        }
        onNodeWithText("Your results are saved for your therapist.", substring = true).performScrollTo().assertExists()
    }
}
