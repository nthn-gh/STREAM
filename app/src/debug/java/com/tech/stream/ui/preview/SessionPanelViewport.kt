package com.tech.stream.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import com.tech.stream.ml.RepCounter
import com.tech.stream.ui.screens.session.SessionCameraOverlays
import com.tech.stream.ui.screens.session.SessionScreenLayout
import com.tech.stream.util.UserMessages
import com.tech.stream.viewmodel.CalibrationPhase
import com.tech.stream.viewmodel.ExerciseSessionUiState
import kotlin.math.roundToInt

/** Session states used to measure the exercise-session layout. Fixture data for renders and tests only. */
object SessionPanelFixtures {
    /** Normal mid-exercise state. */
    val normal = ExerciseSessionUiState(
        isActive = true,
        sessionId = "preview-session",
        exerciseName = "Shoulder flexion",
        repsCompleted = 4,
        targetReps = 10,
        isTrackingSupported = true
    )

    /** Exercise without automatic counting: the tallest panel content (three lines of explanation). */
    val notTracked = normal.copy(
        isTrackingSupported = false,
        targetSets = 3,
        targetReps = 10
    )

    /** Saving in progress with an error message showing. */
    val busyWithError = normal.copy(
        isPersisting = true,
        error = UserMessages.NETWORK
    )

    /**
     * Worst case: the tallest panel content plus both banners, with the longest message the session
     * can show (UserMessages.TRACKING; the real strings, not invented ones).
     */
    val worstCase = notTracked.copy(
        isPersisting = true,
        error = UserMessages.TRACKING
    )

    /**
     * The tallest thing over the camera: form needs adjusting (pill with a sentence), a long note from
     * the therapist, an arm to use, the standard-settings status line. The sentences are the counter's
     * real English ones.
     */
    val formAdjust = normal.copy(
        isCorrectForm = false,
        feedbackText = "Keep your left elbow close to your side",
        assignedArm = RepCounter.ArmSide.LEFT,
        trackedArm = RepCounter.ArmSide.LEFT,
        therapistInstructions = "Raise slowly to shoulder height, hold for two seconds, then lower with control.",
        isUncalibrated = true,
        maxRangeOfMotion = 95.0,
        averageAccuracy = 82.0,
        elapsedSeconds = 125
    )

    /** Calibration asks for the starting position over the camera. */
    val calibrating = normal.copy(
        calibrationPhase = CalibrationPhase.COUNTDOWN,
        calibrationCountdown = 3
    )

    val all: List<Pair<String, ExerciseSessionUiState>> = listOf(
        "normal" to normal,
        "notTracked" to notTracked,
        "busyWithError" to busyWithError,
        "worstCase" to worstCase,
        "formAdjust" to formAdjust,
        "calibrating" to calibrating
    )
}

/**
 * A fixed 360 x 800 dp phone viewport laid out with the real [SessionScreenLayout]: a grey
 * placeholder where the camera preview goes (it prints how many dp it ended up with) and the real
 * control panel and banners. Not counted: the status bar and the system navigation bar (the real
 * panel adds navigationBarsPadding(), typically 16-48 dp more).
 */
@Composable
fun SessionPanelViewport(
    state: ExerciseSessionUiState = SessionPanelFixtures.normal,
    onCameraAreaMeasured: (Float) -> Unit = {}
) {
    val density = LocalDensity.current.density
    var cameraDp by remember { mutableFloatStateOf(0f) }
    Box(Modifier.size(width = 360.dp, height = 800.dp)) {
        SessionScreenLayout(uiState = state, onTogglePause = {}, onFinish = {}) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("camera_area")
                    .background(Color(0xFF5F6D6A))
                    .onSizeChanged {
                        cameraDp = it.height / density
                        onCameraAreaMeasured(cameraDp)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Camera area: ${cameraDp.roundToInt()} dp of 800",
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
            // the real Back button, timer, form pill, info card and calibration prompt, over the camera
            SessionCameraOverlays(
                uiState = state,
                cameraError = null,
                cameraHeight = maxHeight,
                onBack = {},
                onRetryCalibration = {},
                onUseStandardThresholds = {}
            )
        }
    }
}
