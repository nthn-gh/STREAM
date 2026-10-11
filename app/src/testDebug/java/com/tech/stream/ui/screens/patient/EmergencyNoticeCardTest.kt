package com.tech.stream.ui.screens.patient

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EmergencyNoticeCardTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val englishTitle = "Emergency? Call 911"
    private val filipinoTitle = "Emergency? Tumawag sa 911"

    @Test
    fun dialIntentOnlyOpensTheDialerWithTheNumber() {
        val intent = emergencyDialIntent()
        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals("tel:911", intent.dataString)
    }

    @Test
    fun fullCardShowsEnglishAndFilipino() {
        rule.setContent { StreamTheme { EmergencyNoticeCard() } }
        rule.onNodeWithText(englishTitle).assertIsDisplayed()
        rule.onNodeWithText(filipinoTitle).assertIsDisplayed()
        rule.onNodeWithText("Call 911").assertIsDisplayed()
        rule.onNodeWithText("Tawagan ang 911").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "fil")
    fun bothLanguagesStillShowWhenThePhoneIsSetToFilipino() {
        rule.setContent { StreamTheme { EmergencyNoticeCard() } }
        rule.onNodeWithText(englishTitle).assertIsDisplayed()
        rule.onNodeWithText(filipinoTitle).assertIsDisplayed()
    }

    @Test
    fun compactCardShowsTheShortMessageInBothLanguagesWithoutTheLongBody() {
        rule.setContent {
            StreamTheme { EmergencyNoticeCard(compact = true, compactMessage = EmergencyCompactMessage.PAIN) }
        }
        rule.onNodeWithText("Stop if you feel pain or dizziness.").assertIsDisplayed()
        rule.onNodeWithText("Huminto kung may nararamdamang pananakit o pagkahilo.").assertIsDisplayed()
        rule.onNodeWithText("Call 911").assertIsDisplayed()
        // The long paragraphs belong to the full card only.
        rule.onNodeWithText("STREAM is a rehabilitation support tool", substring = true).assertDoesNotExist()
    }

    @Test
    fun tappingTheCallButtonOpensTheDialerAndDoesNotCall() {
        rule.setContent { StreamTheme { EmergencyNoticeCard() } }
        rule.onNodeWithText("Call 911").performClick()

        val started = shadowOf(rule.activity).nextStartedActivity
        assertNotNull("tapping Call 911 should start the dialer", started)
        assertEquals(Intent.ACTION_DIAL, started.action)
        assertEquals("tel:911", started.dataString)
    }
}
