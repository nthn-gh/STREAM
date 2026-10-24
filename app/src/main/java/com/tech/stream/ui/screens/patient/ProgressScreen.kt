package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.R
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.components.ScoreLegend
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.EmptyState
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.components.LoadingScreen
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.chipColors
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.components.labelRes
import com.tech.stream.ui.components.solidColor
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Slate100
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.WarningOrangeText
import com.tech.stream.ui.theme.White
import com.tech.stream.viewmodel.SessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    onNavigateBack: () -> Unit,
    onOpenExercises: () -> Unit,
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

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            sessionViewModel.loadRecentSessions()
        },
        state = pullToRefreshState,
    ) {
        ProgressContent(
            sessions = sessionState.recentSessions,
            isLoading = sessionState.isLoading,
            error = sessionState.error,
            onNavigateBack = onNavigateBack,
            onOpenExercises = onOpenExercises,
            onRetry = { sessionViewModel.retryLoadRecentSessions() }
        )
    }
}

/** The progress page with its sessions passed in (newest first). */
@Composable
internal fun ProgressContent(
    sessions: List<SessionHistoryItem>,
    onNavigateBack: () -> Unit,
    onOpenExercises: () -> Unit,
    onRetry: () -> Unit,
    isLoading: Boolean = false,
    error: String? = null
) {
    val averageScore = if (sessions.isNotEmpty()) sessions.map { it.completionPercent }.average().toInt() else 0
    val totalReps = sessions.sumOf { it.repsCompleted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = stringResource(R.string.progress_title),
            subtitle = stringResource(R.string.progress_subtitle),
            onBack = onNavigateBack
        )

        // The first load, a failed load and an empty history are three different things. A failure is
        // never shown as "no sessions yet", and the zeros of an unloaded page are not shown as results.
        if (isLoading && sessions.isEmpty() && error == null) {
            LoadingScreen(modifier = Modifier.height(280.dp))
            return@Column
        }
        if (error != null && sessions.isEmpty()) {
            Column(
                modifier = Modifier.padding(vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                InlineMessage(message = error)
                StreamButton(
                    text = stringResource(R.string.action_try_again),
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    variant = ButtonVariant.Secondary
                )
            }
            return@Column
        }
        if (error != null) {
            Spacer(modifier = Modifier.height(Spacing.md))
            InlineMessage(message = error)
            StreamButton(
                text = stringResource(R.string.action_try_again),
                onClick = onRetry,
                modifier = Modifier.padding(horizontal = Spacing.lg),
                variant = ButtonVariant.Tertiary
            )
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        StatCardRow(
            items = listOf(
                StatItem("${sessions.size}", stringResource(R.string.stat_sessions), StreamIcons.Exercise, PrimaryBlueText, Blue50),
                StatItem("$averageScore%", stringResource(R.string.stat_avg_score), StreamIcons.TrendingUp, SuccessGreenText, SuccessGreenLight),
                StatItem("$totalReps", stringResource(R.string.stat_total_reps), StreamIcons.Repeat, WarningOrangeText, WarningOrangeLight)
            ),
            modifier = Modifier.padding(horizontal = Spacing.lg)
        )

        Spacer(modifier = Modifier.height(Spacing.lg))

        if (sessions.isNotEmpty()) {
            ScoreChartCard(sessions)
            Spacer(modifier = Modifier.height(Spacing.lg))
        }

        // The colour key: same bands, names and colours as the chips and the bars.
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            shape = StreamShapes.Large,
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            ScoreLegend(modifier = Modifier.padding(Spacing.lg))
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            shape = StreamShapes.Large,
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(Spacing.xl)) {
                Text(
                    text = stringResource(R.string.progress_history_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(Spacing.md))

                if (sessions.isEmpty()) {
                    EmptyState(
                        icon = StreamIcons.Exercise,
                        title = stringResource(R.string.progress_empty),
                        actionLabel = stringResource(R.string.progress_empty_action),
                        onAction = onOpenExercises,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    sessions.forEachIndexed { index, session ->
                        SessionHistoryRow(session = session)
                        if (index < sessions.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = Spacing.sm),
                                color = Slate100
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xxl))
    }
}

/** Height of the bars and their labels together. */
private val CHART_HEIGHT = 144.dp

/**
 * The scores of the last seven sessions as bars, oldest to newest. The bars are a picture: screen
 * readers get one sentence instead (how many sessions, the scores in order, highest, lowest, latest).
 */
@Composable
internal fun ScoreChartCard(sessions: List<SessionHistoryItem>) {
    val chartSessions = sessions.take(7).reversed()
    val scores = chartSessions.map { it.completionPercent.toInt() }
    val summary = if (scores.size == 1) {
        stringResource(R.string.progress_chart_summary_one, scores.first())
    } else {
        stringResource(
            R.string.progress_chart_summary,
            scores.size, scores.joinToString(", ") { "$it%" }, scores.max(), scores.min(), scores.last()
        )
    }
    val showNumbers = !isLargeText()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Text(
                text = stringResource(R.string.progress_chart_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.semantics { heading() }
            )

            Column(
                modifier = Modifier.clearAndSetSemantics { contentDescription = summary },
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.Bottom
                ) {
                    chartSessions.forEachIndexed { index, session ->
                        val pct = session.completionPercent.toFloat()
                        val fraction = (pct / 100f).coerceIn(0.05f, 1f)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // The bar area takes what the number labels leave; the bar is its share of that
                            // area, so the label under the tallest bar is never pushed out and cut.
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Spacer(modifier = Modifier.weight(maxOf(1f - fraction, 0.001f)))
                                // The numbers are repeated in the summary and the history list; at large
                                // text they would not fit over a seventh of the width, so they are left out.
                                if (showNumbers) {
                                    Text(
                                        text = "${pct.toInt()}%",
                                        style = MaterialTheme.typography.labelSmall, // caption
                                        color = TextSecondary,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(fraction)
                                        .fillMaxWidth()
                                        .clip(StreamShapes.XSmall)
                                        .background(session.band.solidColor)
                                )
                            }
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall, // caption
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.progress_chart_caption),
                    style = MaterialTheme.typography.labelSmall, // caption
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ── Session History Item ──────────────────────────────────────────────
@Composable
fun SessionHistoryRow(session: SessionHistoryItem) {
    val minutes = session.durationSeconds / 60
    val seconds = session.durationSeconds % 60
    val duration = if (minutes > 0) {
        stringResource(R.string.duration_minutes, minutes) + " " + stringResource(R.string.duration_seconds, seconds)
    } else {
        stringResource(R.string.duration_seconds, seconds)
    }

    // With larger text the score chip would squeeze the exercise name into a few letters per line,
    // so it moves under the name instead of beside it.
    val chipBelow = isLargeText()
    val chip = @Composable { StatusChip(text = stringResource(session.band.labelRes), colors = session.band.chipColors) }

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
                StreamIcons.Exercise,
                contentDescription = null,
                tint = PrimaryBlueText,
                modifier = Modifier.size(Spacing.xl)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.exerciseName,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(
                    R.string.progress_session_detail,
                    pluralStringResource(R.plurals.plural_reps, session.repsCompleted, session.repsCompleted),
                    duration
                ),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            dayText(session.createdAt)?.let {
                Text(text = it, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            if (chipBelow) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                chip()
            }
        }
        if (!chipBelow) chip()
    }
}
