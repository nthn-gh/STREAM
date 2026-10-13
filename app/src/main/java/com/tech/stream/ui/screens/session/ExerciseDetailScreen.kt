package com.tech.stream.ui.screens.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.assignedSideLabel
import com.tech.stream.R
import com.tech.stream.ui.components.DeadEndScreen
import com.tech.stream.ui.components.RefreshOnResume
import com.tech.stream.ui.screens.patient.InlineMessageCard
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.ErrorRedText
import com.tech.stream.ui.theme.PrimaryBlue
import com.tech.stream.ui.theme.PrimaryBlueDark
import com.tech.stream.ui.theme.Slate500
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate700
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.WarningOrange
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.WarningOrangeText
import com.tech.stream.viewmodel.PatientViewModel

@Composable
fun ExerciseDetailScreen(
    planExerciseId: String,
    onNavigateBack: () -> Unit,
    onStartSession: (AssignedExercise) -> Unit,
    patientViewModel: PatientViewModel = viewModel()
) {
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()
    val exercise = patientState.assignedExercises.firstOrNull { it.planExerciseId == planExerciseId }

    LaunchedEffect(planExerciseId) {
        patientViewModel.refreshAssignmentsIfNeeded()
    }

    RefreshOnResume {
        patientViewModel.refreshAssignmentsIfNeeded()
    }

    when {
        patientState.isLoading && exercise == null -> {
            DeadEndScreen(
                title = stringResource(R.string.detail_loading_title),
                loading = true,
                onBack = onNavigateBack
            )
        }

        exercise == null -> {
            DeadEndScreen(
                title = stringResource(R.string.detail_unavailable_title),
                message = stringResource(R.string.detail_unavailable_message),
                primaryLabel = stringResource(R.string.action_try_again),
                onPrimary = { patientViewModel.loadPatientData(forceRefresh = true) },
                onBack = onNavigateBack,
                extra = {
                    patientState.error?.let { error ->
                        InlineMessageCard(
                            message = error,
                            icon = Icons.Default.TrackChanges,
                            containerColor = ErrorRedLight,
                            contentColor = ErrorRedText
                        )
                    }
                }
            )
        }

        else -> {
            ExerciseDetailContent(
                exercise = exercise,
                onNavigateBack = onNavigateBack,
                onStartSession = onStartSession
            )
        }
    }
}

@Composable
private fun ExerciseDetailContent(
    exercise: AssignedExercise,
    onNavigateBack: () -> Unit,
    onStartSession: (AssignedExercise) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryBlue, PrimaryBlueDark)
                    )
                )
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = White)
                }

                Text(
                    text = exercise.exerciseName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = exercise.description ?: "Follow the guided motion and keep your body visible in frame.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = White.copy(alpha = 0.85f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExerciseStatChip(
                modifier = Modifier.weight(1f),
                title = "Sets",
                value = "${exercise.sets}",
                icon = Icons.Default.FitnessCenter,
                bg = Blue50,
                color = PrimaryBlueText
            )
            ExerciseStatChip(
                modifier = Modifier.weight(1f),
                title = "Reps",
                value = "${exercise.reps}",
                icon = Icons.Default.TrackChanges,
                bg = SuccessGreenLight,
                color = SuccessGreenText
            )
            ExerciseStatChip(
                modifier = Modifier.weight(1f),
                title = "Time",
                value = formatExerciseDuration(exercise.durationSeconds),
                icon = Icons.Default.Timer,
                bg = WarningOrangeLight,
                color = WarningOrangeText
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        DetailCard("Assignment Details") {
            Text(
                text = buildString {
                    append("${exercise.sets} sets • ${exercise.reps} reps • ${formatExerciseDurationLong(exercise.durationSeconds)}")
                    if (exercise.difficulty.isNotBlank()) {
                        append(" • ${exercise.difficulty}")
                    }
                },
                color = Slate900,
                fontWeight = FontWeight.SemiBold
            )
        }

        DetailCard("Target ROM") {
            Text(
                text = buildTargetRom(exercise),
                color = Slate900,
                fontWeight = FontWeight.SemiBold
            )
        }

        DetailCard("Target Joints") {
            Text(
                text = exercise.targetJoints.ifEmpty { listOf("Not specified") }.joinToString(", "),
                color = Slate700
            )
        }

        DetailCard("Assigned Side") {
            Text(
                text = exercise.assignedSideLabel() ?: "No specific side was assigned",
                color = Slate700
            )
        }

        DetailCard("Instructions") {
            Text(
                text = exercise.instructions ?: "Move slowly and stop if you feel pain.",
                color = Slate700
            )
        }

        DetailCard("Therapist Instructions") {
            Text(
                text = exercise.specialInstructions ?: "No extra therapist instructions were provided.",
                color = Slate700
            )
        }

        DetailCard("Demo Video") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SmartDisplay, contentDescription = null, tint = PrimaryBlue)
                Text(
                    text = exercise.videoUrl ?: "No demo video provided",
                    color = if (exercise.videoUrl.isNullOrBlank()) Slate700 else Slate500
                )
            }
        }

        DetailCard("Live Session Tips") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.TipsAndUpdates, contentDescription = null, tint = WarningOrange)
                Text(
                    text = buildLiveSessionTips(exercise),
                    color = Slate700
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onStartSession(exercise) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = White)
            Text("Start Session", color = White)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ExerciseStatChip(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    color: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color)
            }
            Text(value, fontWeight = FontWeight.Bold, color = Slate900)
            Text(title, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            color = TextSecondary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = White)
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

private fun buildTargetRom(exercise: AssignedExercise): String = when {
    exercise.romMinDegrees == null && exercise.romMaxDegrees == null -> "Not specified by therapist"
    exercise.romMinDegrees != null && exercise.romMaxDegrees != null ->
        "${exercise.romMinDegrees!!.toInt()}° - ${exercise.romMaxDegrees!!.toInt()}°"
    exercise.romMinDegrees != null -> "${exercise.romMinDegrees!!.toInt()}°+"
    else -> "Up to ${exercise.romMaxDegrees!!.toInt()}°"
}

private fun formatExerciseDuration(durationSeconds: Int): String = when {
    durationSeconds <= 0 -> "--"
    durationSeconds < 60 -> "${durationSeconds}s"
    durationSeconds % 60 == 0 -> "${durationSeconds / 60}m"
    else -> "${kotlin.math.ceil(durationSeconds / 60.0).toInt()}m"
}

private fun formatExerciseDurationLong(durationSeconds: Int): String = when {
    durationSeconds <= 0 -> "self-paced"
    durationSeconds < 60 -> "${durationSeconds} seconds"
    durationSeconds % 60 == 0 -> "${durationSeconds / 60} minutes"
    else -> "${kotlin.math.ceil(durationSeconds / 60.0).toInt()} minutes"
}

private fun buildLiveSessionTips(exercise: AssignedExercise): String {
    val sideTip = exercise.assignedSideLabel()?.let { "Keep your $it and hand fully visible." }
        ?: "Keep your full upper body visible."
    return "$sideTip Move steadily so ROM scoring can stay accurate."
}
