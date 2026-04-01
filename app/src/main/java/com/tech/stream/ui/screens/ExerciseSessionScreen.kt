package com.tech.stream.ui.screens.session

import android.Manifest
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.tech.stream.ml.PoseLandmarkerHelper
import com.tech.stream.ml.RepCounter
import com.tech.stream.ui.components.PoseOverlayCanvas
import com.tech.stream.ui.theme.*
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.LocalLifecycleOwner

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ExerciseSessionScreen(
    exerciseName: String = "Elbow Flexion",   // ✅ ADD
    onNavigateBack: () -> Unit,
    onSessionEnd: (reps: Int, duration: Int) -> Unit
) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    when {
        cameraPermissionState.status.isGranted -> {
            ExerciseSessionContent(
                exerciseName = exerciseName,              // ✅ ADD
                onNavigateBack = onNavigateBack,
                onSessionEnd = onSessionEnd
            )
        }
        cameraPermissionState.status.shouldShowRationale -> {
            CameraPermissionRationale(
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                onNavigateBack = onNavigateBack
            )
        }
        else -> {
            CameraPermissionRequest(
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                onNavigateBack = onNavigateBack
            )
        }
    }
}

// ── Permission First Request ──────────────────────────────────────────
@Composable
fun CameraPermissionRequest(
    onRequestPermission: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Slate50),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .clip(CircleShape)
                .background(White)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Slate700)
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(colors = listOf(Blue100, Blue50))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CameraAlt, contentDescription = null,
                        tint = PrimaryBlue, modifier = Modifier.size(40.dp)
                    )
                }

                Text(
                    "Camera Access Needed",
                    style = MaterialTheme.typography.titleLarge,
                    color = Slate900, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "STREAM uses your camera to track your movements and provide real-time feedback during rehabilitation exercises.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600, textAlign = TextAlign.Center, lineHeight = 22.sp
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PermissionFeatureRow(Icons.Default.Accessibility, "AI pose detection for movement analysis")
                    PermissionFeatureRow(Icons.Default.Speed, "Real-time rep counting and form scoring")
                    PermissionFeatureRow(Icons.Default.Lock, "Video never stored or transmitted")
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null,
                        tint = White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Allow Camera Access", color = White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = onNavigateBack) {
                    Text("Not now", color = Slate400, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ── Rationale ─────────────────────────────────────────────────────────
@Composable
fun CameraPermissionRationale(
    onRequestPermission: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Slate50),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .clip(CircleShape)
                .background(White)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Slate700)
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(80.dp).clip(CircleShape)
                        .background(WarningOrangeLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null,
                        tint = WarningOrange, modifier = Modifier.size(40.dp))
                }
                Text("Camera Permission Required",
                    style = MaterialTheme.typography.titleLarge,
                    color = Slate900, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center)
                Text("You previously denied camera access. STREAM cannot track your exercises without it. Please allow camera access to continue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600, textAlign = TextAlign.Center, lineHeight = 22.sp)
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WarningOrange)
                ) {
                    Text("Grant Permission", color = White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = onNavigateBack) {
                    Text("Go back", color = Slate400, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ── Permission Feature Row ────────────────────────────────────────────
@Composable
fun PermissionFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(Blue50),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
        }
        Text(text, style = MaterialTheme.typography.bodySmall,
            color = Slate600, modifier = Modifier.weight(1f))
    }
}

// ── Session Content ───────────────────────────────────────────────────
@Composable
fun ExerciseSessionContent(
    exerciseName: String = "Elbow Flexion",   // ✅ ADD
    onNavigateBack: () -> Unit,
    onSessionEnd: (reps: Int, duration: Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var repsCompleted by remember { mutableIntStateOf(0) }
    var isSessionActive by remember { mutableStateOf(true) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showEndDialog by remember { mutableStateOf(false) }

    // ── Pose + rep state ──────────────────────────────────────
    var poseResult by remember { mutableStateOf<PoseLandmarkerResult?>(null) }
    var imageWidth by remember { mutableIntStateOf(1) }
    var imageHeight by remember { mutableIntStateOf(1) }
    var isGoodForm by remember { mutableStateOf(true) }
    var feedbackText by remember { mutableStateOf("Position yourself in frame") }
    var currentAngle by remember { mutableFloatStateOf(0f) }

    // ── Rep flash animation ───────────────────────────────────
    var repFlash by remember { mutableStateOf(false) }
    val repScale by animateFloatAsState(
        targetValue = if (repFlash) 1.3f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "repScale"
    )
    val repColor by animateColorAsState(
        targetValue = if (repFlash) SuccessGreen else PrimaryBlue,
        animationSpec = tween(200),
        label = "repColor"
    )

    // ── RepCounter instance ───────────────────────────────────
    val exerciseType = remember(exerciseName) {
        when {
            exerciseName.contains("Shoulder", ignoreCase = true) ->
                RepCounter.ExerciseType.SHOULDER_FLEXION
            exerciseName.contains("Wrist", ignoreCase = true) ->
                RepCounter.ExerciseType.WRIST_ROTATION
            else ->
                RepCounter.ExerciseType.ELBOW_FLEXION
        }
    }
    val repCounter = remember(exerciseType) { RepCounter(exerciseType) }
    // ── PoseLandmarkerHelper via listener interface ───────────
    val poseLandmarkerHelper = remember {
        PoseLandmarkerHelper(
            context = context,
            listener = object : PoseLandmarkerHelper.PoseLandmarkerListener {
                override fun onResults(
                    result: PoseLandmarkerResult,
                    imageHeight: Int,
                    imageWidth: Int
                ) {
                    poseResult = result
                    // Feed landmarks into RepCounter
                    val landmarks = result.landmarks().firstOrNull()
                    if (landmarks != null) {
                        val repResult = repCounter.processLandmarks(landmarks)
                        // Only trigger flash when a new rep is counted
                        if (repResult.repCount > repsCompleted) {
                            repsCompleted = repResult.repCount
                            repFlash = true
                        }
                        feedbackText = repResult.feedback
                        isGoodForm = repResult.isCorrectForm
                        currentAngle = repResult.angle
                    } else {
                        feedbackText = "Position yourself in frame"
                    }
                }

                override fun onError(error: String) {
                    Log.e("PoseLandmarker", error)
                    feedbackText = "Detection error — check camera"
                }
            }
        )
    }

    // Reset flash after animation completes
    LaunchedEffect(repFlash) {
        if (repFlash) {
            delay(300L)
            repFlash = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { poseLandmarkerHelper.close() }
    }

    // ── Timer ─────────────────────────────────────────────────
    LaunchedEffect(isSessionActive) {
        if (isSessionActive) {
            while (true) {
                delay(1000L)
                elapsedSeconds++
            }
        }
    }

    // ── End session dialog ────────────────────────────────────
    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = { showEndDialog = false },
            icon = {
                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = PrimaryBlue)
            },
            title = {
                Text("End Session?", fontWeight = FontWeight.Bold, color = Slate900)
            },
            text = {
                Text(
                    "You've completed $repsCompleted reps in ${formatDuration(elapsedSeconds)}. End the session and see your summary?",
                    color = Slate600
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndDialog = false
                        isSessionActive = false
                        onSessionEnd(repsCompleted, elapsedSeconds)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) { Text("End Session", color = White) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showEndDialog = false }) {
                    Text("Keep Going", color = Slate600)
                }
            },
            containerColor = White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Slate900)
    ) {

        // ── Camera + Overlay ───────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
        ) {
            // Live camera feed
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val imageAnalyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { analysis ->
                                analysis.setAnalyzer(
                                    ContextCompat.getMainExecutor(ctx)
                                ) { imageProxy ->
                                    if (isSessionActive) {
                                        poseLandmarkerHelper.detectLiveStream(imageProxy)
                                    } else {
                                        imageProxy.close()
                                    }
                                }
                            }
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                preview,
                                imageAnalyzer
                            )
                        } catch (e: Exception) {
                            Log.e("CameraX", "Binding failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // Skeleton overlay
            PoseOverlayCanvas(
                result = poseResult,
                imageWidth = imageWidth,
                imageHeight = imageHeight,
                isGoodForm = isGoodForm,
                modifier = Modifier.fillMaxSize()
            )

            // Back button
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Black.copy(alpha = 0.4f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back", tint = White)
            }

            // Timer
            Card(
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Black.copy(alpha = 0.5f))
            ) {
                Text(
                    text = formatDuration(elapsedSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    color = White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Joint angle badge (useful for therapist verification)
            if (currentAngle > 0f) {
                Card(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Black.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "%.0f°".format(currentAngle),
                        style = MaterialTheme.typography.labelMedium,
                        color = White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Form feedback pill
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(50.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isGoodForm)
                        Color(0xFF065F46).copy(alpha = 0.9f)
                    else
                        Color(0xFF991B1B).copy(alpha = 0.9f)
                )
            ) {
                Text(
                    text = feedbackText,
                    color = White,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // ── Bottom Controls ────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Slate900)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Auto rep counter with bounce animation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Reps Completed",
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate400
                    )
                    Text(
                        text = "$repsCompleted",
                        style = MaterialTheme.typography.displaySmall,
                        color = repColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.scale(repScale)
                    )
                }

                // Exercise type chip
                Card(
                    shape = RoundedCornerShape(50.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate700)
                ) {
                    Text(
                        text = exerciseName,
                        color = Slate400,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // End Session button
            Button(
                onClick = { showEndDialog = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null,
                    tint = White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("End Session", color = White,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// ── Helper ────────────────────────────────────────────────────────────
fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}