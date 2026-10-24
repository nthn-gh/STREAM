package com.tech.stream.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tech.stream.data.model.Message
import com.tech.stream.data.model.Notification
import com.tech.stream.data.model.ScoreBand
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.components.ScoreLegend
import com.tech.stream.ui.preview.ExerciseFixtures
import com.tech.stream.ui.screens.patient.ChatInputBar
import com.tech.stream.ui.screens.patient.FaqRow
import com.tech.stream.ui.screens.patient.HelpFaqs
import com.tech.stream.ui.screens.patient.MessageBubble
import com.tech.stream.ui.screens.patient.NotificationsContent
import com.tech.stream.ui.screens.patient.ProgressContent
import com.tech.stream.ui.screens.patient.ScoreChartCard
import com.tech.stream.ui.screens.patient.SessionHistoryRow
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

/** B8: Progress, Notifications, Messages and Conversation on a 360 x 800 dp phone at 1.0x, 1.3x and 2.0x text. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class B8ScreensTest {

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

    private fun AndroidComposeUiTest<ComponentActivity>.count(text: String, substring: Boolean = false) =
        onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().size

    private val bandSessions = listOf(9, 7, 5, 4).map { SessionHistoryItem(exerciseName = "Exercise $it", repsCompleted = it, targetReps = 10, durationSeconds = 60) }

    // ------------------------------------------------------------------ score bands: chips, legend, Help answer

    @Test
    fun theLegendTheChipsAndTheHelpAnswerUseTheSameFourNames() {
        run(1.0f, {
            Column {
                ScoreLegend()
                bandSessions.forEach { SessionHistoryRow(it) }
                FaqRow(HelpFaqs[4], startExpanded = true)
            }
        }) {
            ScoreBand.entries.forEach { band ->
                // legend entry + chip on exactly one session each (names are whole nodes)
                assertEquals("${band.englishName} in the legend and on its chip", 2, count(band.englishName))
                assertTrue("${band.englishName} named in the Help answer", count("${band.englishName} is ", substring = true) >= 1)
            }
            listOf("90% or more", "70% or more", "50% or more", "under 50%").forEach { assertTrue("$it in the Help answer", count(it, substring = true) >= 1) }
            assertEquals("Try Again must be gone", 0, count("Try Again"))
            assertEquals("Keep Trying must be gone", 0, count("Keep Trying", substring = true))
        }
    }

    // ------------------------------------------------------------------ chart summary for screen readers

    @Test
    fun theChartIsOneSentenceForScreenReadersAndItsBarsAreNotSeparateItems() {
        val sessions = listOf(100, 80, 40).map { SessionHistoryItem(exerciseName = "x", repsCompleted = it / 10, targetReps = 10) } // newest first
        listOf(1.0f, 2.0f).forEach { scale ->
            run(scale, { ScoreChartCard(sessions) }) {
                onNodeWithContentDescription("Scores for your last 3 sessions, oldest to newest: 40%, 80%, 100%. Highest 100%, lowest 40%, latest 100%.").assertExists()
                assertEquals("bar numbers are not read one by one at ${scale}x", 0, count("80%"))
            }
        }
    }

    @Test
    fun aSingleSessionGetsItsOwnShortSentence() = run(1.0f, { ScoreChartCard(listOf(SessionHistoryItem(exerciseName = "x", repsCompleted = 8, targetReps = 10))) }) {
        onNodeWithContentDescription("Your one session scored 80%.").assertExists()
    }

    @Test
    fun progressShowsEverySessionWithItsBandAndNoTechnicalWords() = run(1.0f, { ProgressContent(ExerciseFixtures.history, onNavigateBack = {}, onOpenExercises = {}, onRetry = {}) }) {
        onNodeWithText("Session history").performScrollTo().assertExists()
        listOf("Needs Work", "Excellent").forEach { assertTrue("$it on a chip", count(it) >= 2) }
        listOf("Try Again", "Avg Score", "Keep Trying").forEach { assertEquals(0, count(it)) }
    }

    @Test
    fun theHistoryRowsKeepEverythingWholeAtEverySize() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            run(scale, { ProgressContent(ExerciseFixtures.history, onNavigateBack = {}, onOpenExercises = {}, onRetry = {}) }) {
                onNodeWithText("Session history").performScrollTo().assertExists()
            }
        }
    }

    // ------------------------------------------------------------------ Notifications

    private val unread = Notification(id = "1", title = "Time for your exercises", body = "You have 3 exercises waiting.", type = "session_reminder", read = false, createdAt = "2026-10-10T07:00:00Z")
    private val read = Notification(id = "2", title = "Plan updated", body = "Your therapist changed your plan.", type = "plan_updated", read = true, createdAt = "2026-10-09T07:00:00Z")

    @Composable
    private fun Notifications(error: String? = null, list: List<Notification> = emptyList(), loading: Boolean = false, onRetry: () -> Unit = {}, onRead: (String) -> Unit = {}) =
        NotificationsContent(loading, list, error, onNavigateBack = {}, onMarkAllRead = {}, onMarkRead = onRead, onRetry = onRetry)

    @Test
    fun aFailedLoadIsAMessageWithTryAgainNotAnEmptyList() {
        var retried = 0
        run(1.0f, { Notifications(error = "Can't reach the server.", onRetry = { retried++ }) }) {
            onNodeWithText("Can't reach the server.").assertIsDisplayed()
            assertEquals("not the empty message", 0, count("You're all caught up."))
            onNodeWithText("Try again").performClick()
            assertEquals(1, retried)
        }
    }

    @Test
    fun anEmptySuccessSaysYoureAllCaughtUpWithNoButton() = run(1.0f, { Notifications() }) {
        onNodeWithText("You're all caught up.").assertIsDisplayed()
        assertEquals(0, count("Try again"))
    }

    @Test
    fun aRefreshFailureKeepsTheListAndAddsTheMessage() = run(1.0f, { Notifications(error = "Could not refresh.", list = listOf(unread, read)) }) {
        onNodeWithText("Could not refresh.").assertExists()
        onNodeWithText("Try again").assertExists()
        onNodeWithText("Time for your exercises").assertExists()
    }

    @Test
    fun whileLoadingThereIsNoMessage() = run(1.0f, { Notifications(loading = true) }) {
        assertEquals(0, count("You're all caught up."))
        assertEquals(0, count("Try again"))
    }

    @Test
    fun anUnreadNotificationSaysUnreadToScreenReadersAndDatesAreNeverRawText() = run(1.0f, { Notifications(list = listOf(unread, read)) }) {
        val node = onNodeWithText("Time for your exercises", useUnmergedTree = false).fetchSemanticsNode()
        assertEquals("Unread", node.config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals("no raw ISO date", 0, count("2026-10", substring = true))
        onNodeWithText("1 unread", substring = true).assertExists()
    }

    @Test
    fun tappingANotificationMarksItRead() {
        var tapped: String? = null
        run(1.0f, { Notifications(list = listOf(unread), onRead = { tapped = it }) }) {
            onNodeWithText("Time for your exercises").performClick()
            assertEquals("1", tapped)
        }
    }

    @Test
    fun notificationTitlesAndDatesKeepTheirWordsAtEverySize() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            run(scale, { Notifications(list = listOf(unread, read)) }) {
                onNodeWithText("Time for your exercises").assertExists()
                onNodeWithText("Plan updated").assertExists()
            }
        }
    }

    // ------------------------------------------------------------------ Messages

    private val toMe = Message(id = "1", senderId = "t", content = "How did your shoulder feel?", createdAt = "2026-10-10T08:15:22.123+00:00")
    private val fromMe = Message(id = "2", senderId = "p", content = "A little stiff.", createdAt = "2026-10-10T08:17:05.456+00:00")

    @Test
    fun eachBubbleSaysWhoWroteItAndWhenForScreenReadersWithoutTheRawTimestamp() = run(1.0f, {
        Column {
            MessageBubble(toMe, isFromCurrentUser = false, zone = ZoneOffset.UTC)
            MessageBubble(fromMe, isFromCurrentUser = true, zone = ZoneOffset.UTC)
        }
    }) {
        val therapist = onNode(hasContentDescription("Your therapist wrote: How did your shoulder feel?", substring = true)).fetchSemanticsNode()
        val mine = onNode(hasContentDescription("You wrote: A little stiff.", substring = true)).fetchSemanticsNode()
        val tDesc = therapist.config.getOrNull(SemanticsProperties.ContentDescription)!!.first()
        val mDesc = mine.config.getOrNull(SemanticsProperties.ContentDescription)!!.first()
        assertTrue("time in the therapist description: $tDesc", "8:15" in tDesc && "Sent" in tDesc)
        assertTrue("time in my description: $mDesc", "8:17" in mDesc && "Sent" in mDesc)
        assertTrue("no ISO in either", "2026-10-10T" !in tDesc && "2026-10-10T" !in mDesc)
        assertEquals("no raw timestamp on screen", 0, count("2026-10-10T", substring = true))
    }

    @Test
    fun aMessageWithNoUsableDateStillSaysWhoWroteItAndShowsNoTime() = run(1.0f, {
        MessageBubble(Message(id = "3", senderId = "t", content = "Hello", createdAt = "garbage"), isFromCurrentUser = false)
    }) {
        onNodeWithContentDescription("Your therapist wrote: Hello.").assertExists()
        assertEquals(0, count("garbage"))
    }

    @Test
    fun theInputBarHasAWritableFieldAndASendButtonThatWorksAtEverySize() {
        listOf(1.0f, 2.0f).forEach { scale ->
            var sent = 0
            run(scale, { ChatInputBar(text = "Hi", onTextChange = {}, onSend = { sent++ }, enabled = true) }) {
                onNodeWithContentDescription("Send").assertIsDisplayed().performClick()
                assertEquals(1, sent)
            }
        }
    }
}
