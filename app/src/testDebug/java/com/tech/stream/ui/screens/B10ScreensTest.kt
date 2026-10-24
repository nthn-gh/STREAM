package com.tech.stream.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.components.LoadingScreen
import com.tech.stream.ui.screens.auth.ForgotPasswordScreen
import com.tech.stream.ui.screens.auth.LoginContent
import com.tech.stream.ui.screens.auth.PasswordVisibilityToggle
import com.tech.stream.ui.screens.auth.RegisterContent
import com.tech.stream.ui.screens.auth.RegisterForm
import com.tech.stream.ui.theme.StreamTheme
import com.tech.stream.viewmodel.AuthUiState
import com.tech.stream.viewmodel.RegisterUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** B10: the password buttons, the keyboard's Next / Done keys on the three forms, and the loading screen. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class B10ScreensTest {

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

    // ------------------------------------------------------------------ show / hide password (F-11)

    @Composable
    private fun ToggleHarness() {
        var visible by remember { mutableStateOf(false) }
        PasswordVisibilityToggle(visible = visible, onToggle = { visible = !visible })
    }

    @Test
    fun theToggleSaysWhatATapWillDoAndFollowsTheState() = run(content = { ToggleHarness() }) {
        onNodeWithContentDescription("Show password").assertExists()
        assertEquals(0, onAllNodesWithContentDescriptionCount("Hide password"))
        onNodeWithContentDescription("Show password").performClick()
        onNodeWithContentDescription("Hide password").assertExists()
        assertEquals(0, onAllNodesWithContentDescriptionCount("Show password"))
        onNodeWithContentDescription("Hide password").performClick()
        onNodeWithContentDescription("Show password").assertExists()
    }

    @Test
    fun theToggleIsAButtonForScreenReaders() = run(content = { ToggleHarness() }) {
        val node = onNodeWithContentDescription("Show password").fetchSemanticsNode()
        assertEquals(Role.Button, node.config[SemanticsProperties.Role])
    }

    @Test
    fun everyPasswordFieldOnLoginAndRegisterHasItsOwnLabelledToggle() {
        run(content = { LoginContent(AuthUiState(isRestoring = false), { _, _ -> }, {}, {}) }) {
            assertEquals(1, onAllNodesWithContentDescriptionCount("Show password"))
        }
        run(content = { RegisterContent("PATIENT", RegisterUiState(), {}, {}) }) {
            assertEquals("password and confirm password", 2, onAllNodesWithContentDescriptionCount("Show password"))
            // flipping one leaves the other alone
            onAllNodesWithContentDescription("Show password")[0].performClick()
            assertEquals(1, onAllNodesWithContentDescriptionCount("Show password"))
            assertEquals(1, onAllNodesWithContentDescriptionCount("Hide password"))
        }
    }

    private fun AndroidComposeUiTest<ComponentActivity>.onAllNodesWithContentDescription(text: String) =
        onAllNodes(androidx.compose.ui.test.hasContentDescription(text))

    private fun AndroidComposeUiTest<ComponentActivity>.onAllNodesWithContentDescriptionCount(text: String) =
        onAllNodesWithContentDescription(text).fetchSemanticsNodes().size

    // ------------------------------------------------------------------ keyboard flow (F-37)

    @Test
    fun loginFieldsGoNextThenDone() = run(content = { LoginContent(AuthUiState(isRestoring = false), { _, _ -> }, {}, {}) }) {
        val fields = onAllNodes(hasSetTextAction())
        assertEquals(2, fields.fetchSemanticsNodes().size)
        fields[0].assert(hasImeAction(ImeAction.Next))
        fields[1].assert(hasImeAction(ImeAction.Done))
    }

    @Test
    fun loginDoneSubmitsOnlyWhenTheButtonWouldBeEnabled() {
        val submitted = mutableListOf<Pair<String, String>>()
        run(content = { LoginContent(AuthUiState(isRestoring = false), { e, p -> submitted += e to p }, {}, {}) }) {
            val fields = onAllNodes(hasSetTextAction())
            fields[1].performClick()
            fields[1].performImeAction()
            assertTrue("empty form: Done does nothing", submitted.isEmpty())

            fields[0].performTextInput("  maria@example.com ")
            fields[1].performImeAction()
            assertTrue("password still empty: Done does nothing", submitted.isEmpty())

            fields[1].performTextInput("secret123")
            fields[1].performImeAction()
            assertEquals("the same call the button makes, email trimmed", listOf("maria@example.com" to "secret123"), submitted)
        }
    }

    @Test
    fun loginDoneDoesNothingWhileSigningIn() {
        var calls = 0
        run(content = { LoginContent(AuthUiState(isRestoring = false, isLoading = true), { _, _ -> calls++ }, {}, {}) }) {
            val fields = onAllNodes(hasSetTextAction())
            fields[0].performTextInput("maria@example.com")
            fields[1].performTextInput("secret123")
            fields[1].performImeAction()
            assertEquals(0, calls)
        }
    }

    @Test
    fun registerFieldsGoNextAndOnlyTheLastOneIsDone() {
        listOf("PATIENT" to 8, "THERAPIST" to 6).forEach { (role, count) ->
            run(content = { RegisterContent(role, RegisterUiState(), {}, {}) }) {
                val fields = onAllNodes(hasSetTextAction())
                assertEquals("$role fields", count, fields.fetchSemanticsNodes().size)
                (0 until count - 1).forEach { fields[it].assert(hasImeAction(ImeAction.Next)) }
                fields[count - 1].assert(hasImeAction(ImeAction.Done))
            }
        }
    }

    @Test
    fun registerDoneSubmitsOnlyAValidForm() {
        val submitted = mutableListOf<RegisterForm>()
        run(content = { RegisterContent("PATIENT", RegisterUiState(), {}, { submitted += it }) }) {
            val fields = onAllNodes(hasSetTextAction())
            val last = 7
            fields[last].performClick()
            fields[last].performImeAction()
            assertTrue("empty form: Done does nothing", submitted.isEmpty())

            fields[0].performTextInput(" Maria Santos ")
            fields[1].performTextInput("maria@example.com")
            fields[2].performTextInput("short")
            fields[3].performTextInput("short")
            fields[last].performImeAction()
            assertTrue("password under 8 characters: Done does nothing", submitted.isEmpty())

            fields[2].performTextInput("12345")      // now 10 characters
            fields[last].performImeAction()
            assertTrue("passwords differ: Done does nothing", submitted.isEmpty())

            fields[3].performTextInput("12345")
            fields[last].performImeAction()
            assertEquals(1, submitted.size)
            assertEquals("Maria Santos", submitted[0].fullName)
            assertEquals("maria@example.com", submitted[0].email)
            assertEquals("short12345", submitted[0].password)
        }
    }

    @Test
    fun registerDoneDoesNothingWhileSaving() {
        var calls = 0
        run(content = { RegisterContent("THERAPIST", RegisterUiState(isLoading = true), {}, { calls++ }) }) {
            val fields = onAllNodes(hasSetTextAction())
            fields[0].performTextInput("Dr Cruz")
            fields[1].performTextInput("cruz@example.com")
            fields[2].performTextInput("longenough1")
            fields[3].performTextInput("longenough1")
            fields[5].performImeAction()
            assertEquals(0, calls)
        }
    }

    @Test
    fun forgotPasswordDoneRunsTheSameCheckAsTheButton() = run(content = { ForgotPasswordScreen(onNavigateBack = {}) }) {
        val field = onAllNodes(hasSetTextAction())[0]
        field.assert(hasImeAction(ImeAction.Done))

        field.performClick()
        field.performImeAction()
        onNodeWithText("Please enter your email").assertExists()

        field.performTextInput("not-an-email")
        field.performImeAction()
        onNodeWithText("Please enter a valid email").assertExists()
    }

    // ------------------------------------------------------------------ loading screen and splash (F-41)

    @Test
    fun theLoadingScreenSaysLoadingAndIsAPoliteLiveRegion() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            run(scale, { LoadingScreen() }) {
                onNodeWithText("Loading…").assertExists()
                val region = onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
                    .fetchSemanticsNodes()
                assertEquals("one live region at ${scale}x", 1, region.size)
                assertEquals(LiveRegionMode.Polite, region[0].config[SemanticsProperties.LiveRegion])
                assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText("STREAM")).fetchSemanticsNodes().size)
            }
        }
    }

    @Test
    fun theSplashShowsTheBrandAboveTheLoadingLine() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            run(scale, { LoadingScreen(branded = true) }) {
                // the live region merges the column into one node, so look at the parts
                val brand = onNodeWithText("STREAM", useUnmergedTree = true).getUnclippedBoundsInRoot()
                val label = onNodeWithText("Loading…", useUnmergedTree = true).getUnclippedBoundsInRoot()
                assertTrue("brand above the label at ${scale}x", brand.bottom <= label.top)
            }
        }
    }
}
