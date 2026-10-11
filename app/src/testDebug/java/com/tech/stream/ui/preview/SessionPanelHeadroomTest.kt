package com.tech.stream.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import com.tech.stream.ui.screens.session.SessionControlPanel
import com.tech.stream.ui.theme.StreamTheme
import com.tech.stream.viewmodel.ExerciseSessionUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Measures how many dp of a 360 x 800 dp viewport the exercise-session control panel leaves for
 * the camera, at each font scale, and how tall the panel wants to be on its own. It records, it
 * does not judge: look for CAMERA_AREA and NATURAL_PANEL in the test output. A camera area of 0
 * means the panel fills (or overflows) the whole viewport; NATURAL_PANEL then says by how much.
 * Layout decisions are made elsewhere.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class SessionPanelHeadroomTest {

    @get:Rule
    val rule = createComposeRule()

    private fun measure(label: String, fontScale: Float, state: ExerciseSessionUiState) {
        var cameraDp = 0f
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                // StreamTheme matters: without it Material's default type sizes are used and the
                // measurement does not match the real screen.
                StreamTheme { SessionPanelViewport(state = state, onCameraAreaMeasured = { cameraDp = it }) }
            }
        }
        rule.waitForIdle()
        println("CAMERA_AREA state=$label fontScale=$fontScale cameraDp=${"%.1f".format(cameraDp)} of 800")
        assertTrue("camera area can never be negative", cameraDp >= 0f)
    }

    private fun measureNaturalPanel(label: String, fontScale: Float, state: ExerciseSessionUiState) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                StreamTheme {
                    // Unbounded height (the test window is only 800 dp tall) so the panel is measured
                    // at the height it actually wants; the tag wraps the panel itself.
                    Box(Modifier.wrapContentHeight(Alignment.Top, unbounded = true)) {
                        Box(Modifier.testTag("panel")) {
                            SessionControlPanel(uiState = state, onTogglePause = {}, onFinish = {})
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val bounds = rule.onNodeWithTag("panel").getUnclippedBoundsInRoot()
        val heightDp = (bounds.bottom - bounds.top).value
        println("NATURAL_PANEL state=$label fontScale=$fontScale panelDp=${"%.1f".format(heightDp)}")
    }

    @Test
    fun normalState_1_0() = measure("normal", 1.0f, SessionPanelFixtures.normal)

    @Test
    fun normalState_1_3() = measure("normal", 1.3f, SessionPanelFixtures.normal)

    @Test
    fun normalState_2_0() = measure("normal", 2.0f, SessionPanelFixtures.normal)

    @Test
    fun busyWithError_1_0() = measure("busyWithError", 1.0f, SessionPanelFixtures.busyWithError)

    @Test
    fun busyWithError_2_0() = measure("busyWithError", 2.0f, SessionPanelFixtures.busyWithError)

    @Test
    fun naturalPanel_normal_1_0() = measureNaturalPanel("normal", 1.0f, SessionPanelFixtures.normal)

    @Test
    fun naturalPanel_normal_1_3() = measureNaturalPanel("normal", 1.3f, SessionPanelFixtures.normal)

    @Test
    fun naturalPanel_normal_2_0() = measureNaturalPanel("normal", 2.0f, SessionPanelFixtures.normal)

    @Test
    fun naturalPanel_busyWithError_1_0() = measureNaturalPanel("busyWithError", 1.0f, SessionPanelFixtures.busyWithError)

    @Test
    fun naturalPanel_busyWithError_2_0() = measureNaturalPanel("busyWithError", 2.0f, SessionPanelFixtures.busyWithError)
}
