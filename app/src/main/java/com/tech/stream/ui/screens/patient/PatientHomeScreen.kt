package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.viewmodel.PatientViewModel

@Composable
fun PatientHomeScreen(
    onStartExercise: () -> Unit,
    onProgressScreen: () -> Unit,
    onProfileScreen: () -> Unit,
    onSignOut: () -> Unit,
    patientViewModel: PatientViewModel = viewModel()
) {
    val scrollState = rememberScrollState()
    var selectedTab by remember { mutableIntStateOf(0) }

    // ✅ Declared INSIDE the composable
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            BottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> selectedTab = 0
                        1 -> { selectedTab = 1; onStartExercise() }
                        2 -> { selectedTab = 2; onProgressScreen() }
                        3 -> { selectedTab = 3; onProfileScreen() }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate50)
                .verticalScroll(scrollState)
                .padding(paddingValues)
        ) {
            // ✅ Pass real data down as parameters
            HeaderSection(
                onSignOut = onSignOut,
                displayName = patientViewModel.getDisplayName(),
                streakDisplay = patientViewModel.getStreakDisplay()
            )
            StatsRow(
                adherence = patientViewModel.getAdherenceDisplay(),
                sessions = patientViewModel.getTotalSessionsDisplay(),
                streak = patientViewModel.getStreakDisplay()
            )
            TodaysPlanCard(onStartExercise = onStartExercise)
            QuickStartSection(onStartExercise = onStartExercise)
            RecentActivityCard()
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Header ────────────────────────────────────────────────────────────
@Composable
fun HeaderSection(
    onSignOut: () -> Unit,
    displayName: String = "Patient",        // ✅ real name from DB
    streakDisplay: String = "0"             // ✅ real streak from DB
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PrimaryBlue, Color(0xFF0284C7))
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
                        text = displayName,                        // ✅ real name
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
                            modifier = Modifier.padding(
                                horizontal = 12.dp, vertical = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "🔥", fontSize = 14.sp)
                            Text(
                                text = "$streakDisplay day streak", // ✅ real streak
                                style = MaterialTheme.typography.labelSmall,
                                color = White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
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
                        text = "2/4 exercises",
                        style = MaterialTheme.typography.bodySmall,
                        color = White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { 0.5f },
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

// ── Stats Row ─────────────────────────────────────────────────────────
@Composable
fun StatsRow(
    adherence: String = "0%",              // ✅ real adherence from DB
    sessions: String = "0",               // ✅ real session count from DB
    streak: String = "0"                  // ✅ real streak from DB
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            value = adherence,             // ✅
            label = "Adherence",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            iconColor = SuccessGreen,
            bgColor = SuccessGreenLight
        )
        StatCard(
            modifier = Modifier.weight(1f),
            value = sessions,              // ✅
            label = "Sessions",
            icon = Icons.Default.FitnessCenter,
            iconColor = PrimaryBlue,
            bgColor = Blue100
        )
        StatCard(
            modifier = Modifier.weight(1f),
            value = streak,                // ✅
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
                style = MaterialTheme.typography.titleMedium,
                color = Slate900,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate400
            )
        }
    }
}

// ── Today's Plan ──────────────────────────────────────────────────────
@Composable
fun TodaysPlanCard(onStartExercise: () -> Unit) {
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
                        text = "4 exercises",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val exercises = listOf(
                Triple("Shoulder Flexion", "3 sets × 10 reps", true),
                Triple("Elbow Extension", "2 sets × 15 reps", true),
                Triple("Wrist Rotation", "3 sets × 12 reps", false),
                Triple("Grip Strengthening", "4 sets × 8 reps", false)
            )

            exercises.forEachIndexed { index, (name, detail, done) ->
                ExerciseItem(name = name, detail = detail, isDone = done)
                if (index < exercises.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = Slate100
                    )
                }
            }
        }
    }
}

@Composable
fun ExerciseItem(name: String, detail: String, isDone: Boolean) {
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
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDone) Slate400 else Slate900,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.Medium
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = Slate400
            )
        }
        if (isDone) {
            Card(
                shape = RoundedCornerShape(6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SuccessGreenLight
                )
            ) {
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessGreenText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ── Quick Start ───────────────────────────────────────────────────────
@Composable
fun QuickStartSection(onStartExercise: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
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
                    text = "Wrist Rotation • Next up",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400
                )
            }
            Button(
                onClick = onStartExercise,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Text("Start", color = White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ── Recent Activity ───────────────────────────────────────────────────
@Composable
fun RecentActivityCard() {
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

            val activities = listOf(
                Triple("Yesterday", "Completed 4/4 exercises", "100%"),
                Triple("2 days ago", "Completed 3/4 exercises", "75%"),
                Triple("3 days ago", "Completed 4/4 exercises", "100%")
            )

            activities.forEach { (day, desc, score) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = day,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate900,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (score == "100%")
                                SuccessGreenLight else WarningOrangeLight
                        )
                    ) {
                        Text(
                            text = score,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (score == "100%")
                                SuccessGreenText else WarningOrangeText,
                            modifier = Modifier.padding(
                                horizontal = 8.dp, vertical = 4.dp
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (day != activities.last().first) {
                    HorizontalDivider(color = Slate100)
                }
            }
        }
    }
}

// ── Bottom Nav ────────────────────────────────────────────────────────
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
            label = { Text("Home", style = MaterialTheme.typography.labelSmall) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                indicatorColor = Blue50,
                unselectedIconColor = Slate400,
                unselectedTextColor = Slate400
            )
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = { Icon(Icons.Default.FitnessCenter, contentDescription = "Exercises") },
            label = { Text("Exercises", style = MaterialTheme.typography.labelSmall) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                indicatorColor = Blue50,
                unselectedIconColor = Slate400,
                unselectedTextColor = Slate400
            )
        )
        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = { Icon(Icons.Default.BarChart, contentDescription = "Progress") },
            label = { Text("Progress", style = MaterialTheme.typography.labelSmall) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                indicatorColor = Blue50,
                unselectedIconColor = Slate400,
                unselectedTextColor = Slate400
            )
        )
        NavigationBarItem(
            selected = selectedTab == 3,
            onClick = { onTabSelected(3) },
            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
            label = { Text("Profile", style = MaterialTheme.typography.labelSmall) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                indicatorColor = Blue50,
                unselectedIconColor = Slate400,
                unselectedTextColor = Slate400
            )
        )
    }
}