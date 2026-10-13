package com.tech.stream.ui.screens.session

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.tech.stream.R
import com.tech.stream.ui.components.DeadEndScreen
import com.tech.stream.debug.CalDebugOverlay
import com.tech.stream.debug.StreamCal
import com.tech.stream.debug.calDebugToggle
import com.tech.stream.ml.HandLandmarkerHelper
import com.tech.stream.ml.PoseLandmarkerHelper
import com.tech.stream.ml.RepCounter
import com.tech.stream.ml.toProcessedLiveFrame
import com.tech.stream.ui.components.PoseOverlayCanvas
import com.tech.stream.ui.screens.patient.EmergencyCompactMessage
import com.tech.stream.ui.screens.patient.EmergencyNoticeCard
import com.tech.stream.ui.screens.patient.LARGE_FONT_SCALE
import com.tech.stream.ui.theme.Black
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueLight
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.SuccessGreenSolid
import com.tech.stream.ui.theme.PanelDisabledContainer
import com.tech.stream.ui.theme.PanelDisabledContent
import com.tech.stream.util.SafeLog
import com.tech.stream.util.toTrackingMessage
import com.tech.stream.viewmodel.CalibrationPhase
import com.tech.stream.viewmodel.ExerciseSessionUiState
import com.tech.stream.viewmodel.ExerciseSessionViewModel
import java.util.concurrent.Executors

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ExerciseSessionScreen(
    onNavigateBack: () -> Unit,
    onSessionEnd: () -> Unit,
    sessionViewModel: ExerciseSessionViewModel = viewModel()
) {
    // Presentation-only: remembers that the system dialog has already been shown, so a refusal that
    // can no longer show it again ("Don't ask again") is told apart from a first visit.
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA) { askedOnce = true }
    val context = LocalContext.current

    when {
        cameraPermissionState.status.isGranted -> {
            ExerciseSessionContent(
                onNavigateBack = onNavigateBack,
                onSessionEnd = onSessionEnd,
                sessionViewModel = sessionViewModel
            )
        }

        else -> {
            val blocked = askedOnce && !cameraPermissionState.status.shouldShowRationale
            CameraPermissionContent(
                blocked = blocked,
                onAllow = { cameraPermissionState.launchPermissionRequest() },
                onOpenSettings = { openAppSettings(context) },
                onNavigateBack = onNavigateBack
            )
        }
    }
}

/**
 * The camera is needed to exercise. [blocked] = the phone will no longer show the permission
 * dialog, so the only way forward is the app's settings page (with plain steps to follow).
 */
@Composable
internal fun CameraPermissionContent(
    blocked: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateBack: () -> Unit
) {
    if (blocked) {
        DeadEndScreen(
            title = stringResource(R.string.camera_blocked_title),
            message = stringResource(R.string.camera_blocked_message),
            primaryLabel = stringResource(R.string.camera_open_settings),
            onPrimary = onOpenSettings,
            onBack = onNavigateBack,
            extra = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        R.string.camera_blocked_step_1,
                        R.string.camera_blocked_step_2,
                        R.string.camera_blocked_step_3,
                        R.string.camera_blocked_step_4
                    ).forEachIndexed { index, step ->
                        Text(
                            text = "${index + 1}. ${stringResource(step)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Slate900
                        )
                    }
                }
            }
        )
    } else {
        DeadEndScreen(
            title = stringResource(R.string.camera_ask_title),
            message = stringResource(R.string.camera_ask_message),
            primaryLabel = stringResource(R.string.camera_ask_button),
            onPrimary = onAllow,
            onBack = onNavigateBack
        )
    }
}

/** Opens this app's page in the phone's Settings (where the camera permission can be switched on). */
fun appSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

private fun openAppSettings(context: Context) {
    val intent = appSettingsIntent(context.packageName).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (notFound: ActivityNotFoundException) {
        Toast.makeText(context, R.string.camera_settings_unavailable, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun ExerciseSessionContent(
    onNavigateBack: () -> Unit,
    onSessionEnd: () -> Unit,
    sessionViewModel: ExerciseSessionViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val currentActive by rememberUpdatedState(uiState.isActive && !uiState.isPaused)
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    var poseResult by remember { mutableStateOf<PoseLandmarkerResult?>(null) }
    var handResult by remember { mutableStateOf<HandLandmarkerResult?>(null) }
    var imageWidth by remember { mutableIntStateOf(1) }
    var imageHeight by remember { mutableIntStateOf(1) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val poseLandmarkerHelper = remember {
        PoseLandmarkerHelper(
            context = context,
            listener = object : PoseLandmarkerHelper.PoseLandmarkerListener {
                override fun onResults(
                    result: PoseLandmarkerResult,
                    frameHeight: Int,
                    frameWidth: Int
                ) {
                    StreamCal.onPoseResult(result)
                    poseResult = result
                    imageHeight = frameHeight
                    imageWidth = frameWidth
                    cameraError = null
                    val landmarks = result.landmarks().firstOrNull()
                    if (landmarks != null) {
                        sessionViewModel.processLandmarks(landmarks, handResult)
                    }
                }

                override fun onError(error: String) {
                    cameraError = error
                    sessionViewModel.setError(error)
                }
            }
        )
    }

    val handLandmarkerHelper = remember {
        HandLandmarkerHelper(
            context = context,
            listener = object : HandLandmarkerHelper.HandLandmarkerListener {
                override fun onResults(
                    result: HandLandmarkerResult,
                    imageHeight: Int,
                    imageWidth: Int
                ) {
                    StreamCal.onHandResult(result)
                    handResult = result
                    cameraError = null
                }

                override fun onError(error: String) {
                    Log.e("ExerciseSession", error)
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraProvider?.unbindAll()
            poseLandmarkerHelper.close()
            handLandmarkerHelper.close()
            cameraExecutor.shutdown()
        }
    }

    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) onSessionEnd()
    }

    if (uiState.sessionId == null && !uiState.isStarting) {
        DeadEndScreen(
            title = stringResource(R.string.session_no_active_title),
            message = stringResource(R.string.session_no_active_message),
            onBack = onNavigateBack
        )
        return
    }

    SessionScreenLayout(
        uiState = uiState,
        onTogglePause = {
            if (uiState.isPaused) sessionViewModel.resumeSession()
            else sessionViewModel.pauseSession()
        },
        onFinish = { sessionViewModel.completeSession() }
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val resolvedCameraProvider = cameraProviderFuture.get()
                    cameraProvider = resolvedCameraProvider
                    // Lens of the selector bound below (CameraSelector.DEFAULT_FRONT_CAMERA).
                    StreamCal.onCameraSelector(
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        resolvedCameraProvider.availableCameraInfos
                    )

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalyzer = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                if (currentActive) {
                                    try {
                                        val processedFrame = imageProxy.toProcessedLiveFrame()
                                        poseLandmarkerHelper.detectLiveStream(
                                            processedFrame.mpImage,
                                            processedFrame.timestampMs
                                        )
                                        handLandmarkerHelper.detectLiveStream(
                                            processedFrame.mpImage,
                                            processedFrame.timestampMs
                                        )
                                    } catch (error: Exception) {
                                        SafeLog.warn("ExerciseSession", "frame analysis failed", error)
                                        cameraError = error.toTrackingMessage()
                                    } finally {
                                        imageProxy.close()
                                    }
                                } else {
                                    imageProxy.close()
                                }
                            }
                        }

                    try {
                        resolvedCameraProvider.unbindAll()
                        resolvedCameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            imageAnalyzer
                        )
                    } catch (error: Exception) {
                        SafeLog.warn("ExerciseSession", "camera start failed", error)
                        cameraError = error.toTrackingMessage()
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        PoseOverlayCanvas(
            result = poseResult,
            handResult = handResult,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            isGoodForm = uiState.isCorrectForm,
            trackedArm = uiState.trackedArm,
            trackedHandIndex = uiState.trackedHandIndex,
            modifier = Modifier.fillMaxSize()
        )

        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .clip(CircleShape)
                .background(Black.copy(alpha = 0.45f))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = White)
        }

        Card(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = Black.copy(alpha = 0.45f))
        ) {
            Text(
                text = formatDuration(uiState.elapsedSeconds),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                color = White,
                fontWeight = FontWeight.Bold
            )
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
                .calDebugToggle(),
            colors = CardDefaults.cardColors(containerColor = Black.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(uiState.exerciseName, color = White, fontWeight = FontWeight.Bold)
                uiState.assignedArm?.let { assignedArm ->
                    Text(
                        text = "Assigned focus: ${assignedArm.displayLabel()}",
                        color = White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
                uiState.therapistInstructions?.let { instructions ->
                    Text(
                        text = "Therapist: $instructions",
                        color = White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
                Text(uiState.feedbackText, color = White, textAlign = TextAlign.Center)
                if (uiState.isTrackingSupported) {
                    Text(
                        text = "ROM ${uiState.maxRangeOfMotion.toInt()}° • Accuracy ${uiState.averageAccuracy.toInt()}%",
                        color = White
                    )
                    Text(
                        text = buildTrackingStatus(uiState),
                        color = White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "Not tracked automatically",
                        color = White.copy(alpha = 0.55f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (uiState.isCalibrating) {
            CalibrationOverlay(
                uiState = uiState,
                onRetry = sessionViewModel::retryCalibration,
                onUseStandardThresholds = sessionViewModel::continueWithStandardThresholds,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        CalDebugOverlay(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 72.dp)
        )

        cameraError?.let { error ->
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = error,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** The panel never takes more than this share of the screen, so the camera keeps at least 40%. */
internal const val SESSION_PANEL_MAX_FRACTION = 0.6f

/** Banners start this far from the top of the camera area, clearing the Back button and the timer. */
internal val SESSION_BANNER_TOP_OFFSET = 72.dp

/** Opacity of the dark box behind banners drawn over the camera (at least 75%, so text stays readable). */
internal const val SESSION_BANNER_SCRIM_ALPHA = 0.8f

/**
 * Camera on top, control panel underneath.
 *
 * - The panel may take at most [SESSION_PANEL_MAX_FRACTION] of the height; the camera gets the rest
 *   (so it is always at least 40%). Whatever does not fit above Pause/Finish scrolls inside the panel.
 * - Pause and Finish are pinned to the bottom of the panel and are always fully visible.
 * - "Preparing / Saving" and error banners are drawn over the camera area, not inside the panel.
 *
 * [camera] is the live preview and its overlays. Layout only: no state or logic lives here.
 */
@Composable
internal fun SessionScreenLayout(
    uiState: ExerciseSessionUiState,
    onTogglePause: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    camera: @Composable BoxScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val maxPanelHeight = maxHeight * SESSION_PANEL_MAX_FRACTION
        Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                camera()
                // Starts below the Back button and the timer; capped to what is left of the camera
                // area so it can never run past it (it scrolls if the text needs more room).
                SessionBanners(
                    uiState = uiState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = 16.dp, top = SESSION_BANNER_TOP_OFFSET, end = 16.dp, bottom = 8.dp)
                        .heightIn(max = (maxHeight - SESSION_BANNER_TOP_OFFSET - 8.dp).coerceAtLeast(0.dp))
                )
            }
            SessionControlPanel(
                uiState = uiState,
                onTogglePause = onTogglePause,
                onFinish = onFinish,
                modifier = Modifier.heightIn(max = maxPanelHeight)
            )
        }
    }
}

/** "Preparing / Saving session..." and the error message, over the camera on a dark scrim. */
@Composable
private fun SessionBanners(uiState: ExerciseSessionUiState, modifier: Modifier = Modifier) {
    val busy = uiState.isStarting || uiState.isPersisting
    val error = uiState.error
    val scrollState = rememberScrollState()
    if (!busy && error == null) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("session_banners")
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (busy) {
            BannerCard {
                CircularProgressIndicator(color = White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Text(
                    text = if (uiState.isPersisting) "Saving session..." else "Preparing session...",
                    color = White
                )
            }
        }
        if (error != null) {
            BannerCard {
                // The icon means the message is not carried by colour alone.
                Icon(Icons.Default.Warning, contentDescription = null, tint = ErrorRedLight)
                Text(text = error, color = White)
            }
        }
    }
}

@Composable
private fun BannerCard(content: @Composable RowScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = Black.copy(alpha = SESSION_BANNER_SCRIM_ALPHA))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * The dark control panel under the camera: emergency strip, rep counter, Pause and Finish.
 *
 * Pause and Finish are pinned to the bottom. Everything above them scrolls if the panel has been
 * capped (see [SessionScreenLayout]); callers must pass a bounded height via [modifier].
 */
@Composable
internal fun SessionControlPanel(
    uiState: ExerciseSessionUiState,
    onTogglePause: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        colors = CardDefaults.cardColors(containerColor = Slate900)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Takes only the room left above the buttons, and scrolls if there is more than that.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Always visible while exercising: stop if it hurts, and a one-tap way to the dialer.
                // At the top of the panel, away from Pause/Finish, so it is not hit by accident.
                // At large font sizes it shrinks to one sentence plus the button (never hidden).
                EmergencyNoticeCard(
                    compact = true,
                    compactMessage = EmergencyCompactMessage.PAIN,
                    collapseAtLargeFonts = true
                )

                if (uiState.isTrackingSupported) {
                    Text(
                        text = "${uiState.repsCompleted} / ${uiState.targetReps} reps",
                        style = MaterialTheme.typography.headlineMedium,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Column {
                        Text(
                            text = "Target: ${uiState.targetSets} sets × ${uiState.targetReps} reps",
                            style = MaterialTheme.typography.headlineSmall,
                            color = White.copy(alpha = 0.45f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Automatic rep counting isn't available for this exercise yet. " +
                                "Follow the instructions and pace yourself.",
                            style = MaterialTheme.typography.bodySmall,
                            color = White.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // Side by side normally; stacked full-width at large font sizes, where a long label
            // ("Saving...") no longer fits in half the width. Pinned to the bottom either way.
            if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PauseButton(uiState, onTogglePause, Modifier.fillMaxWidth())
                    FinishButton(uiState, onFinish, Modifier.fillMaxWidth())
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PauseButton(uiState, onTogglePause, Modifier.weight(1f))
                    FinishButton(uiState, onFinish, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PauseButton(uiState: ExerciseSessionUiState, onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onClick,
        enabled = !uiState.isStarting && !uiState.isPersisting && !uiState.isCalibrating,
        modifier = modifier.heightIn(min = 52.dp).testTag("session_pause"),
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryBlueSolid,
            contentColor = White,
            disabledContainerColor = PanelDisabledContainer,
            disabledContentColor = PanelDisabledContent
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(
            if (uiState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
            contentDescription = null
        )
        Text(if (uiState.isPaused) "Resume" else "Pause")
    }
}

@Composable
private fun FinishButton(uiState: ExerciseSessionUiState, onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onClick,
        enabled = !uiState.isStarting && !uiState.isPersisting && uiState.sessionId != null,
        modifier = modifier.heightIn(min = 52.dp).testTag("session_finish"),
        colors = ButtonDefaults.buttonColors(
            containerColor = SuccessGreenSolid,
            contentColor = White,
            disabledContainerColor = PanelDisabledContainer,
            disabledContentColor = PanelDisabledContent
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Default.Stop, contentDescription = null)
        Text(text = if (uiState.isPersisting) "Saving..." else "Finish")
    }
}

fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "%02d:%02d".format(minutes, remainingSeconds)
}

@Composable
private fun CalibrationOverlay(
    uiState: ExerciseSessionUiState,
    onRetry: () -> Unit,
    onUseStandardThresholds: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.padding(24.dp),
        colors = CardDefaults.cardColors(containerColor = Black.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.calibrationPhase) {
                CalibrationPhase.COUNTDOWN -> {
                    Text(
                        text = "Get into your starting position",
                        color = White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = uiState.calibrationCountdown.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                }
                CalibrationPhase.CAPTURING -> {
                    Text(
                        text = "Hold still...",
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
                        text = uiState.calibrationFailure ?: "Hold still",
                        color = White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid)
                    ) {
                        Text("Retry", color = White)
                    }
                    if (uiState.canUseStandardThresholds) {
                        Text(
                            text = "Still not working? You can continue without calibration, " +
                                "but rep counting will be less accurate.",
                            color = White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = onUseStandardThresholds) {
                            Text("Continue with standard thresholds", color = White)
                        }
                    }
                }
                CalibrationPhase.NONE, CalibrationPhase.DONE -> Unit
            }
        }
    }
}

private fun buildTrackingStatus(uiState: ExerciseSessionUiState): String {
    val calibrationStatus = if (uiState.isUncalibrated) "Uncalibrated \u2022 " else ""
    return calibrationStatus + buildArmAndHandStatus(uiState)
}

private fun buildArmAndHandStatus(uiState: ExerciseSessionUiState): String {
    val armStatus = when {
        uiState.assignedArm != null -> "Tracking ${uiState.assignedArm.displayLabel()}"
        uiState.trackedArm != null -> "Tracking ${uiState.trackedArm.displayLabel()}"
        else -> "Waiting to lock onto your movement"
    }
    val handStatus = when {
        uiState.handDetected && uiState.trackedHandIndex != null -> "hand detected"
        uiState.assignedArm != null -> "looking for ${uiState.assignedArm.displayName()} hand"
        else -> "looking for hand landmarks"
    }
    return "$armStatus • $handStatus"
}

private fun RepCounter.ArmSide.displayLabel(): String {
    return if (this == RepCounter.ArmSide.LEFT) "Left arm" else "Right arm"
}

private fun RepCounter.ArmSide.displayName(): String {
    return if (this == RepCounter.ArmSide.LEFT) "left" else "right"
}
