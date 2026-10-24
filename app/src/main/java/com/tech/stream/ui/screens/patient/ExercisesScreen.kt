package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.viewmodel.PatientViewModel
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.EmptyState
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.components.LoadingScreen
import androidx.compose.ui.res.stringResource
import com.tech.stream.R
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.components.ScreenHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
    onNavigateBack: () -> Unit,
    onOpenExercise: (AssignedExercise) -> Unit,
    onMessages: () -> Unit,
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
            ScreenHeader(
                title = stringResource(R.string.exercises_title),
                onBack = onNavigateBack,
                applyStatusBarInsets = true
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
        ExercisesContent(
            padding = padding,
            assignedExercises = assignedExercises,
            completedExerciseIdsToday = state.completedExerciseIdsToday,
            isLoading = state.isLoading,
            error = state.error,
            onRetry = { patientViewModel.loadPatientData(forceRefresh = true) },
            onMessages = onMessages,
            onOpenExercise = onOpenExercise
        )
        }
    }
}

/**
 * The body of the Exercises screen with its data passed in (no logic moved). Four distinct cases:
 * the first load, a load that failed (message and "Try again"), a plan that is truly empty (why, and a
 * way to message the therapist), and the list (with the message above it if a refresh failed).
 */
@Composable
internal fun ExercisesContent(
    padding: PaddingValues,
    assignedExercises: List<AssignedExercise>,
    completedExerciseIdsToday: Set<String>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onMessages: () -> Unit,
    onOpenExercise: (AssignedExercise) -> Unit
) {
    when {
        isLoading && assignedExercises.isEmpty() -> {
            LoadingScreen(modifier = Modifier.padding(padding))
        }

        assignedExercises.isEmpty() && error != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Slate50),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    InlineMessage(
                        message = error,
                        icon = StreamIcons.Goal
                    )
                    StreamButton(
                        text = stringResource(R.string.action_try_again),
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                        variant = ButtonVariant.Secondary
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
                EmptyState(
                    icon = StreamIcons.Exercise,
                    title = stringResource(R.string.exercises_empty),
                    actionLabel = stringResource(R.string.home_messages_title),
                    onAction = onMessages,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Slate50),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                error?.let { message ->
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            InlineMessage(message = message, icon = StreamIcons.Goal)
                            StreamButton(
                                text = stringResource(R.string.action_try_again),
                                onClick = onRetry,
                                variant = ButtonVariant.Tertiary
                            )
                        }
                    }
                }
                items(assignedExercises, key = { it.planExerciseId }) { exercise ->
                    AssignedExerciseCard(
                        exercise = exercise,
                        isDone = exercise.exerciseId in completedExerciseIdsToday,
                        onOpenExercise = onOpenExercise
                    )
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
                    icon = if (isDone) StreamIcons.Check else null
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
                        StreamIcons.VideoPlay,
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
                icon = StreamIcons.Play
            )
        }
    }
}
