package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.SessionViewModel
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.ScoreLegend
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.scoreChipColors
import com.tech.stream.ui.components.isLargeText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    onNavigateBack: () -> Unit,
    sessionViewModel: SessionViewModel = viewModel()
) {
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(sessionState.isLoading) {
        if (!sessionState.isLoading) isRefreshing = false
    }

    LaunchedEffect(Unit) {
        sessionViewModel.loadRecentSessions()
    }

    val sessions = sessionState.recentSessions
    val totalSessions = sessions.size
    val avgCompletion = if (sessions.isNotEmpty())
        sessions.map { it.completionPercent }.average().toFloat()   // 
    else 0f
    val totalReps = sessions.sumOf { it.repsCompleted }             // 

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            sessionViewModel.loadRecentSessions()
        },
        state = pullToRefreshState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate50)
                .verticalScroll(rememberScrollState())
        ) {

            // ── Header ────────────────────────────────────────────
            ScreenHeader(
                title = "Your Progress",
                subtitle = "Track your rehabilitation journey",
                onBack = onNavigateBack
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Overview Stats ────────────────────────────────────
            StatCardRow(
                items = listOf(
                    StatItem("$totalSessions", "Sessions", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
                    StatItem("${avgCompletion.toInt()}%", "Avg Score", Icons.AutoMirrored.Filled.TrendingUp, SuccessGreenText, SuccessGreenLight),
                    StatItem("$totalReps", "Total Reps", Icons.Default.Repeat, WarningOrangeText, WarningOrangeLight)
                ),
                modifier = Modifier.padding(horizontal = Spacing.lg)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Bar Chart ─────────────────────────────────────────
            if (sessions.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = StreamShapes.Large,
                    colors = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Recent Session Scores",
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate900,
                            fontWeight = FontWeight.Bold
                        )

                        val chartSessions = sessions.take(7).reversed()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            chartSessions.forEachIndexed { index, session ->
                                // completionPercent is Double — cast to Float for compose
                                val pct = session.completionPercent.toFloat()
                                val barHeight = (pct / 100f).coerceIn(0.05f, 1f)
                                val barColor = when {
                                    pct >= 90f -> SuccessGreenSolid
                                    pct >= 70f -> PrimaryBlueSolid
                                    pct >= 50f -> WarningOrangeSolid
                                    else -> ErrorRedSolid
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Text(
                                        text = "${pct.toInt()}%",
                                        style = MaterialTheme.typography.labelSmall, // caption
                                        color = TextSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(barHeight)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(barColor)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall, // caption
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Sessions (oldest → newest)",
                            style = MaterialTheme.typography.labelSmall, // caption
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // ── Score Legend ──────────────────────────────────────
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = StreamShapes.Large,
                colors = CardDefaults.cardColors(containerColor = White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                ScoreLegend(modifier = Modifier.padding(Spacing.lg))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Session History ───────────────────────────────────
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = StreamShapes.Large,
                colors = CardDefaults.cardColors(containerColor = White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Session History",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (sessions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    tint = Slate300,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "No sessions yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Complete your first exercise to see history",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        sessions.forEachIndexed { index, session ->
                            SessionHistoryRow(session = session)
                            if (index < sessions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = Slate100
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Session History Item ──────────────────────────────────────────────
@Composable
fun SessionHistoryRow(session: SessionHistoryItem) {
    // ✅ durationSeconds not duration_seconds
    val minutes = session.durationSeconds / 60
    val seconds = session.durationSeconds % 60
    val duration = if (minutes > 0) "${minutes}m ${seconds}s" else "${seconds}s"

    // With larger text the score chip would squeeze the exercise name into a few letters per line,
    // so it moves under the name instead of beside it.
    val chipBelow = isLargeText()
    val chip = @Composable { StatusChip(text = session.score, colors = scoreChipColors(session.score)) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = if (chipBelow) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Blue50),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = PrimaryBlueText,
                modifier = Modifier.size(Spacing.xl)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.exerciseName,             // ✅
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${session.repsCompleted} reps • $duration",   // ✅
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            if (chipBelow) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                chip()
            }
        }
        if (!chipBelow) chip()
    }
}

