package com.tech.stream.ui.screens.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.Teal100
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.SuccessGreenSolid
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.viewmodel.ExerciseSessionViewModel
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.TealOnContainer
import com.tech.stream.ui.theme.SuccessGreenText
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import com.tech.stream.R
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.theme.TextPrimary

@Composable
fun SessionSummaryScreen(
    onDone: () -> Unit,
    onRetry: () -> Unit,
    onNextExercise: (() -> Unit)? = null,
    sessionViewModel: ExerciseSessionViewModel = viewModel()
) {
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    SessionSummaryContent(
        exerciseName = uiState.exerciseName,
        isPersisting = uiState.isPersisting,
        repsCompleted = uiState.repsCompleted,
        targetReps = uiState.targetReps,
        elapsedSeconds = uiState.elapsedSeconds,
        maxRangeOfMotion = uiState.maxRangeOfMotion,
        averageAccuracy = uiState.averageAccuracy,
        feedbackText = uiState.feedbackText,
        onDone = onDone,
        onRetry = onRetry,
        onNextExercise = onNextExercise
    )
}

/**
 * The end-of-session screen. One main action: "Next exercise" when there is one, otherwise "Back to
 * home"; the other choices are quieter. (The session is saved before this screen opens: a failed
 * save keeps the patient on the session screen with its error banner, so there is no save error to
 * show here.)
 */
@Composable
internal fun SessionSummaryContent(
    exerciseName: String,
    isPersisting: Boolean,
    repsCompleted: Int,
    targetReps: Int,
    elapsedSeconds: Int,
    maxRangeOfMotion: Double,
    averageAccuracy: Double,
    feedbackText: String,
    onDone: () -> Unit,
    onRetry: () -> Unit,
    onNextExercise: (() -> Unit)?
) {
    val goalPercent = if (targetReps > 0) {
        (repsCompleted.toDouble() / targetReps.toDouble() * 100.0).coerceIn(0.0, 100.0)
    } else {
        0.0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeaderSurface(containerColor = SuccessGreenSolid, padding = 32.dp, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = White)
            }
            Spacer(modifier = Modifier.height(Spacing.md))
            Text(
                text = stringResource(R.string.summary_complete),
                style = MaterialTheme.typography.headlineSmall,
                color = White,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = exerciseName,
                style = MaterialTheme.typography.bodyMedium,
                color = White,
                textAlign = TextAlign.Center
            )
            if (isPersisting) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                CircularProgressIndicator(color = White, modifier = Modifier.size(Spacing.xl))
            }
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        StatCardRow(
            items = listOf(
                StatItem("$repsCompleted", stringResource(R.string.stat_reps), Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
                StatItem(formatDuration(elapsedSeconds), stringResource(R.string.stat_time), Icons.Default.Timer, TealOnContainer, Teal100),
                StatItem("${goalPercent.toInt()}%", stringResource(R.string.summary_stat_goal), Icons.AutoMirrored.Filled.TrendingUp, SuccessGreenText, SuccessGreenLight)
            ),
            modifier = Modifier.padding(horizontal = Spacing.lg)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            shape = StreamShapes.Medium,
            colors = CardDefaults.cardColors(containerColor = White)
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.summary_how_title),
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.summary_range, maxRangeOfMotion.toInt()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.summary_score, averageAccuracy.toInt()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                if (feedbackText.isNotBlank()) {
                    Text(text = feedbackText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            if (onNextExercise != null) {
                StreamButton(
                    text = stringResource(R.string.summary_next),
                    onClick = onNextExercise,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.AutoMirrored.Filled.NavigateNext
                )
                StreamButton(
                    text = stringResource(R.string.summary_home),
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                    icon = Icons.Default.Home
                )
            } else {
                StreamButton(
                    text = stringResource(R.string.summary_home),
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.Home
                )
            }
            StreamButton(
                text = stringResource(R.string.action_try_again),
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Tertiary,
                icon = Icons.Default.Refresh
            )
        }

        Spacer(modifier = Modifier.height(Spacing.lg))
        Text(
            text = stringResource(R.string.summary_saved),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Spacing.xxl)
        )
        Spacer(modifier = Modifier.height(Spacing.xxl))
    }
}
