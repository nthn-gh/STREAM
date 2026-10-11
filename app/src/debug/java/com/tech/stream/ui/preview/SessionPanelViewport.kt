package com.tech.stream.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.screens.session.SessionControlPanel
import com.tech.stream.viewmodel.ExerciseSessionUiState
import kotlin.math.roundToInt

/** Session states used to measure how much room the control panel leaves for the camera. */
object SessionPanelFixtures {
    /** Normal mid-exercise state. Fixture data for renders and measurements only. */
    val normal = ExerciseSessionUiState(
        isActive = true,
        sessionId = "preview-session",
        exerciseName = "Shoulder flexion",
        repsCompleted = 4,
        targetReps = 10,
        isTrackingSupported = true
    )

    /** Worst case: saving in progress with an error message showing. */
    val busyWithError = normal.copy(
        isPersisting = true,
        error = "Can't reach the server. Check your connection."
    )
}

/**
 * A fixed 360 x 800 dp phone viewport: a grey placeholder where the camera preview goes, then the
 * real [SessionControlPanel] under it, laid out exactly as in the exercise-session screen. The
 * placeholder prints how many dp it ended up with. Not counted: the status bar and the system
 * navigation bar (the real panel adds navigationBarsPadding(), typically 16-48 dp more).
 */
@Composable
fun SessionPanelViewport(
    state: ExerciseSessionUiState = SessionPanelFixtures.normal,
    onCameraAreaMeasured: (Float) -> Unit = {}
) {
    val density = LocalDensity.current.density
    var cameraDp by remember { mutableFloatStateOf(0f) }
    Column(Modifier.size(width = 360.dp, height = 800.dp).background(Color.Black)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("camera_area")
                .background(Color(0xFF5F6D6A))
                .onSizeChanged {
                    cameraDp = it.height / density
                    onCameraAreaMeasured(cameraDp)
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Camera area\n${cameraDp.roundToInt()} dp of 800",
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
        SessionControlPanel(uiState = state, onTogglePause = {}, onFinish = {})
    }
}
