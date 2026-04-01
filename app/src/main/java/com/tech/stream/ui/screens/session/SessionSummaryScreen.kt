package com.tech.stream.ui.screens.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.SessionViewModel
import androidx.compose.material.icons.automirrored.filled.TrendingUp

@Composable
fun SessionSummaryScreen(
    repsCompleted: Int,
    durationSeconds: Int,
    exerciseName: String,
    onDone: () -> Unit,
    onRetry: () -> Unit,
    sessionViewModel: SessionViewModel = viewModel()
) {
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val targetReps = 10
    val completionPercent = ((repsCompleted.toDouble() / targetReps) * 100)
        .coerceAtMost(100.0)
    val score = when {
        completionPercent >= 90 -> "Excellent"
        completionPercent >= 70 -> "Good"
        completionPercent >= 50 -> "Fair"
        else -> "Needs Work"
    }

    // ── Auto-save session on screen entry ─────────────────────
    LaunchedEffect(Unit) {
        sessionViewModel.saveSession(
            exerciseName = exerciseName,
            repsCompleted = repsCompleted,
            targetReps = targetReps,
            durationSeconds = durationSeconds
        )
    }

    val scoreColor = when (score) {
        "Excellent" -> SuccessGreen
        "Good" -> PrimaryBlue
        "Fair" -> WarningOrange
        else -> ErrorRed
    }
    val scoreBg = when (score) {
        "Excellent" -> SuccessGreenLight
        "Good" -> Blue50
        "Fair" -> WarningOrangeLight
        else -> ErrorRedLight
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // ── Header ─────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(SuccessGreen, Color(0xFF059669))
                    )
                )
                .padding(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = White,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Text(
                    text = "Session Complete!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = White.copy(alpha = 0.85f)
                )
                // Save indicator
                if (sessionState.isSaving) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            color = White,
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Saving session...",
                            style = MaterialTheme.typography.labelSmall,
                            color = White.copy(alpha = 0.8f)
                        )
                    }
                } else if (sessionState.isSaved) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Session saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // ── Stats Cards ────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                value = "$repsCompleted",
                label = "Reps Done",
                icon = Icons.Default.FitnessCenter,
                iconColor = PrimaryBlue,
                bgColor = Blue50
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                value = "${durationSeconds / 60}m ${durationSeconds % 60}s",
                label = "Duration",
                icon = Icons.Default.Timer,
                iconColor = Teal500,
                bgColor = Color(0xFFE0F7FA)
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                value = "${completionPercent.toInt()}%",
                label = "Completion",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                iconColor = SuccessGreen,
                bgColor = SuccessGreenLight
            )
        }

        Spacer(Modifier.height(16.dp))

        // ── Score Card ─────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(scoreBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = scoreColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Performance Score",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    Text(
                        text = score,
                        style = MaterialTheme.typography.titleLarge,
                        color = scoreColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Progress arc
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(scoreBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${completionPercent.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = scoreColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Error (if save failed) ─────────────────────────────
        sessionState.error?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                colors = CardDefaults.cardColors(containerColor = ErrorRedLight),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Session completed but not saved. Check connection.",
                        color = ErrorRedText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(8.dp))

        // ── Action Buttons ─────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    sessionViewModel.clearSavedState()
                    onDone()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(
                    Icons.Default.Home,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Back to Home",
                    color = White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = {
                    sessionViewModel.clearSavedState()
                    onRetry()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimaryBlue)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Try Again",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        Text(
            text = "STREAM • AI Telerehabilitation Platform",
            style = MaterialTheme.typography.labelSmall,
            color = Slate300,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
    }
}

// ── Summary Stat Card ─────────────────────────────────────────────────
@Composable
fun SummaryStatCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    icon: ImageVector,
    iconColor: Color,
    bgColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = Slate900,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
                textAlign = TextAlign.Center
            )
        }
    }
}