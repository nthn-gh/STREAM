package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.ui.components.RefreshOnResume
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.ErrorRedText
import com.tech.stream.ui.theme.PrimaryBlue
import com.tech.stream.ui.theme.Slate400
import com.tech.stream.ui.theme.Slate500
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.viewmodel.PatientViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
    onNavigateBack: () -> Unit,
    onOpenExercise: (AssignedExercise) -> Unit,
    patientViewModel: PatientViewModel = viewModel()
) {
    val state = patientViewModel.state.collectAsStateWithLifecycle().value
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) isRefreshing = false
    }

    LaunchedEffect(Unit) {
        patientViewModel.refreshAssignmentsIfNeeded()
    }

    RefreshOnResume {
        patientViewModel.refreshAssignmentsIfNeeded()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Exercises") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val assignedExercises = state.assignedExercises.sortedBy { it.orderIndex }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                patientViewModel.loadPatientData(forceRefresh = true)
            },
            state = pullToRefreshState,
        ) {
        when {
            state.isLoading && assignedExercises.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryBlueSolid)
                }
            }

            assignedExercises.isEmpty() && state.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(Slate50),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InlineMessageCard(
                            message = state.error ?: "Unable to load assigned exercises",
                            icon = Icons.Default.TrackChanges,
                            containerColor = ErrorRedLight,
                            contentColor = ErrorRedText
                        )
                    }
                }
            }

            assignedExercises.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(Slate50),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = Slate400)
                        Text("No exercises assigned", color = TextSecondary)
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(Slate50),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.error?.let { error ->
                        item {
                            InlineMessageCard(
                                message = error,
                                icon = Icons.Default.TrackChanges,
                                containerColor = ErrorRedLight,
                                contentColor = ErrorRedText
                            )
                        }
                    }
                    items(assignedExercises, key = { it.planExerciseId }) { exercise ->
                        AssignedExerciseCard(
                            exercise = exercise,
                            isDone = exercise.exerciseId in state.completedExerciseIdsToday,
                            onOpenExercise = onOpenExercise
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AssignedExerciseCard(
    exercise: AssignedExercise,
    isDone: Boolean,
    onOpenExercise: (AssignedExercise) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildExerciseCardSummary(exercise),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDone) SuccessGreenLight else Blue50
                    )
                ) {
                    Text(
                        text = if (isDone) "Done" else "Assigned",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        color = if (isDone) SuccessGreenText else PrimaryBlueText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            buildExerciseCardRom(exercise)?.let { romSummary ->
                Text(
                    text = romSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }

            if (exercise.targetJoints.isNotEmpty()) {
                Text(
                    text = "Target joints: ${exercise.targetJoints.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }

            exercise.specialInstructions?.takeIf { it.isNotBlank() }?.let { instructions ->
                Text(
                    text = "Therapist instructions: $instructions",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }

            if (!exercise.videoUrl.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.SmartDisplay,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = " Video: ${exercise.videoUrl}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500
                    )
                }
            }

            Button(
                onClick = { onOpenExercise(exercise) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Text("Open Details")
            }
        }
    }
}

private fun buildExerciseCardSummary(exercise: AssignedExercise): String {
    val parts = mutableListOf("${exercise.sets} sets", "${exercise.reps} reps")
    parts += when {
        exercise.durationSeconds <= 0 -> "Self-paced"
        exercise.durationSeconds < 60 -> "${exercise.durationSeconds}s"
        exercise.durationSeconds % 60 == 0 -> "${exercise.durationSeconds / 60} min"
        else -> "${kotlin.math.ceil(exercise.durationSeconds / 60.0).toInt()} min"
    }
    return parts.joinToString(" • ")
}

private fun buildExerciseCardRom(exercise: AssignedExercise): String? = when {
    exercise.romMinDegrees == null && exercise.romMaxDegrees == null -> null
    exercise.romMinDegrees != null && exercise.romMaxDegrees != null ->
        "Target ROM: ${exercise.romMinDegrees!!.toInt()}° - ${exercise.romMaxDegrees!!.toInt()}°"
    exercise.romMinDegrees != null ->
        "Target ROM: ${exercise.romMinDegrees!!.toInt()}°+"
    else ->
        "Target ROM: up to ${exercise.romMaxDegrees!!.toInt()}°"
}
