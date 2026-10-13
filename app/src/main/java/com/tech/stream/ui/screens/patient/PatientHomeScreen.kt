package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.R
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.components.RefreshOnResume
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.PatientViewModel
import java.time.LocalDate
import java.util.Locale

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
                InlineMessageCard(
                    message = error,
                    icon = Icons.Default.Warning,
                    containerColor = ErrorRedLight,
                    contentColor = ErrorRedText
                )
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(PrimaryBlue, Teal500)
                )
            )
            .padding(24.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Good morning,",
                        style = MaterialTheme.typography.bodyMedium,
                        color = White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = White.copy(alpha = 0.2f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Whatshot,
                                contentDescription = null,
                                tint = White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$streakDisplay day streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = onNotifications) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = White.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out",
                            tint = White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Today's Progress",
                        style = MaterialTheme.typography.bodySmall,
                        color = White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = if (totalExercises > 0) {
                            "$completedExercises/$totalExercises exercises"
                        } else {
                            "No exercise assigned"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = White,
                    trackColor = White.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
fun StatsRow(
    adherence: String = "0%",
    sessions: String = "0",
    streak: String = "0"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            value = adherence,
            label = "Adherence",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            iconColor = SuccessGreen,
            bgColor = SuccessGreenLight
        )
        StatCard(
            modifier = Modifier.weight(1f),
            value = sessions,
            label = "Sessions",
            icon = Icons.Default.FitnessCenter,
            iconColor = PrimaryBlue,
            bgColor = Blue100
        )
        StatCard(
            modifier = Modifier.weight(1f),
            value = streak,
            label = "Day Streak",
            icon = Icons.Default.Whatshot,
            iconColor = WarningOrange,
            bgColor = WarningOrangeLight
        )
    }
}

@Composable
fun StatCard(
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
            // 4dp at the sides: three of these share a 360dp row and their 16sp labels ("Adherence") need the room
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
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
                style = MaterialTheme.typography.titleMedium,
                color = Slate900,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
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
        shape = RoundedCornerShape(20.dp),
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
                    shape = RoundedCornerShape(8.dp),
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
            Card(
                shape = RoundedCornerShape(6.dp),
                colors = CardDefaults.cardColors(containerColor = SuccessGreenLight)
            ) {
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelMedium,
                    color = SuccessGreenText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            TextButton(
                onClick = { startAssignedExercise(exercise, onStartExercise) }
            ) {
                Text(
                    text = "Start",
                    color = PrimaryBlueText,
                    fontWeight = FontWeight.SemiBold
                )
            }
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
        shape = RoundedCornerShape(20.dp),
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
                        .clip(RoundedCornerShape(14.dp))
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
                        .clip(RoundedCornerShape(14.dp))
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
                Button(
                    onClick = { startAssignedExercise(nextExercise, onStartExercise) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid)
                ) {
                    Text("Start", color = White, fontWeight = FontWeight.SemiBold)
                }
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
        shape = RoundedCornerShape(20.dp),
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
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = scoreBackground(session.score)
                            )
                        ) {
                            Text(
                                text = "${session.completionPercent.toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = scoreColor(session.score),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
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
fun InlineMessageCard(
    message: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = message,
                color = contentColor,
                style = MaterialTheme.typography.bodySmall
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

@Composable
fun BottomNavBar(
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {}
) {
    NavigationBar(
        containerColor = White,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
            label = { Text("Home", style = MaterialTheme.typography.labelMedium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlueText,
                selectedTextColor = PrimaryBlueText,
                indicatorColor = Blue50,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary
            )
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = { Icon(Icons.Default.FitnessCenter, contentDescription = "Exercises") },
            label = { Text("Exercises", style = MaterialTheme.typography.labelMedium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlueText,
                selectedTextColor = PrimaryBlueText,
                indicatorColor = Blue50,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary
            )
        )
        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = { Icon(Icons.Default.BarChart, contentDescription = "Progress") },
            label = { Text("Progress", style = MaterialTheme.typography.labelMedium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlueText,
                selectedTextColor = PrimaryBlueText,
                indicatorColor = Blue50,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary
            )
        )
        NavigationBarItem(
            selected = selectedTab == 3,
            onClick = { onTabSelected(3) },
            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
            label = { Text("Profile", style = MaterialTheme.typography.labelMedium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlueText,
                selectedTextColor = PrimaryBlueText,
                indicatorColor = Blue50,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary
            )
        )
    }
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

private fun scoreColor(score: String): Color = when (score) {
    "Excellent" -> SuccessGreenText
    "Good" -> PrimaryBlueText
    "Fair" -> WarningOrangeText
    else -> ErrorRedText
}

private fun scoreBackground(score: String): Color = when (score) {
    "Excellent" -> SuccessGreenLight
    "Good" -> Blue50
    "Fair" -> WarningOrangeLight
    else -> ErrorRedLight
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
