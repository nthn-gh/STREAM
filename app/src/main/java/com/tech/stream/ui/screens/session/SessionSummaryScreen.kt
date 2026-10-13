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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.Teal100
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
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

@Composable
fun SessionSummaryScreen(
    onDone: () -> Unit,
    onRetry: () -> Unit,
    onNextExercise: (() -> Unit)? = null,
    sessionViewModel: ExerciseSessionViewModel = viewModel()
) {
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val completionPercent = if (uiState.targetReps > 0) {
        (uiState.repsCompleted.toDouble() / uiState.targetReps.toDouble() * 100.0).coerceIn(0.0, 100.0)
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = White)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Session complete",
                    style = MaterialTheme.typography.headlineSmall,
                    color = White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = uiState.exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = White
                )
                if (uiState.isPersisting) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CircularProgressIndicator(color = White, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        StatCardRow(
            items = listOf(
                StatItem("${uiState.repsCompleted}", "Reps", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
                StatItem(formatDuration(uiState.elapsedSeconds), "Time", Icons.Default.Timer, TealOnContainer, Teal100),
                StatItem("${completionPercent.toInt()}%", "Score", Icons.AutoMirrored.Filled.TrendingUp, SuccessGreenText, SuccessGreenLight)
            ),
            modifier = Modifier.padding(horizontal = Spacing.lg)
        )

        DetailSummaryCard(
            title = "Session Insights",
            body = "ROM ${uiState.maxRangeOfMotion.toInt()}° • Accuracy ${uiState.averageAccuracy.toInt()}% • ${uiState.feedbackText}"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onNextExercise != null) {
                Button(
                    onClick = onNextExercise,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid),
                    shape = StreamShapes.Medium
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null, tint = White)
                    Text("Next Exercise", color = White)
                }
            }

            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreenSolid),
                shape = StreamShapes.Medium
            ) {
                Icon(Icons.Default.Home, contentDescription = null, tint = White)
                Text("Finish", color = White)
            }

            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
                shape = StreamShapes.Medium
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Text("Retry Exercise")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Progress updates are now saved from real Supabase session data.",
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DetailSummaryCard(
    title: String,
    body: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(body, color = Slate900)
        }
    }
}
