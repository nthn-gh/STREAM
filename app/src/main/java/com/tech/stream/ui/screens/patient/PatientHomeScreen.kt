package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SupervisedUserCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.R
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.components.BottomBarItem
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.ConfirmDialog
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.components.RefreshOnResume
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.StreamBottomBar
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.ErrorRedText
import com.tech.stream.ui.theme.OnHeaderScrim
import com.tech.stream.ui.theme.Purple100
import com.tech.stream.ui.theme.PurpleText
import com.tech.stream.ui.theme.PrimaryBlueSolid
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
import com.tech.stream.viewmodel.PatientViewModel
import java.time.LocalTime
import com.tech.stream.ui.components.chipColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientHomeScreen(
    onStartExercise: (AssignedExercise) -> Unit,
    onExercisesScreen: () -> Unit,
    onProgressScreen: () -> Unit,
    onProfileScreen: () -> Unit,
    onSignOut: () -> Unit,
    onNotificationsScreen: () -> Unit = {},
    onCaregiverModeScreen: () -> Unit = {},
    onHelpScreen: () -> Unit = {},
    onMessagesScreen: () -> Unit = {},
    patientViewModel: PatientViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(patientState.isLoading) {
        if (!patientState.isLoading) isRefreshing = false
    }

    RefreshOnResume {
        patientViewModel.loadPatientData(forceRefresh = true)
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> selectedTab = 0
                        1 -> {
                            selectedTab = 1
                            onExercisesScreen()
                        }
                        2 -> {
                            selectedTab = 2
                            onProgressScreen()
                        }
                        3 -> {
                            selectedTab = 3
                            onProfileScreen()
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                patientViewModel.loadPatientData(forceRefresh = true)
            },
            state = pullToRefreshState,
            modifier = Modifier.padding(paddingValues),
        ) {
            PatientHomeContent(
                displayName = patientViewModel.getDisplayName(),
                stats = if (PatientStatsGate.shown) {
                    HomeStats(sessions = patientViewModel.getTotalSessionsDisplay(), streak = patientViewModel.getStreakDisplay())
                } else null,
                assignedExercises = patientState.assignedExercises.sortedBy { it.orderIndex },
                completedExerciseIdsToday = patientState.completedExerciseIdsToday,
                recentSessions = patientState.recentSessions,
                isLoading = patientState.isLoading,
                error = patientState.error,
                onSignOut = onSignOut,
                onNotifications = onNotificationsScreen,
                onStartExercise = onStartExercise,
                onHelp = onHelpScreen,
                onMessages = onMessagesScreen,
                onCaregiverMode = onCaregiverModeScreen
            )
        }
    }
}

/**
 * Everything on Home, with the data passed in. The one thing to do next comes first: the next
 * exercise and its Start button sit straight under the header, before the stats and the list.
 */
@Composable
internal fun PatientHomeContent(
    displayName: String,
    /** The stat row and the streak pill, or null to hide both (see [PatientStatsGate]). */
    stats: HomeStats?,
    assignedExercises: List<AssignedExercise>,
    completedExerciseIdsToday: Set<String>,
    recentSessions: List<SessionHistoryItem>,
    isLoading: Boolean,
    error: String?,
    /** Called only after the patient confirms in the dialog. */
    onSignOut: () -> Unit,
    onNotifications: () -> Unit,
    onStartExercise: (AssignedExercise) -> Unit,
    onHelp: () -> Unit,
    onMessages: () -> Unit,
    onCaregiverMode: () -> Unit,
    modifier: Modifier = Modifier,
    greetingHour: Int = LocalTime.now().hour
) {
    val completedToday = assignedExercises.count { it.exerciseId in completedExerciseIdsToday }
    val nextExercise = assignedExercises.firstOrNull { it.exerciseId !in completedExerciseIdsToday }
        ?: assignedExercises.firstOrNull()
    // Signing out asks first: the button sits next to the bell and one stray tap must not end the session.
    var showSignOutDialog by remember { mutableStateOf(false) }

    if (showSignOutDialog) {
        ConfirmDialog(
            icon = Icons.AutoMirrored.Filled.Logout,
            title = stringResource(R.string.sign_out_title),
            message = stringResource(R.string.sign_out_message),
            confirmLabel = stringResource(R.string.home_sign_out),
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        HeaderSection(
            onSignOut = { showSignOutDialog = true },
            onNotifications = onNotifications,
            displayName = displayName,
            streakDisplay = stats?.streak,
            completedExercises = completedToday,
            totalExercises = assignedExercises.size,
            greetingHour = greetingHour
        )

        if (isLoading) {
            Spacer(modifier = Modifier.height(Spacing.md))
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                color = PrimaryBlueSolid,
                trackColor = Blue50
            )
        }

        error?.let {
            Spacer(modifier = Modifier.height(Spacing.md))
            InlineMessage(message = it, icon = Icons.Default.Warning)
        }

        QuickStartSection(nextExercise = nextExercise, onStartExercise = onStartExercise)
        TodaysPlanCard(
            assignedExercises = assignedExercises,
            completedExerciseIdsToday = completedExerciseIdsToday,
            onStartExercise = onStartExercise
        )
        stats?.let { StatsRow(sessions = it.sessions, streak = it.streak) }
        HelpEntryCards(onHelp = onHelp, onMessages = onMessages)
        RecentActivityCard(recentSessions = recentSessions)
        CaregiverModeEntryCard(onClick = onCaregiverMode)
        Spacer(modifier = Modifier.height(Spacing.xxl))
    }
}

@Composable
fun HeaderSection(
    onSignOut: () -> Unit,
    onNotifications: () -> Unit = {},
    displayName: String = "Patient",
    /** "N day streak", or null when it is not known or not shown: no pill rather than a made-up 0. */
    streakDisplay: String? = null,
    completedExercises: Int = 0,
    totalExercises: Int = 0,
    greetingHour: Int = LocalTime.now().hour
) {
    val progress = if (totalExercises > 0) {
        completedExercises.toFloat() / totalExercises.toFloat()
    } else {
        0f
    }
    // With larger text the greeting, the streak and the two buttons cannot share one row.
    val stacked = isLargeText()

    HeaderSurface {
        if (stacked) {
            HomeGreeting(displayName, greetingHour, Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(Spacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (streakDisplay != null) StreakPill(streakDisplay, Modifier.weight(1f, fill = false)) else Spacer(Modifier.weight(1f))
                HeaderActions(onNotifications, onSignOut)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeGreeting(displayName, greetingHour, Modifier.weight(1f))
                HeaderActions(onNotifications, onSignOut)
            }
            if (streakDisplay != null) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                StreakPill(streakDisplay)
            }
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        val progressLabel = stringResource(R.string.home_today_progress)
        val progressValue = if (totalExercises > 0) {
            stringResource(R.string.home_progress_count, completedExercises, totalExercises)
        } else {
            stringResource(R.string.home_no_exercise_assigned)
        }
        if (stacked) {
            Text(text = progressLabel, style = MaterialTheme.typography.bodyMedium, color = White)
            Text(
                text = progressValue,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = White
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = progressLabel, style = MaterialTheme.typography.bodyMedium, color = White)
                Text(
                    text = progressValue,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = White
                )
            }
        }
        Spacer(modifier = Modifier.height(Spacing.xs))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(StreamShapes.XSmall),
            color = White,
            trackColor = OnHeaderScrim
        )
    }
}

@Composable
private fun HomeGreeting(displayName: String, hour: Int, modifier: Modifier = Modifier) {
    val greeting = when {
        hour < 12 -> R.string.home_greeting_morning
        hour < 18 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
    Column(modifier = modifier) {
        Text(
            text = stringResource(greeting),
            style = MaterialTheme.typography.bodyMedium,
            color = White
        )
        Text(
            text = displayName,
            style = MaterialTheme.typography.titleLarge,
            color = White,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** "3 day streak": white on a darkened chip (6.5:1), not on a lightened one (3.4:1). */
@Composable
private fun StreakPill(streakDisplay: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = StreamShapes.Large,
        color = OnHeaderScrim
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Icon(
                Icons.Default.Whatshot,
                contentDescription = null,
                tint = White,
                modifier = Modifier.size(Spacing.lg)
            )
            Text(
                text = stringResource(R.string.home_streak, streakDisplay),
                style = MaterialTheme.typography.labelMedium,
                color = White,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

@Composable
private fun HeaderActions(onNotifications: () -> Unit, onSignOut: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onNotifications) {
            Icon(
                Icons.Default.Notifications,
                contentDescription = stringResource(R.string.home_notifications),
                tint = White
            )
        }
        IconButton(onClick = onSignOut) {
            Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = stringResource(R.string.home_sign_out),
                tint = White
            )
        }
    }
}

@Composable
fun StatsRow(
    sessions: String?,
    streak: String?
) {
    // "Plan followed" is gone: plans store no frequency, so there is nothing to follow it against.
    StatCardRow(
        items = listOf(
            StatItem(sessions ?: STAT_UNKNOWN, stringResource(R.string.stat_sessions), Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
            StatItem(streak ?: STAT_UNKNOWN, stringResource(R.string.stat_days_in_row), Icons.Default.Whatshot, WarningOrangeText, WarningOrangeLight)
        ),
        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
    )
}

@Composable
fun TodaysPlanCard(
    assignedExercises: List<AssignedExercise>,
    completedExerciseIdsToday: Set<String>,
    onStartExercise: (AssignedExercise) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(Spacing.xl)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_todays_plan),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                StatusChip(
                    text = pluralStringResource(R.plurals.plural_exercises, assignedExercises.size, assignedExercises.size),
                    colors = ChipColors.Info
                )
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            if (assignedExercises.isEmpty()) {
                EmptyPlanState()
            } else {
                assignedExercises.forEachIndexed { index, exercise ->
                    AssignedExerciseItem(
                        exercise = exercise,
                        isDone = exercise.exerciseId in completedExerciseIdsToday,
                        onStartExercise = onStartExercise
                    )
                    if (index < assignedExercises.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = Spacing.sm),
                            color = Slate100
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AssignedExerciseItem(
    exercise: AssignedExercise,
    isDone: Boolean,
    onStartExercise: (AssignedExercise) -> Unit
) {
    // Start / Done sits beside the text, or under it at large text so the name is not squeezed.
    val below = isLargeText()
    val action = @Composable {
        if (isDone) {
            StatusChip(
                text = stringResource(R.string.status_done),
                colors = ChipColors.Success,
                icon = Icons.Default.Check
            )
        } else {
            StreamButton(
                text = stringResource(R.string.action_start),
                onClick = { onStartExercise(exercise) },
                variant = ButtonVariant.Tertiary
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = if (below) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isDone) SuccessGreenLight else Slate100),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isDone) Icons.Default.Check else Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = if (isDone) SuccessGreenText else TextSecondary,
                modifier = Modifier.size(Spacing.lg)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.exerciseName,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDone) TextSecondary else TextPrimary,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.Medium
            )
            Text(
                text = exerciseLoadSummary(exercise),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            exerciseAssignmentDetails(exercise)?.let { detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            exercise.specialInstructions?.takeIf { it.isNotBlank() }?.let { instructions ->
                Text(
                    text = instructions,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            if (below) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                action()
            }
        }
        if (!below) action()
    }
}

/** "How far to move: 30°–90° • Joints to work: Elbow • Demo video available" (only what the therapist set). */
@Composable
private fun exerciseAssignmentDetails(exercise: AssignedExercise): String? {
    val details = listOfNotNull(
        exerciseRomText(exercise.romMinDegrees, exercise.romMaxDegrees),
        exercise.targetJoints.takeIf { it.isNotEmpty() }
            ?.let { stringResource(R.string.exercise_joints, it.joinToString(", ")) },
        if (!exercise.videoUrl.isNullOrBlank()) stringResource(R.string.exercise_demo_available) else null
    )
    return details.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}

/** The next exercise and the one big Start button. Straight under the header. */
@Composable
fun QuickStartSection(
    nextExercise: AssignedExercise?,
    onStartExercise: (AssignedExercise) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.lg),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(Spacing.xl)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(StreamShapes.Medium)
                        .background(if (nextExercise == null) Slate100 else Blue50),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (nextExercise == null) Icons.Default.AssignmentTurnedIn else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (nextExercise == null) TextSecondary else PrimaryBlueText,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (nextExercise == null) R.string.home_waiting_title else R.string.home_next_title
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (nextExercise == null) {
                            stringResource(R.string.home_waiting_message)
                        } else {
                            "${nextExercise.exerciseName} • ${exerciseLoadSummary(nextExercise)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (nextExercise != null) {
                Spacer(modifier = Modifier.height(Spacing.lg))
                StreamButton(
                    text = stringResource(R.string.action_start),
                    onClick = { onStartExercise(nextExercise) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.PlayArrow
                )
            }
        }
    }
}

@Composable
fun RecentActivityCard(recentSessions: List<SessionHistoryItem>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(Spacing.xl)) {
            Text(
                text = stringResource(R.string.home_recent_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(Spacing.md))

            if (recentSessions.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_recent_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                val chipBelow = isLargeText()
                val shown = recentSessions.take(5)
                shown.forEachIndexed { index, session ->
                    val chip = @Composable {
                        StatusChip(
                            text = "${session.completionPercent.toInt()}%",
                            colors = session.band.chipColors
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = if (chipBelow) Alignment.Top else Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sessionDayText(session.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(
                                    R.string.home_recent_detail,
                                    session.exerciseName,
                                    session.repsCompleted,
                                    session.targetReps
                                ),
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
                    if (index < shown.lastIndex) {
                        HorizontalDivider(color = Slate100)
                    }
                }
            }
        }
    }
}

@Composable
fun CaregiverModeEntryCard(onClick: () -> Unit) {
    HomeEntryCard(
        icon = Icons.Default.SupervisedUserCircle,
        iconColor = PurpleText,
        iconBackground = Purple100,
        title = stringResource(R.string.home_caregiver_title),
        subtitle = stringResource(R.string.home_caregiver_subtitle),
        onClick = onClick
    )
}

/** Help and Messaging shortcuts on Home, so neither is buried behind Profile -> Help. */
@Composable
fun HelpEntryCards(onHelp: () -> Unit, onMessages: () -> Unit) {
    Column(
        modifier = Modifier.padding(bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        HomeEntryCard(
            icon = Icons.AutoMirrored.Filled.Message,
            iconColor = PrimaryBlueText,
            iconBackground = Blue50,
            title = stringResource(R.string.home_messages_title),
            subtitle = stringResource(R.string.home_messages_subtitle),
            onClick = onMessages
        )
        HomeEntryCard(
            icon = Icons.AutoMirrored.Filled.Help,
            iconColor = ErrorRedText,
            iconBackground = ErrorRedLight,
            title = stringResource(R.string.home_help_title),
            subtitle = stringResource(R.string.home_help_subtitle),
            onClick = onHelp
        )
    }
}

@Composable
private fun HomeEntryCard(
    icon: ImageVector,
    iconColor: Color,
    iconBackground: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg)
            .clickable(role = Role.Button, onClick = onClick),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(StreamShapes.Small)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(Spacing.xxl)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(Spacing.xl)
            )
        }
    }
}

@Composable
fun EmptyPlanState() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Assignment,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = stringResource(R.string.home_empty_plan_title),
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = stringResource(R.string.home_empty_plan_message),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
fun BottomNavBar(
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {}
) {
    val tabs = listOf(
        BottomBarItem(stringResource(R.string.nav_home), Icons.Default.Home),
        BottomBarItem(stringResource(R.string.nav_exercises), Icons.Default.FitnessCenter),
        BottomBarItem(stringResource(R.string.nav_progress), Icons.Default.BarChart),
        BottomBarItem(stringResource(R.string.nav_profile), Icons.Default.Person)
    )
    StreamBottomBar(
        items = tabs,
        selectedIndex = selectedTab,
        onSelect = onTabSelected
    )
}
