package com.tech.stream.ui.screens.session

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tech.stream.ui.components.DeadEndScreen
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every dead-end state must offer a visible way out, and the camera-denied state a way to Settings. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeadEndScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun deadEndWithoutPrimaryActionMakesGoBackTheMainButton() {
        var backed = 0
        rule.setContent {
            StreamTheme { DeadEndScreen(title = "Nothing here", message = "Try another", onBack = { backed++ }) }
        }
        rule.onNodeWithText("Go back").assertIsDisplayed().performClick()
        assertEquals(1, backed)
    }

    @Test
    fun deadEndWithPrimaryActionShowsBothButtons() {
        var retried = 0
        var backed = 0
        rule.setContent {
            StreamTheme {
                DeadEndScreen(
                    title = "Can't show this",
                    primaryLabel = "Try again",
                    onPrimary = { retried++ },
                    onBack = { backed++ }
                )
            }
        }
        rule.onNodeWithText("Try again").performClick()
        rule.onNodeWithText("Go back").performClick()
        assertEquals(1, retried)
        assertEquals(1, backed)
    }

    @Test
    fun loadingStateStillHasAGoBackButton() {
        var backed = 0
        rule.setContent {
            StreamTheme { DeadEndScreen(title = "Loading your exercise…", loading = true, onBack = { backed++ }) }
        }
        rule.onNodeWithText("Go back").performClick()
        assertEquals(1, backed)
    }

    @Test
    fun cameraAskStateOffersAllowAndGoBack() {
        var allowed = 0
        var backed = 0
        rule.setContent {
            StreamTheme {
                CameraPermissionContent(
                    blocked = false,
                    onAllow = { allowed++ },
                    onOpenSettings = {},
                    onNavigateBack = { backed++ }
                )
            }
        }
        rule.onNodeWithText("Allow camera").performClick()
        rule.onNodeWithText("Go back").performClick()
        assertEquals(1, allowed)
        assertEquals(1, backed)
    }

    @Test
    fun cameraBlockedStateExplainsTheStepsAndOffersOpenSettings() {
        var openedSettings = 0
        var backed = 0
        rule.setContent {
            StreamTheme {
                CameraPermissionContent(
                    blocked = true,
                    onAllow = {},
                    onOpenSettings = { openedSettings++ },
                    onNavigateBack = { backed++ }
                )
            }
        }
        rule.onNodeWithText("The camera is turned off for STREAM").assertIsDisplayed()
        rule.onNodeWithText("1. Tap \"Open settings\" below.").assertExists()
        rule.onNodeWithText("4. Come back to STREAM.").assertExists()
        rule.onNodeWithText("Open settings").performScrollTo().performClick()
        rule.onNodeWithText("Go back").performScrollTo().performClick()
        assertEquals(1, openedSettings)
        assertEquals(1, backed)
    }

    @Test
    @Config(qualifiers = "fil")
    fun cameraBlockedStateIsInFilipinoOnAFilipinoPhone() {
        rule.setContent {
            StreamTheme {
                CameraPermissionContent(blocked = true, onAllow = {}, onOpenSettings = {}, onNavigateBack = {})
            }
        }
        rule.onNodeWithText("Naka-off ang camera para sa STREAM").assertIsDisplayed()
        rule.onNodeWithText("Buksan ang settings").assertExists()
        rule.onNodeWithText("Bumalik").assertExists()
    }

    @Test
    fun appSettingsIntentOpensThisAppsSettingsPage() {
        val intent = appSettingsIntent("com.tech.stream")
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals("package:com.tech.stream", intent.dataString)
        assertTrue(intent.action != Intent.ACTION_CALL)
    }
}
