package com.tech.stream.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tech.stream.BuildConfig
import com.tech.stream.ui.screens.patient.CaregiverContent
import com.tech.stream.ui.screens.patient.HelpScreen
import com.tech.stream.ui.screens.patient.ProfileContent
import com.tech.stream.ui.screens.patient.SettingsNotificationsSection
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** B9: Profile, Settings, Help and Caregiver on a 360 x 800 dp phone at 1.0x, 1.3x and 2.0x text. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class B9ScreensTest {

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

    // ------------------------------------------------------------------ Settings

    @Test
    fun tappingAnywhereOnASettingsRowFlipsItAndItIsASwitchForScreenReaders() {
        var reminders: Boolean? = null
        run(1.0f, {
            SettingsNotificationsSection(
                remindersOn = false, summariesOn = true, messagesOn = false, weeklyOn = false, enabled = true,
                onReminders = { reminders = it }, onSummaries = {}, onMessages = {}, onWeekly = {}
            )
        }) {
            // the label, not the little switch
            onNodeWithText("Exercise reminders").performClick()
            assertEquals(true, reminders)
            val role = onNodeWithText("Session summaries").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)
            assertEquals(androidx.compose.ui.semantics.Role.Switch, role)
        }
    }

    @Test
    fun settingsRowsAreUnavailableUntilTheProfileHasLoaded() {
        var calls = 0
        run(1.0f, {
            SettingsNotificationsSection(
                remindersOn = false, summariesOn = false, messagesOn = false, weeklyOn = false, enabled = false,
                onReminders = { calls++ }, onSummaries = { calls++ }, onMessages = { calls++ }, onWeekly = { calls++ }
            )
        }) {
            onNodeWithText("Exercise reminders").assertIsNotEnabled()
            onNodeWithText("Exercise reminders").performClick()
            assertEquals(0, calls)
        }
    }

    @Test
    fun everySettingsRowKeepsItsWordsAtEverySize() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            run(scale, {
                SettingsNotificationsSection(
                    remindersOn = true, summariesOn = true, messagesOn = false, weeklyOn = false, enabled = true,
                    onReminders = {}, onSummaries = {}, onMessages = {}, onWeekly = {}
                )
            }) {
                listOf("Exercise reminders", "Session summaries", "Therapist messages", "Weekly reports").forEach {
                    onNodeWithText(it).assertExists()
                }
            }
        }
    }

    // ------------------------------------------------------------------ Profile

    private var signedOut = 0

    @Composable
    private fun Profile(loaded: Boolean) = ProfileContent(
        name = if (loaded) "Maria Santos" else null,
        email = if (loaded) "maria@example.com" else null,
        status = if (loaded) "Active" else null,
        totalSessions = if (loaded) 12 else null,
        adherenceRate = if (loaded) 80 else null,
        avgAccuracy = if (loaded) 91.0 else null,
        onNavigateBack = {}, onSignOut = { signedOut++ }, onSettings = {}, onHelp = {}
    )

    @Test
    fun profileInventsNothingWhenTheProfileHasNotLoaded() = run(1.0f, { Profile(loaded = false) }) {
        listOf("patient@stream.app", "Active", "Account status", "Email").forEach { assertEquals("'$it' should not be shown", 0, count(it)) }
        listOf("Sessions", "Plan followed", "Movement score").forEach { onNodeWithContentDescription("$it: —").assertExists() }
    }

    @Test
    fun profileShowsTheRealVersionAndTheRealData() = run(1.0f, { Profile(loaded = true) }) {
        onNodeWithText(BuildConfig.VERSION_NAME).performScrollTo().assertExists()
        assertEquals("not the old hard-coded text", 0, count("1.0.0"))
        assertEquals("no marketing row", 0, count("STREAM AI Telerehab"))
        onNodeWithText("Active").performScrollTo().assertExists()
    }

    @Test
    fun profileSignOutAsksFirst() {
        signedOut = 0
        run(1.0f, { Profile(loaded = true) }) {
            onNodeWithText("Sign out").performScrollTo().performClick()
            onNodeWithText("Sign out?").assertIsDisplayed()
            assertEquals(0, signedOut)
            onNodeWithText("Cancel").performClick()
            assertEquals(0, signedOut)
        }
    }

    // ------------------------------------------------------------------ Help

    @Test
    fun helpHasNoDeadEndsAndEveryAnswerOpensFromTheWholeRow() = run(1.0f, { HelpScreen(onNavigateBack = {}, onMessageTherapist = {}) }) {
        listOf("Coming soon", "Email Support", "Tutorial Videos", "Supabase", "MediaPipe").forEach {
            assertEquals("'$it' should not be on Help", 0, count(it, substring = true))
        }
        onNodeWithText("How does rep counting work?").performScrollTo()
        assertEquals("answer hidden at first", 0, count("The front camera watches", substring = true))
        onNodeWithText("How does rep counting work?").performClick()
        assertEquals("answer shown after tapping the row", 1, count("The front camera watches", substring = true))
        val state = onNodeWithText("How does rep counting work?").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        assertEquals("Expanded", state)
    }

    @Test
    fun helpPutsEmergencyFirstThenTheTherapistThenTheAnswers() {
        listOf(1.0f, 2.0f).forEach { scale ->
            var messaged = 0
            run(scale, { HelpScreen(onNavigateBack = {}, onMessageTherapist = { messaged++ }) }) {
                val call = onNodeWithText("Call 911").getUnclippedBoundsInRoot()
                val message = onNodeWithText("Message your therapist").getUnclippedBoundsInRoot()
                val faq = onNodeWithText("Questions and answers").getUnclippedBoundsInRoot()
                assertTrue("emergency first at ${scale}x", call.top < message.top)
                assertTrue("therapist before the answers at ${scale}x", message.top < faq.top)
                onNodeWithText("Message your therapist").performScrollTo().performClick()
                assertEquals(1, messaged)
            }
        }
    }

    // ------------------------------------------------------------------ Caregiver

    @Test
    fun caregiverStartIsOffUntilEveryItemIsTickedAndTheReasonIsWrittenAboveIt() {
        listOf(1.0f, 2.0f).forEach { scale ->
            val ticks = mutableListOf(false, false, false, false, false)
            var started = 0
            run(scale, {
                var state by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(ticks.toList()) }
                CaregiverContent(
                    checked = state,
                    onToggle = { i, v -> state = state.toMutableList().also { it[i] = v } },
                    onNavigateBack = {}, onStartSupervised = { started++ }
                )
            }) {
                onNodeWithText("Start supervised session").performScrollTo().assertIsNotEnabled()
                onNodeWithText("Tick every item above to continue.").assertExists()
                // whole row: tap the words, not the checkbox
                listOf("Clear space", "Seat ready", "Camera in place", "Patient feels well", "Caregiver present").forEach {
                    onNodeWithText(it).performScrollTo().performClick()
                }
                onNodeWithText("Start supervised session").performScrollTo().assertIsEnabled().performClick()
                assertEquals("started at ${scale}x", 1, started)
                assertEquals(0, count("Tick every item above to continue."))
                onNodeWithText("Everything is checked. You can start.").assertExists()
            }
        }
    }

    @Test
    fun caregiverKeepsTheEmergencyNoticeAndAReadableDisabledButton() = run(1.0f, {
        CaregiverContent(List(5) { false }, onToggle = { _, _ -> }, onNavigateBack = {}, onStartSupervised = {})
    }) {
        onNodeWithText("Call 911").assertExists()
        onNodeWithText("Start supervised session").performScrollTo().assertIsNotEnabled().assertIsDisplayed()
    }
}
