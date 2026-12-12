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
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
import com.tech.stream.ui.components.ConfirmDialog
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.DeadEndScreen
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.debug.CalDebugOverlay
import com.tech.stream.debug.StreamCal
import com.tech.stream.debug.calDebugToggle
import com.tech.stream.ml.HandLandmarkerHelper
import com.tech.stream.ml.PoseLandmarkerHelper
import com.tech.stream.ml.toProcessedLiveFrame
import com.tech.stream.media.SessionVideoRecorder
import com.tech.stream.ui.components.PoseOverlayCanvas
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.screens.patient.EmergencyCompactMessage
import com.tech.stream.ui.screens.patient.EmergencyNoticeCard
import com.tech.stream.ui.screens.patient.LARGE_FONT_SCALE
import com.tech.stream.ui.theme.CameraScrim
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.Slate700
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.SuccessGreenSolid
import com.tech.stream.ui.theme.PanelDisabledContainer
import com.tech.stream.ui.theme.PanelDisabledContent
import com.tech.stream.util.SafeLog
import com.tech.stream.util.toTrackingMessage
import com.tech.stream.viewmodel.ExerciseSessionUiState
import com.tech.stream.viewmodel.ExerciseSessionViewModel
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes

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
        // At 2x text the disclosure needs its own scroll area; keep both exits on screen.
        Column(
            modifier = Modifier.fillMaxSize().background(Slate50).navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.camera_ask_title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Slate900,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.camera_ask_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Slate700,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(16.dp))
            StreamButton(
                text = stringResource(R.string.camera_ask_button),
                onClick = onAllow,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            StreamButton(
                text = stringResource(R.string.action_go_back),
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Secondary
            )
        }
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
    val currentVideoRequested by rememberUpdatedState(uiState.videoOptedIn)
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val disposed = remember { AtomicBoolean(false) }
    val poseHelperRef = remember { arrayOfNulls<PoseLandmarkerHelper>(1) }

    var poseResult by remember { mutableStateOf<PoseLandmarkerResult?>(null) }
    var handResult by remember { mutableStateOf<HandLandmarkerResult?>(null) }
    var imageWidth by remember { mutableIntStateOf(1) }
    var imageHeight by remember { mutableIntStateOf(1) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val poseListener = remember {
        object : PoseLandmarkerHelper.PoseLandmarkerListener {
                override fun onResults(
                    result: PoseLandmarkerResult,
                    frameHeight: Int,
                    frameWidth: Int
                ) {
                    if (disposed.get()) return
                    StreamCal.onPoseResult(result)
                    poseResult = result
                    imageHeight = frameHeight
                    imageWidth = frameWidth
                    cameraError = null
                    val landmarks = result.landmarks().firstOrNull()
                    if (landmarks != null) {
                        sessionViewModel.recordPoseSample(landmarks, result.timestampMs())
                        sessionViewModel.processLandmarks(landmarks, handResult, result.timestampMs())
                    }
                }

                override fun onError(error: String) {
                    if (disposed.get()) return
                    cameraError = error
                    sessionViewModel.setError(error)
                }
            }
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
                    if (disposed.get()) return
                    StreamCal.onHandResult(result)
                    handResult = result
                    cameraError = null
                }

                override fun onError(error: String) {
                    if (disposed.get()) return
                    Log.e("ExerciseSession", error)
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            disposed.set(true)
            sessionViewModel.disposeReplayCapture()
            sessionViewModel.disposeVideoCapture()
            cameraProvider?.unbindAll()
            cameraExecutor.execute {
                poseHelperRef[0]?.close()
                poseHelperRef[0] = null
                handLandmarkerHelper.close()
            }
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

    // Dialog state only: whether each question is open. Nothing is decided here beyond asking first.
    var showLeaveConfirm by rememberSaveable { mutableStateOf(false) }
    var showFinishConfirm by rememberSaveable { mutableStateOf(false) }
    val askBeforeLeaving = leaveNeedsConfirm(uiState)
    val requestLeave = { if (askBeforeLeaving) showLeaveConfirm = true else onNavigateBack() }
    BackHandler(enabled = askBeforeLeaving) { showLeaveConfirm = true }

    // Hide / show of the demo: one state for the get-ready card and the control panel.
    val demoState = rememberSessionDemoState()

    SessionScreenLayout(
        uiState = uiState,
        demoState = demoState,
        onContinueAfterReplayFailure = sessionViewModel::continueAfterReplayFailure,
        onTogglePause = {
            if (uiState.isPaused) sessionViewModel.resumeSession()
            else sessionViewModel.pauseSession()
        },
        onFinish = {
            if (finishNeedsConfirm(uiState)) showFinishConfirm = true
            else sessionViewModel.completeSession()
        }
    ) {
        val cameraHeight = maxHeight
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    if (disposed.get()) return@addListener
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
                                if (currentActive && !disposed.get()) {
                                    try {
                                        val poseLandmarkerHelper = poseHelperRef[0]
                                            ?: PoseLandmarkerHelper(ctx, poseListener).also { poseHelperRef[0] = it }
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

                    resolvedCameraProvider.unbindAll()
                    if (currentVideoRequested) {
                        try {
                            val video = SessionVideoRecorder(ctx.applicationContext)
                            resolvedCameraProvider.bindToLifecycle(
                                lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA,
                                preview, imageAnalyzer, video.videoCapture
                            )
                            sessionViewModel.attachVideoRecorder(video)
                        } catch (error: Exception) {
                            SafeLog.warn("ExerciseSession", "video and tracking cannot bind together", error)
                            resolvedCameraProvider.unbindAll()
                            sessionViewModel.attachVideoRecorder(null)
                            try {
                                resolvedCameraProvider.bindToLifecycle(
                                    lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, imageAnalyzer
                                )
                            } catch (trackingError: Exception) {
                                SafeLog.warn("ExerciseSession", "camera start failed", trackingError)
                                cameraError = trackingError.toTrackingMessage()
                            }
                        }
                    } else {
                        try {
                            resolvedCameraProvider.bindToLifecycle(
                                lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, imageAnalyzer
                            )
                        } catch (error: Exception) {
                            SafeLog.warn("ExerciseSession", "camera start failed", error)
                            cameraError = error.toTrackingMessage()
                        }
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Same crop and mirror as the preview underneath; the frame size is the size of the frame the
        // models actually analysed (reported with each result), never an assumed 640 x 480.
        PoseOverlayCanvas(
            result = poseResult,
            handResult = handResult,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            isGoodForm = uiState.isCorrectForm,
            trackedArm = uiState.trackedArm,
            trackedHandIndex = uiState.trackedHandIndex,
            mirrored = true,
            modifier = Modifier.fillMaxSize()
        )

        SessionCameraOverlays(
            uiState = uiState,
            cameraError = cameraError,
            cameraHeight = cameraHeight,
            onBack = requestLeave,
            onRetryCalibration = sessionViewModel::retryCalibration,
            onUseStandardThresholds = sessionViewModel::continueWithStandardThresholds,
            infoCardModifier = Modifier.calDebugToggle(),
            demoState = demoState
        )

        CalDebugOverlay(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = SESSION_BANNER_TOP_OFFSET)
        )
    }

    SessionConfirmDialogs(
        uiState = uiState,
        showLeave = showLeaveConfirm,
        showFinish = showFinishConfirm,
        onLeave = {
            showLeaveConfirm = false
            onNavigateBack()
        },
        onStay = { showLeaveConfirm = false },
        onEnd = {
            showFinishConfirm = false
            sessionViewModel.completeSession()
        },
        onKeepGoing = { showFinishConfirm = false }
    )
}

/**
 * The two questions: leaving mid-session ("won't be saved") and finishing before the rep goal ("You did
 * X of Y reps"). A question only shows while it still applies to the current state, so a dialog left
 * open when the state moves on (the goal is reached, the save starts) goes away by itself.
 */
@Composable
internal fun SessionConfirmDialogs(
    uiState: ExerciseSessionUiState,
    showLeave: Boolean,
    showFinish: Boolean,
    onLeave: () -> Unit,
    onStay: () -> Unit,
    onEnd: () -> Unit,
    onKeepGoing: () -> Unit
) {
    if (showLeave && leaveNeedsConfirm(uiState)) {
        ConfirmDialog(
            icon = StreamIcons.LogOut,
            title = stringResource(R.string.leave_title),
            message = stringResource(R.string.leave_message),
            confirmLabel = stringResource(R.string.leave_confirm),
            onConfirm = onLeave,
            onDismiss = onStay,
            dismissLabel = stringResource(R.string.leave_stay)
        )
    }
    if (showFinish && finishNeedsConfirm(uiState)) {
        ConfirmDialog(
            icon = StreamIcons.Stop,
            title = stringResource(R.string.finish_title),
            message = stringResource(R.string.finish_message, uiState.repsCompleted, uiState.targetReps),
            confirmLabel = stringResource(R.string.finish_confirm),
            onConfirm = onEnd,
            onDismiss = onKeepGoing,
            dismissLabel = stringResource(R.string.leave_stay),
            destructive = false
        )
    }
}

/**
 * Whether Back needs a question first: a session is under way (started, not being saved, not
 * finished). Leaving then saves nothing: the session row stays "in progress" on the server and the
 * reps and scores so far are discarded, which is what the dialog says. Before the session has started
 * or while it is being saved there is nothing to lose (or the save is already under way), so Back just goes.
 */
internal fun leaveNeedsConfirm(uiState: ExerciseSessionUiState): Boolean =
    uiState.sessionId != null && !uiState.isStarting && !uiState.isPersisting &&
        !uiState.isCompleted && !uiState.replaySaveFailed && !uiState.videoSaveFailed

/**
 * Whether Finish needs a question first: only when reps are counted automatically and the goal is not
 * reached yet. At or past the goal, and for exercises that are not counted, Finish ends the session
 * straight away (there is no goal the app can tell you have missed).
 */
internal fun finishNeedsConfirm(uiState: ExerciseSessionUiState): Boolean =
    uiState.isTrackingSupported && uiState.repsCompleted < uiState.targetReps

/** The panel never takes more than this share of the screen, so the camera keeps at least 40%. */
internal const val SESSION_PANEL_MAX_FRACTION = 0.6f

/** Banners start this far from the top of the camera area, clearing the Back button and the timer. */
internal val SESSION_BANNER_TOP_OFFSET = 72.dp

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
    demoState: SessionDemoState = rememberSessionDemoState(),
    replayControl: (@Composable () -> Unit)? = null,
    onContinueAfterReplayFailure: () -> Unit = {},
    modifier: Modifier = Modifier,
    camera: @Composable BoxWithConstraintsScope.() -> Unit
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
                    onContinueAfterReplayFailure = onContinueAfterReplayFailure,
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
                demoState = demoState,
                replayControl = replayControl,
                modifier = Modifier.heightIn(max = maxPanelHeight)
            )
        }
    }
}

/** "Preparing / Saving session..." and the error message, over the camera on a dark scrim. */
@Composable
private fun SessionBanners(
    uiState: ExerciseSessionUiState,
    onContinueAfterReplayFailure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val busy = uiState.isStarting || uiState.isPersisting
    val error = uiState.error
    val scrollState = rememberScrollState()
    if (!busy && error == null && !uiState.replaySaveFailed && !uiState.videoSaveFailed && !uiState.videoUnsupported) return

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("session_banners")
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            if (busy) {
                BannerCard {
                    CircularProgressIndicator(color = White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(if (uiState.isPersisting) R.string.session_saving else R.string.session_preparing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = White
                    )
                }
            }
            if (error != null) {
                BannerCard {
                    // The icon means the message is not carried by colour alone.
                    Icon(StreamIcons.Warning, contentDescription = null, tint = ErrorRedLight)
                    Text(text = sessionErrorText(error), style = MaterialTheme.typography.bodyMedium, color = White)
                }
            }
            if (uiState.replaySaveFailed) {
                BannerCard {
                    Icon(StreamIcons.Warning, contentDescription = null, tint = ErrorRedLight)
                    Text(stringResource(R.string.replay_not_saved), style = MaterialTheme.typography.bodyMedium, color = White)
                }
            }
            if (uiState.videoSaveFailed) {
                BannerCard {
                    Icon(StreamIcons.Warning, contentDescription = null, tint = ErrorRedLight)
                    Text(stringResource(R.string.video_not_saved), style = MaterialTheme.typography.bodyMedium, color = White)
                }
            }
            if (uiState.replaySaveFailed || uiState.videoSaveFailed) {
                BannerCard {
                    Button(onClick = onContinueAfterReplayFailure, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.replay_continue))
                    }
                }
            }
            if (uiState.videoUnsupported) {
                BannerCard {
                    Icon(StreamIcons.Warning, contentDescription = null, tint = ErrorRedLight)
                    Text(stringResource(R.string.video_unsupported), style = MaterialTheme.typography.bodyMedium, color = White)
                }
            }
        }
        // More below than fits: the bottom edge fades out, so it reads as "scroll for more".
        if (scrollState.canScrollForward) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(SESSION_BANNER_FADE_HEIGHT)
                    .testTag("session_banners_fade")
                    .background(Brush.verticalGradient(listOf(Color.Transparent, CameraScrim)))
            )
        }
    }
}

/** Height of the fade at the bottom edge of a banner list that scrolls. */
internal val SESSION_BANNER_FADE_HEIGHT = 28.dp

@Composable
private fun BannerCard(content: @Composable RowScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = CameraScrim)
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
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
    demoState: SessionDemoState = rememberSessionDemoState(),
    replayControl: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        colors = CardDefaults.cardColors(containerColor = Slate900)
    ) {
        Column(modifier = Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            // Takes only the room left above the buttons, and scrolls if there is more than that.
            val demoAddress = sessionDemoAddress(uiState.demoUrl)
            val repsPhase = !uiState.isCalibrating
            if (demoAddress == null) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    PanelNotices()
                    RepCounterContent(uiState)
                    replayControl?.invoke()
                }
            } else if (repsPhase && demoState.repsVisible) {
                // Shown by the patient: the picture goes under the counter and the panel grows by it.
                BoxWithConstraints(modifier = Modifier.weight(1f, fill = false)) {
                    val scrollAreaMax = maxHeight
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        DemoBelowContent(
                            viewportMax = scrollAreaMax,
                            gap = Spacing.md,
                            minBlockHeight = GET_READY_DEMO_MIN_PICTURE,
                            content = { DemoPanelTop(uiState, demoState, showButton = true) },
                            demo = {
                                RepsDemoPicture(
                                    demoUrl = demoAddress,
                                    exerciseName = uiState.exerciseName,
                                    playing = sessionDemoPlaying(uiState.isPaused)
                                )
                            }
                        )
                        replayControl?.invoke()
                    }
                }
            } else {
                // Same height in get-ready and in the reps (the button's row is reserved in both), so the
                // camera does not resize when the reps start.
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    DemoPanelTop(uiState, demoState, showButton = repsPhase)
                    replayControl?.invoke()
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
internal fun ReplayOptInControl(uiState: ExerciseSessionUiState, onConsentChanged: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                text = stringResource(R.string.replay_opt_in),
                style = MaterialTheme.typography.bodyLarge,
                color = White,
                modifier = Modifier.weight(1f)
            )
            val label = stringResource(R.string.replay_opt_in)
            Switch(
                checked = uiState.replayOptedIn,
                onCheckedChange = onConsentChanged,
                enabled = uiState.sessionId != null && !uiState.isPersisting,
                modifier = Modifier.semantics { contentDescription = label }.testTag("session_replay_opt_in")
            )
        }
        Text(
            text = stringResource(R.string.replay_disclosure),
            style = MaterialTheme.typography.bodySmall,
            color = White
        )
    }
}

/**
 * The panel's upper part for an exercise with a demo: the safety card, then the rep counter with the
 * Show / Hide demo button beside it (under it at large text sizes). [showButton] false (while getting
 * ready, the demo is in the card over the camera) keeps the same room empty, so the panel has the same
 * height in both phases.
 */
@Composable
private fun DemoPanelTop(uiState: ExerciseSessionUiState, demoState: SessionDemoState, showButton: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        PanelNotices()
        val button: @Composable () -> Unit = {
            DemoVisibilityButton(demoState.repsVisible, "session_demo", demoState::toggleReps)
        }
        if (isLargeText()) {
            RepCounterContent(uiState)
            if (showButton) button() else Spacer(Modifier.height(DEMO_BUTTON_MIN_HEIGHT))
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = DEMO_BUTTON_MIN_HEIGHT),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f, fill = false)) { RepCounterContent(uiState) }
                Spacer(Modifier.weight(1f))
                if (showButton) button()
            }
        }
    }
}

/**
 * Always visible while exercising: stop if it hurts, and a one-tap way to the dialer.
 * At the top of the panel, away from Pause/Finish, so it is not hit by accident.
 * At large font sizes it shrinks to one sentence plus the button (never hidden).
 */
@Composable
private fun PanelNotices() {
    EmergencyNoticeCard(
        compact = true,
        compactMessage = EmergencyCompactMessage.PAIN,
        collapseAtLargeFonts = true
    )
}

@Composable
private fun RepCounterContent(uiState: ExerciseSessionUiState) {
    if (uiState.isTrackingSupported) {
        // The big number. A polite live region: the screen reader says "4 of 10 reps done"
        // when a rep is counted, without interrupting whatever it is reading.
        val repsDescription = stringResource(R.string.session_reps_desc, uiState.repsCompleted, uiState.targetReps)
        Text(
            text = stringResource(R.string.session_reps, uiState.repsCompleted, uiState.targetReps),
            modifier = Modifier
                .testTag("session_rep_counter")
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = repsDescription
                },
            style = MaterialTheme.typography.headlineLarge,
            color = White,
            fontWeight = FontWeight.Bold
        )
    } else {
        Column {
            Text(
                text = stringResource(R.string.session_target_untracked, uiState.targetSets, uiState.targetReps),
                // already large at big text sizes, so a step smaller there keeps it on screen
                style = if (isLargeText()) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                color = White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.session_untracked_help),
                style = MaterialTheme.typography.bodyMedium,
                color = White
            )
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
        shape = StreamShapes.Medium
    ) {
        Icon(
            if (uiState.isPaused) StreamIcons.Play else StreamIcons.Pause,
            contentDescription = null
        )
        Text(stringResource(if (uiState.isPaused) R.string.session_resume else R.string.session_pause))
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
        shape = StreamShapes.Medium
    ) {
        Icon(StreamIcons.Stop, contentDescription = null)
        Text(text = stringResource(if (uiState.isPersisting) R.string.session_saving_button else R.string.session_finish))
    }
}

fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "%02d:%02d".format(minutes, remainingSeconds)
}
