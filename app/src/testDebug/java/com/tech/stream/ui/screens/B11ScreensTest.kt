package com.tech.stream.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.ui.preview.ExerciseFixtures
import com.tech.stream.ui.screens.patient.ExercisesContent
import com.tech.stream.ui.screens.patient.NotificationsContent
import com.tech.stream.ui.screens.patient.PatientHomeContent
import com.tech.stream.ui.screens.patient.ProgressContent
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B11: the greeting on Home, the three empty states (each says why, only the real next step is a
 * button), and "Try again" where Home, Exercises and Progress show an error. 360 x 800 dp, 1.0x / 1.3x / 2.0x.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class B11ScreensTest {

    private val scales = listOf(1.0f, 1.3f, 2.0f)

    private fun run(fontScale: Float = 1.0f, content: @Composable () -> Unit, block: AndroidComposeUiTest<ComponentActivity>.() -> Unit) {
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

    private fun AndroidComposeUiTest<ComponentActivity>.count(text: String) =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size

    private val noPlanMessage = "Your therapist hasn't assigned any exercises yet."
    private val noSessionsMessage = "Complete your first session to see your progress."
    private val offline = "Can't reach the server. Check your connection."

    // ------------------------------------------------------------------ Home: greeting and Try again

    @Composable
    private fun Home(hour: Int = 9, error: String? = null, isLoading: Boolean = false, onRetry: () -> Unit = {}) {
        PatientHomeContent(
            displayName = "Maria", stats = null,
            assignedExercises = if (error == null) listOf(ExerciseFixtures.shoulder) else emptyList(),
            completedExerciseIdsToday = emptySet(),
            recentSessions = emptyList(), isLoading = isLoading, error = error,
            onSignOut = {}, onNotifications = {}, onStartExercise = {},
            onHelp = {}, onMessages = {}, onCaregiverMode = {}, onRetry = onRetry, greetingHour = hour
        )
    }

    @Test
    fun theGreetingChangesAtTheThreeBoundaries() {
        listOf(
            0 to "Good evening,", 4 to "Good evening,", 5 to "Good morning,", 11 to "Good morning,",
            12 to "Good afternoon,", 17 to "Good afternoon,", 18 to "Good evening,", 23 to "Good evening,"
        ).forEach { (hour, text) ->
            run(content = { Home(hour = hour) }) {
                onNodeWithText(text).assertExists()
                assertEquals("only one greeting at hour $hour", 1, listOf("Good morning,", "Good afternoon,", "Good evening,").sumOf { count(it) })
            }
        }
    }

    @Test
    fun homeShowsTryAgainWithItsErrorAndRunsTheRetry() {
        scales.forEach { scale ->
            var retried = 0
            run(scale, { Home(error = offline, onRetry = { retried++ }) }) {
                onNodeWithText(offline).assertExists()
                onNodeWithText("Try again").performClick()
                assertEquals("at ${scale}x", 1, retried)
            }
        }
    }

    @Test
    fun homeHasNoTryAgainWithoutAnErrorAndItWaitsWhileLoading() {
        run(content = { Home() }) { assertEquals(0, count("Try again")) }
        run(content = { Home(error = offline, isLoading = true) }) { onNodeWithText("Try again").assertIsNotEnabled() }
    }

    // ------------------------------------------------------------------ Exercises

    @Composable
    private fun Exercises(
        exercises: List<AssignedExercise> = emptyList(), isLoading: Boolean = false, error: String? = null,
        onRetry: () -> Unit = {}, onMessages: () -> Unit = {}
    ) = ExercisesContent(
        padding = PaddingValues(), assignedExercises = exercises, completedExerciseIdsToday = emptySet(),
        isLoading = isLoading, error = error, onRetry = onRetry, onMessages = onMessages, onOpenExercise = {}
    )

    @Test
    fun exercisesEmptySaysWhyAndOffersTheMessagesScreen() {
        scales.forEach { scale ->
            var opened = 0
            run(scale, { Exercises(onMessages = { opened++ }) }) {
                onNodeWithText(noPlanMessage).assertIsDisplayed()
                assertEquals("empty is not an error: no Try again", 0, count("Try again"))
                onNodeWithText("Message your therapist").assertIsDisplayed().performClick()
                assertEquals("at ${scale}x", 1, opened)
            }
        }
    }

    @Test
    fun exercisesFailedLoadIsNotTheEmptyState() {
        scales.forEach { scale ->
            var retried = 0
            run(scale, { Exercises(error = offline, onRetry = { retried++ }) }) {
                onNodeWithText(offline).assertExists()
                assertEquals("the empty sentence must not appear", 0, count(noPlanMessage))
                assertEquals(0, count("Message your therapist"))
                onNodeWithText("Try again").performClick()
                assertEquals("at ${scale}x", 1, retried)
            }
        }
    }

    @Test
    fun exercisesRefreshFailureKeepsTheListAndAddsTryAgain() {
        var retried = 0
        run(content = { Exercises(exercises = listOf(ExerciseFixtures.shoulder), error = "Could not refresh.", onRetry = { retried++ }) }) {
            onNodeWithText("Could not refresh.").assertExists()
            onNodeWithText(ExerciseFixtures.shoulder.exerciseName, substring = true).assertExists()
            onNodeWithText("Try again").performClick()
            assertEquals(1, retried)
            assertEquals(0, count(noPlanMessage))
        }
    }

    @Test
    fun exercisesFirstLoadIsTheLoadingScreenNotTheEmptyState() = run(content = { Exercises(isLoading = true) }) {
        onNodeWithText("Loading…").assertExists()
        assertEquals(0, count(noPlanMessage))
    }

    // ------------------------------------------------------------------ Progress

    @Composable
    private fun Progress(
        sessions: List<com.tech.stream.data.model.SessionHistoryItem> = emptyList(), isLoading: Boolean = false, error: String? = null,
        onRetry: () -> Unit = {}, onOpenExercises: () -> Unit = {}
    ) = ProgressContent(
        sessions = sessions, onNavigateBack = {}, onOpenExercises = onOpenExercises, onRetry = onRetry,
        isLoading = isLoading, error = error
    )

    @Test
    fun progressEmptySaysWhyAndOffersTheExercises() {
        scales.forEach { scale ->
            var opened = 0
            run(scale, { Progress(onOpenExercises = { opened++ }) }) {
                onNodeWithText(noSessionsMessage).performScrollTo()
                assertEquals("empty is not an error", 0, count("Try again"))
                onNodeWithText("Go to your exercises").performScrollTo().performClick()
                assertEquals("at ${scale}x", 1, opened)
            }
        }
    }

    @Test
    fun progressFailedLoadIsNotTheEmptyState() {
        scales.forEach { scale ->
            var retried = 0
            run(scale, { Progress(error = offline, onRetry = { retried++ }) }) {
                onNodeWithText(offline).assertExists()
                assertEquals("no empty sentence", 0, count(noSessionsMessage))
                assertEquals("no zero stats shown as results", 0, count("0%"))
                assertEquals(0, count("Go to your exercises"))
                onNodeWithText("Try again").performClick()
                assertEquals("at ${scale}x", 1, retried)
            }
        }
    }

    @Test
    fun progressRefreshFailureKeepsTheHistoryAndAddsTryAgain() {
        var retried = 0
        run(content = { Progress(sessions = ExerciseFixtures.history, error = "Could not refresh.", onRetry = { retried++ }) }) {
            onNodeWithText("Could not refresh.").assertExists()
            onNodeWithText("Try again").performClick()
            assertEquals(1, retried)
            assertEquals(0, count(noSessionsMessage))
        }
    }

    @Test
    fun progressFirstLoadIsTheLoadingScreen() = run(content = { Progress(isLoading = true) }) {
        onNodeWithText("Loading…").assertExists()
        assertEquals(0, count(noSessionsMessage))
        assertEquals(0, count("Try again"))
    }

    // ------------------------------------------------------------------ Notifications

    @Test
    fun notificationsEmptyIsAllCaughtUpWithNoButtonAndFailureStaysSeparate() {
        scales.forEach { scale ->
            run(scale, { NotificationsContent(false, emptyList(), null, {}, {}, {}, {}) }) {
                onNodeWithText("You're all caught up.").assertIsDisplayed()
                assertEquals("no button of any kind on this empty state", 0, count("Try again"))
            }
            run(scale, { NotificationsContent(false, emptyList(), offline, {}, {}, {}, {}) }) {
                onNodeWithText(offline).assertExists()
                onNodeWithText("Try again").assertExists()
                assertEquals("failed is not 'caught up'", 0, count("You're all caught up."))
            }
        }
    }

    // ------------------------------------------------------------------ fit at large text

    @Test
    fun theEmptyStateButtonsStayOnScreenAtTheLargestText() {
        run(2.0f, { Exercises() }) {
            val b = onNodeWithText("Message your therapist").getUnclippedBoundsInRoot()
            assertTrue("button bottom ${b.bottom}", b.bottom <= 800.dp)
        }
    }
}
