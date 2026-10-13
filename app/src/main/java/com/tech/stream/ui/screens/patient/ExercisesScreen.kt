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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CenterAlignedTopAppBar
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
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.viewmodel.PatientViewModel
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.InlineMessage
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.res.stringResource
import com.tech.stream.R
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.PrimaryBlueText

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
                title = { Text(stringResource(R.string.exercises_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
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
                        InlineMessage(
                            message = state.error ?: stringResource(R.string.exercises_load_failed),
                            icon = Icons.Default.TrackChanges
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
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = TextSecondary)
                        Text(stringResource(R.string.exercises_none), color = TextSecondary)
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
                            InlineMessage(message = error, icon = Icons.Default.TrackChanges)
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
internal fun AssignedExerciseCard(
    exercise: AssignedExercise,
    isDone: Boolean,
    onOpenExercise: (AssignedExercise) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        text = exerciseLoadSummary(exercise),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StatusChip(
                    text = stringResource(if (isDone) R.string.status_done else R.string.status_assigned),
                    colors = if (isDone) ChipColors.Success else ChipColors.Info,
                    icon = if (isDone) Icons.Default.Check else null
                )
            }

            exerciseRomText(exercise.romMinDegrees, exercise.romMaxDegrees)?.let { romSummary ->
                Text(
                    text = romSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (exercise.targetJoints.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.exercise_joints, exercise.targetJoints.joinToString(", ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            exercise.specialInstructions?.takeIf { it.isNotBlank() }?.let { instructions ->
                Text(
                    text = stringResource(R.string.exercise_from_therapist, instructions),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (!exercise.videoUrl.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Icon(
                        Icons.Default.SmartDisplay,
                        contentDescription = null,
                        tint = PrimaryBlueText,
                        modifier = Modifier.size(Spacing.lg)
                    )
                    Text(
                        text = stringResource(R.string.exercise_demo_available),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            StreamButton(
                text = stringResource(R.string.exercise_see_details),
                onClick = { onOpenExercise(exercise) },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.PlayArrow
            )
        }
    }
}
