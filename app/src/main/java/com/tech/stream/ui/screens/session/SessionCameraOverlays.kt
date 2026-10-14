package com.tech.stream.ui.screens.session

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ml.RepCounter
import com.tech.stream.ui.components.rememberThrottled
import com.tech.stream.ui.screens.patient.LARGE_FONT_SCALE
import com.tech.stream.ui.theme.CameraScrim
import com.tech.stream.ui.theme.FormAdjust
import com.tech.stream.ui.theme.FormGood
import com.tech.stream.ui.theme.PrimaryBlueLight
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.White
import com.tech.stream.viewmodel.CalibrationPhase
import com.tech.stream.viewmodel.ExerciseSessionUiState

// Everything drawn over the live camera picture. All of it sits on CameraScrim (80% black) with opaque
// white text: 12.6:1 even over a white wall (ColorPairs). The pieces are plain composables so they can
// be rendered and tested without a camera.

/** The most a coaching sentence is announced to a screen reader: once per this long. */
internal const val COACHING_ANNOUNCE_INTERVAL_MS = 4_000L

/** The info card and the form pill together never cover more than this share of the camera area. */
internal const val SESSION_INFO_MAX_FRACTION = 0.5f

/** Whether the exercise-info card can be collapsed: from this text size up it starts collapsed. */
@Composable
internal fun infoCardIsCollapsible(): Boolean = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

/**
 * Back button, timer, form-status pill, exercise-info card, calibration prompt and camera error, laid
 * over the camera area. [cameraHeight] is the height of that area, used to cap the bottom stack.
 */
@Composable
internal fun BoxScope.SessionCameraOverlays(
    uiState: ExerciseSessionUiState,
    cameraError: String?,
    cameraHeight: Dp,
    onBack: () -> Unit,
    onRetryCalibration: () -> Unit,
    onUseStandardThresholds: () -> Unit,
    infoCardModifier: Modifier = Modifier
) {
    IconButton(
        onClick = onBack,
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(Spacing.lg)
            .clip(CircleShape)
            .background(CameraScrim)
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = White)
    }

    Card(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(Spacing.lg),
        colors = CardDefaults.cardColors(containerColor = CameraScrim)
    ) {
        Text(
            text = formatDuration(uiState.elapsedSeconds),
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            style = MaterialTheme.typography.bodyLarge,
            color = White,
            fontWeight = FontWeight.Bold
        )
    }

    // pill + info card, together never more than half the camera area (padding included)
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .heightIn(max = cameraHeight * SESSION_INFO_MAX_FRACTION)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        if (showsFormPill(uiState)) {
            FormStatusPill(isGoodForm = uiState.isCorrectForm, coaching = uiState.feedbackText)
        }
        ExerciseInfoCard(uiState = uiState, modifier = infoCardModifier.weight(1f, fill = false))
    }

    if (uiState.isCalibrating) {
        CalibrationOverlay(
            uiState = uiState,
            onRetry = onRetryCalibration,
            onUseStandardThresholds = onUseStandardThresholds,
            // between the Back button / timer above and the info card below, and never taller than that:
            // at large text the prompt scrolls instead of running over them
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = SESSION_CALIBRATION_CLEARANCE)
                .heightIn(max = (cameraHeight - SESSION_CALIBRATION_CLEARANCE * 2).coerceAtLeast(0.dp))
        )
    }

    cameraError?.let { error ->
        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(Spacing.xxl)
                .semantics { liveRegion = LiveRegionMode.Polite },
            colors = CardDefaults.cardColors(containerColor = White)
        ) {
            Text(
                text = sessionErrorText(error),
                modifier = Modifier.padding(Spacing.lg),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** The pill shows while the counter is following the movement (not while calibrating, paused or untracked). */
internal fun showsFormPill(uiState: ExerciseSessionUiState): Boolean =
    uiState.isTrackingSupported && uiState.isActive && !uiState.isPaused && !uiState.isCalibrating

/**
 * Good form or adjust, in words and an icon (a tick, a warning triangle) as well as colour. The
 * "Adjust: ..." carries the counter's correction in the phone's language; when form is
 * good the pill says only "Good form" on screen; a screen reader also gets the coaching sentence
 * ("Good form. Keep going"), so it is heard even while the info card is collapsed. It is told when the
 * sentence really changes, at most once per [COACHING_ANNOUNCE_INTERVAL_MS]. At large text the
 * pill shows a short version of a correction ("Adjust: elbow to your side", three words or so, never cut
 * short at any text size: PillFitTest); the whole sentence is read out and is in the info card.
 */
@Composable
internal fun FormStatusPill(isGoodForm: Boolean, coaching: String, modifier: Modifier = Modifier) {
    val sentence = coachingText(coaching)
    val text = if (isGoodForm) {
        stringResource(R.string.form_good)
    } else {
        stringResource(R.string.form_adjust, pillText(coaching))
    }
    // a screen reader gets the whole sentence, whatever the pill shows
    val spoken = if (isGoodForm) stringResource(R.string.form_good_with, sentence) else stringResource(R.string.form_adjust, sentence)
    val announced = rememberThrottled(spoken, COACHING_ANNOUNCE_INTERVAL_MS)
    Surface(
        modifier = modifier
            .testTag("form_pill")
            // one node for the reader: the throttled sentence, not the icon and the text separately
            .clearAndSetSemantics { liveRegion = LiveRegionMode.Polite; contentDescription = announced },
        shape = StreamShapes.Pill,
        color = CameraScrim
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Icon(
                if (isGoodForm) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isGoodForm) FormGood else FormAdjust,
                modifier = Modifier.size(Spacing.xxl).testTag(if (isGoodForm) "form_icon_good" else "form_icon_adjust")
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis, // never reached: shortSentences are checked to fit at 2.0x
                modifier = Modifier.padding(vertical = Spacing.xs)
            )
        }
    }
}

/**
 * What the exercise is and how it is going, over the camera.
 *
 * Up to 1.3x text everything shows at once: the coaching sentence, the exercise name, the arm to use,
 * the therapist's note, the movement figures and the tracking status. From 1.3x up the card starts
 * collapsed to **one row, "About this exercise"**; tap it to open the rest (the toggle row stays pinned
 * under the open part, which scrolls inside the cap the caller sets: half the camera area).
 *
 * The coaching sentence is announced by the form pill while it shows (see [FormStatusPill]); here it
 * is a live region only when there is no pill (paused, not counted), so it is never read out twice.
 */
@Composable
internal fun ExerciseInfoCard(uiState: ExerciseSessionUiState, modifier: Modifier = Modifier) {
    val collapsible = infoCardIsCollapsible()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val showDetails = !collapsible || expanded
    val coaching = coachingText(uiState.feedbackText)
    val announced = rememberThrottled(coaching, COACHING_ANNOUNCE_INTERVAL_MS)
    val pillAnnounces = showsFormPill(uiState)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("session_info_card"),
        colors = CardDefaults.cardColors(containerColor = CameraScrim)
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.lg)) {
            if (showDetails) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(top = Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    // The pill shows a short version of a correction; the whole sentence is here.
                    Text(
                        text = coaching,
                        style = MaterialTheme.typography.bodyMedium,
                        color = White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .testTag("session_coaching")
                            .semantics {
                                if (!pillAnnounces) liveRegion = LiveRegionMode.Polite
                                contentDescription = if (pillAnnounces) coaching else announced
                            }
                    )
                    ExerciseInfoDetails(uiState)
                }
            }

            if (collapsible) {
                val state = stringResource(if (expanded) R.string.help_faq_expanded else R.string.help_faq_collapsed)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SESSION_TOGGLE_MIN_HEIGHT)
                        .testTag("session_info_toggle")
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .semantics { stateDescription = state },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.session_about),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = White
                    )
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = White
                    )
                }
            } else {
                Box(Modifier.height(Spacing.md))
            }
        }
    }
}

/** Height of the "About this exercise" row: a comfortable touch target. */
internal val SESSION_TOGGLE_MIN_HEIGHT = 48.dp

@Composable
private fun ExerciseInfoDetails(uiState: ExerciseSessionUiState) {
    Text(
        text = uiState.exerciseName,
        style = MaterialTheme.typography.bodyMedium,
        color = White,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    uiState.assignedArm?.let { arm ->
        Text(
            text = stringResource(R.string.session_assigned_arm, armLabel(arm)),
            style = MaterialTheme.typography.bodyMedium,
            color = White,
            textAlign = TextAlign.Center
        )
    }
    uiState.therapistInstructions?.let { instructions ->
        Text(
            text = stringResource(R.string.exercise_from_therapist, instructions),
            style = MaterialTheme.typography.bodyMedium,
            color = White,
            textAlign = TextAlign.Center
        )
    }
    if (uiState.isTrackingSupported) {
        Text(
            text = stringResource(R.string.summary_range, uiState.maxRangeOfMotion.toInt()) + " • " +
                stringResource(R.string.summary_score, uiState.averageAccuracy.toInt()),
            style = MaterialTheme.typography.bodyMedium,
            color = White,
            textAlign = TextAlign.Center
        )
        Text(
            text = trackingStatus(uiState),
            style = MaterialTheme.typography.bodyMedium,
            color = White,
            textAlign = TextAlign.Center
        )
    } else {
        Text(
            text = stringResource(R.string.session_not_counted),
            style = MaterialTheme.typography.bodyMedium,
            color = White,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun armLabel(arm: RepCounter.ArmSide): String =
    stringResource(if (arm == RepCounter.ArmSide.LEFT) R.string.side_left_arm else R.string.side_right_arm)

@Composable
private fun sideAdjective(arm: RepCounter.ArmSide): String =
    stringResource(if (arm == RepCounter.ArmSide.LEFT) R.string.side_left_adj else R.string.side_right_adj)

/** "Counting with standard settings • Watching your left arm • hand seen", in plain words. */
@Composable
private fun trackingStatus(uiState: ExerciseSessionUiState): String {
    val standard = if (uiState.isUncalibrated) stringResource(R.string.session_status_standard) + " • " else ""
    val arm = uiState.assignedArm ?: uiState.trackedArm
    val armStatus = if (arm != null) {
        stringResource(
            R.string.session_status_watching,
            stringResource(if (arm == RepCounter.ArmSide.LEFT) R.string.side_left_arm_lower else R.string.side_right_arm_lower)
        )
    } else {
        stringResource(R.string.session_status_getting_ready)
    }
    val handStatus = when {
        uiState.handDetected && uiState.trackedHandIndex != null -> stringResource(R.string.session_status_hand_seen)
        uiState.assignedArm != null -> stringResource(R.string.session_status_show_hand, sideAdjective(uiState.assignedArm))
        else -> stringResource(R.string.session_status_show_hand_generic)
    }
    return "$standard$armStatus • $handStatus"
}

/** Asks for the starting position, then holds still, over the camera on the scrim. */
@Composable
internal fun CalibrationOverlay(
    uiState: ExerciseSessionUiState,
    onRetry: () -> Unit,
    onUseStandardThresholds: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.padding(horizontal = Spacing.xxl),
        colors = CardDefaults.cardColors(containerColor = CameraScrim)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            when (uiState.calibrationPhase) {
                CalibrationPhase.COUNTDOWN -> {
                    Text(
                        text = coachingText(SessionPhrases.CALIBRATE_START),
                        style = MaterialTheme.typography.bodyLarge,
                        color = White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    // calibration needs the hip in the picture: say so before it starts, not only when it fails
                    Text(
                        text = stringResource(R.string.frame_hint),
                        modifier = Modifier.testTag("calibration_frame_hint"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = White,
                        textAlign = TextAlign.Center
                    )
                    // the count comes last: at large text the prompt scrolls and the sentence matters more than the number
                    Text(
                        text = uiState.calibrationCountdown.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                }
                CalibrationPhase.CAPTURING -> {
                    Text(
                        text = coachingText(SessionPhrases.HOLD_STILL_DOTS),
                        style = MaterialTheme.typography.bodyLarge,
                        color = White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    CircularProgressIndicator(
                        progress = { uiState.calibrationProgress },
                        color = PrimaryBlueLight,
                        modifier = Modifier.size(64.dp)
                    )
                }
                CalibrationPhase.FAILED -> {
                    Text(
                        text = coachingText(uiState.calibrationFailure ?: SessionPhrases.HOLD_STILL),
                        style = MaterialTheme.typography.bodyLarge,
                        color = White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid)
                    ) {
                        Text(stringResource(R.string.action_try_again), color = White)
                    }
                    if (uiState.canUseStandardThresholds) {
                        Text(
                            text = stringResource(R.string.session_calib_hint),
                            color = White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = onUseStandardThresholds, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.session_calib_use_standard), color = White)
                        }
                    }
                }
                CalibrationPhase.NONE, CalibrationPhase.DONE -> Unit
            }
        }
    }
}

/** Room kept above and below the calibration prompt: the Back button and timer on top, the info row below. */
internal val SESSION_CALIBRATION_CLEARANCE = 72.dp
