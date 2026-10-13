package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.R
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.components.BottomBarItem
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.components.RefreshOnResume
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.StreamBottomBar
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.scoreChipColors
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.PatientViewModel
import java.time.LocalDate
import java.util.Locale
import com.tech.stream.ui.theme.StreamShapes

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
    val scrollState = rememberScrollState()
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

    val assignedExercises = patientState.assignedExercises.sortedBy { it.orderIndex }
    val completedExerciseIdsToday = patientState.completedExerciseIdsToday
    val completedExercisesToday = assignedExercises.count {
        it.exerciseId in completedExerciseIdsToday
    }
    val nextExercise = assignedExercises.firstOrNull {
        it.exerciseId !in completedExerciseIdsToday
    } ?: assignedExercises.firstOrNull()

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate50)
                .verticalScroll(scrollState)
        ) {
            HeaderSection(
                onSignOut = onSignOut,
                onNotifications = onNotificationsScreen,
                displayName = patientViewModel.getDisplayName(),
                streakDisplay = patientViewModel.getStreakDisplay(),
                completedExercises = completedExercisesToday,
                totalExercises = assignedExercises.size
            )
            StatsRow(
                adherence = patientViewModel.getAdherenceDisplay(),
                sessions = patientViewModel.getTotalSessionsDisplay(),
                streak = patientViewModel.getStreakDisplay()
            )

            if (patientState.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    color = PrimaryBlueSolid,
                    trackColor = Blue50
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            patientState.error?.let { error ->
                InlineMessage(message = error, icon = Icons.Default.Warning)
                Spacer(modifier = Modifier.height(12.dp))
            }

            TodaysPlanCard(
                assignedExercises = assignedExercises,
                completedExerciseIdsToday = completedExerciseIdsToday,
                onStartExercise = onStartExercise
            )
            QuickStartSection(
                nextExercise = nextExercise,
                onStartExercise = onStartExercise
            )
            HelpEntryCards(onHelp = onHelpScreen, onMessages = onMessagesScreen)
            RecentActivityCard(recentSessions = patientState.recentSessions)
            CaregiverModeEntryCard(onClick = onCaregiverModeScreen)
            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}

private fun startAssignedExercise(
    assignedExercise: AssignedExercise,
    onStartExercise: (AssignedExercise) -> Unit
) {
    onStartExercise(assignedExercise)
}

@Composable
fun HeaderSection(
    onSignOut: () -> Unit,
    onNotifications: () -> Unit = {},
    displayName: String = "Patient",
    streakDisplay: String = "0",
    completedExercises: Int = 0,
    totalExercises: Int = 0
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
            HomeGreeting(displayName, Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(Spacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StreakPill(streakDisplay, Modifier.weight(1f, fill = false))
                HeaderActions(onNotifications, onSignOut)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeGreeting(displayName, Modifier.weight(1f))
                HeaderActions(onNotifications, onSignOut)
            }
            Spacer(modifier = Modifier.height(Spacing.sm))
            StreakPill(streakDisplay)
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        val progressLabel = "Today's Progress"
        val progressValue = if (totalExercises > 0) {
            "$completedExercises/$totalExercises exercises"
        } else {
            "No exercise assigned"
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
private fun HomeGreeting(displayName: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = "Good morning,",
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
                text = "$streakDisplay day streak",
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
                contentDescription = "Notifications",
                tint = White
            )
        }
        IconButton(onClick = onSignOut) {
            Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = "Sign Out",
                tint = White
            )
        }
    }
}

@Composable
fun StatsRow(
    adherence: String = "0%",
    sessions: String = "0",
    streak: String = "0"
) {
    StatCardRow(
        items = listOf(
            StatItem(adherence, "Adherence", Icons.AutoMirrored.Filled.TrendingUp, SuccessGreenText, SuccessGreenLight),
            StatItem(sessions, "Sessions", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
            StatItem(streak, "Day Streak", Icons.Default.Whatshot, WarningOrangeText, WarningOrangeLight)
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
            .padding(horizontal = 16.dp),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Plan",
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900,
                    fontWeight = FontWeight.Bold
                )
                Card(
                    shape = StreamShapes.Chip,
                    colors = CardDefaults.cardColors(containerColor = Blue50)
                ) {
                    Text(
                        text = "${assignedExercises.size} exercises",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryBlueText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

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
                            modifier = Modifier.padding(vertical = 8.dp),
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                tint = if (isDone) SuccessGreen else Slate400,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.exerciseName,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDone) TextSecondary else Slate900,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.Medium
            )
            Text(
                text = buildExerciseLoadSummary(exercise),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            buildExerciseAssignmentDetails(exercise)?.let { detailSummary ->
                Text(
                    text = detailSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate500
                )
            }
            exercise.specialInstructions?.takeIf { it.isNotBlank() }?.let { instructions ->
                Text(
                    text = instructions,
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate500
                )
            }
        }
        if (isDone) {
            StatusChip(text = "Done", colors = ChipColors.Success, icon = Icons.Default.Check)
        } else {
            StreamButton(
                text = "Start",
                onClick = { startAssignedExercise(exercise, onStartExercise) },
                variant = ButtonVariant.Tertiary
            )
        }
    }
}

@Composable
fun QuickStartSection(
    nextExercise: AssignedExercise?,
    onStartExercise: (AssignedExercise) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        if (nextExercise == null) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(StreamShapes.Medium)
                        .background(Slate100),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Waiting for a plan",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your therapist will assign exercises here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(StreamShapes.Medium)
                        .background(Blue50),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Continue Session",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${nextExercise.exerciseName} • ${buildExerciseLoadSummary(nextExercise)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StreamButton(
                    text = "Start",
                    onClick = { startAssignedExercise(nextExercise, onStartExercise) }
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
            .padding(horizontal = 16.dp),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Recent Activity",
                style = MaterialTheme.typography.titleMedium,
                color = Slate900,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (recentSessions.isEmpty()) {
                Text(
                    text = "Your completed sessions will appear here once you start exercising.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                recentSessions.take(5).forEachIndexed { index, session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sessionDayLabel(session.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate900,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${session.exerciseName} • ${session.repsCompleted}/${session.targetReps} reps",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                        StatusChip(
                            text = "${session.completionPercent.toInt()}%",
                            colors = scoreChipColors(session.score)
                        )
                    }
                    if (index < recentSessions.take(5).lastIndex) {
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
        iconColor = Purple500,
        iconBackground = Purple100,
        title = "Caregiver mode",
        subtitle = "Supervise today's session together",
        onClick = onClick
    )
}

/** Help and Messaging shortcuts on Home, so neither is buried behind Profile -> Help. */
@Composable
fun HelpEntryCards(onHelp: () -> Unit, onMessages: () -> Unit) {
    Column(
        modifier = Modifier.padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HomeEntryCard(
            icon = Icons.AutoMirrored.Filled.Message,
            iconColor = PrimaryBlue,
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
            .padding(horizontal = 16.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate900,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Slate400,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EmptyPlanState() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Assignment,
            contentDescription = null,
            tint = Slate300,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = "No exercises assigned yet",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate500,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "Your therapist can assign exercises from the live patient record.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

private val patientTabs = listOf(
    BottomBarItem("Home", Icons.Default.Home),
    BottomBarItem("Exercises", Icons.Default.FitnessCenter),
    BottomBarItem("Progress", Icons.Default.BarChart),
    BottomBarItem("Profile", Icons.Default.Person)
)

@Composable
fun BottomNavBar(
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {}
) {
    StreamBottomBar(
        items = patientTabs,
        selectedIndex = selectedTab,
        onSelect = onTabSelected
    )
}

private fun sessionDayLabel(createdAt: String?): String {
    val today = LocalDate.now()
    val dateString = createdAt?.take(10).orEmpty()
    return when (dateString) {
        today.toString() -> "Today"
        today.minusDays(1).toString() -> "Yesterday"
        else -> dateString.ifBlank { "Recent session" }
    }
}

private fun buildExerciseLoadSummary(exercise: AssignedExercise): String {
    val parts = mutableListOf("${exercise.sets} sets", "${exercise.reps} reps")
    parts += formatAssignedDuration(exercise.durationSeconds)
    return parts.joinToString(" • ")
}

private fun buildExerciseAssignmentDetails(exercise: AssignedExercise): String? {
    val details = mutableListOf<String>()
    formatAssignedRom(exercise.romMinDegrees, exercise.romMaxDegrees)?.let(details::add)
    if (exercise.targetJoints.isNotEmpty()) {
        details += "Joints: ${exercise.targetJoints.joinToString(", ")}"
    }
    if (!exercise.videoUrl.isNullOrBlank()) {
        details += "Video available"
    }
    return details.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}

private fun formatAssignedDuration(durationSeconds: Int): String = when {
    durationSeconds <= 0 -> "Self-paced"
    durationSeconds < 60 -> "${durationSeconds}s"
    durationSeconds % 60 == 0 -> "${durationSeconds / 60} min"
    else -> "${kotlin.math.ceil(durationSeconds / 60.0).toInt()} min"
}

private fun formatAssignedRom(romMinDegrees: Double?, romMaxDegrees: Double?): String? = when {
    romMinDegrees == null && romMaxDegrees == null -> null
    romMinDegrees != null && romMaxDegrees != null ->
        "ROM ${formatDegrees(romMinDegrees)}-${formatDegrees(romMaxDegrees)}"
    romMinDegrees != null -> "ROM ${formatDegrees(romMinDegrees)}+"
    else -> "ROM up to ${formatDegrees(romMaxDegrees ?: 0.0)}"
}

private fun formatDegrees(value: Double): String {
    return if (value == value.toInt().toDouble()) {
        "${value.toInt()}°"
    } else {
        "${String.format(Locale.US, "%.1f", value)}°"
    }
}
