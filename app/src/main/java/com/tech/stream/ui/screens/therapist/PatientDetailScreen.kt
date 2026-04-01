package com.tech.stream.ui.screens.therapist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.supabase.PatientSession
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.TherapistViewModel

@Composable
fun PatientDetailScreen(
    patientId: String,
    onNavigateBack: () -> Unit,
    therapistViewModel: TherapistViewModel = viewModel()
) {
    val detailState by therapistViewModel.detailState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }

    LaunchedEffect(patientId) {
        therapistViewModel.loadPatientDetail(patientId)
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Teal500, Color(0xFF00897B)))
                    )
                    .padding(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(White.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = White
                        )
                    }

                    if (detailState.isLoading) {
                        CircularProgressIndicator(color = White,
                            modifier = Modifier.size(24.dp))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = detailState.patient?.name
                                        ?.firstOrNull()?.uppercase() ?: "P",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = detailState.patient?.name ?: "Patient",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = detailState.patient?.condition
                                        ?: detailState.patient?.strokeType
                                        ?: "No condition noted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = White.copy(alpha = 0.8f)
                                )
                            }
                        }

                        // ── Quick Stats ────────────────────────
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickStatChip(
                                label = "Adherence",
                                value = "${detailState.patient?.adherenceRate ?: 0}%"
                            )
                            QuickStatChip(
                                label = "Sessions",
                                value = "${detailState.patient?.totalSessions ?: 0}"
                            )
                            QuickStatChip(
                                label = "Streak",
                                value = "${detailState.patient?.currentStreak ?: 0}d"
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNoteDialog = true },
                containerColor = Teal500
            ) {
                Icon(Icons.Default.NoteAdd, contentDescription = "Add Note", tint = White)
            }
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate50)
                .padding(paddingValues)
        ) {
            // ── Tab Row ────────────────────────────────────────
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = White,
                contentColor = Teal500
            ) {
                listOf("Overview", "Sessions", "Progress").forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedTab == index)
                                    FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> PatientOverviewTab(detailState = detailState)
                    1 -> PatientSessionsTab(sessions = detailState.sessions)
                    2 -> PatientProgressTab(metrics = detailState.progressMetrics)
                }
            }
        }
    }

    // ── Add Note Dialog ────────────────────────────────────────
    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = {
                Text(
                    "Add Session Note",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Enter your note here...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Teal500,
                        unfocusedBorderColor = Slate200
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (noteText.isNotBlank()) {
                            therapistViewModel.addNote(patientId, noteText)
                            noteText = ""
                            showNoteDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal500)
                ) {
                    Text("Save Note", color = White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Cancel", color = Slate400)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

// ── Overview Tab ──────────────────────────────────────────────────────
@Composable
fun PatientOverviewTab(
    detailState: com.tech.stream.viewmodel.PatientDetailState
) {
    val patient = detailState.patient

    // Profile Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Patient Information",
                style = MaterialTheme.typography.titleSmall,
                color = Slate900,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(color = Slate100)

            DetailRow(label = "Full Name", value = patient?.name ?: "—",
                icon = Icons.Default.Person)
            DetailRow(label = "Age", value = patient?.age?.toString() ?: "—",
                icon = Icons.Default.Cake)
            DetailRow(label = "Stroke Type",
                value = patient?.strokeType ?: "Not specified",
                icon = Icons.Default.MonitorHeart)
            DetailRow(label = "Condition",
                value = patient?.condition ?: "Not specified",
                icon = Icons.Default.MedicalInformation)
            DetailRow(label = "Status",
                value = patient?.status?.replace("_", " ")
                    ?.replaceFirstChar { it.uppercase() } ?: "—",
                icon = Icons.Default.Circle)
            DetailRow(label = "Enrolled",
                value = patient?.enrolledDate ?: "—",
                icon = Icons.Default.CalendarToday)
            DetailRow(label = "Last Session",
                value = patient?.lastSession ?: "No sessions yet",
                icon = Icons.Default.AccessTime)
        }
    }

    // Performance Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Performance Overview",
                style = MaterialTheme.typography.titleSmall,
                color = Slate900,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(color = Slate100)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PerformanceMetricCard(
                    modifier = Modifier.weight(1f),
                    value = "${patient?.adherenceRate ?: 0}%",
                    label = "Adherence",
                    color = SuccessGreen,
                    bgColor = SuccessGreenLight
                )
                PerformanceMetricCard(
                    modifier = Modifier.weight(1f),
                    value = "${patient?.totalSessions ?: 0}",
                    label = "Total Sessions",
                    color = PrimaryBlue,
                    bgColor = Blue50
                )
                PerformanceMetricCard(
                    modifier = Modifier.weight(1f),
                    value = "${patient?.avgAccuracy ?: 0}%",
                    label = "Avg Accuracy",
                    color = Teal500,
                    bgColor = Color(0xFFE0F7FA)
                )
            }
        }
    }
}

// ── Sessions Tab ──────────────────────────────────────────────────────
@Composable
fun PatientSessionsTab(sessions: List<PatientSession>) {
    if (sessions.isEmpty()) {
        EmptyStateCard(
            message = "No sessions recorded yet",
            icon = Icons.Default.FitnessCenter
        )
    } else {
        sessions.forEach { session ->
            SessionHistoryCard(session = session)
        }
    }
}

@Composable
fun SessionHistoryCard(session: PatientSession) {
    val qualityColor = when (session.formQuality) {
        "excellent" -> SuccessGreen
        "good" -> PrimaryBlue
        "needs_work" -> WarningOrange
        else -> Slate400
    }
    val qualityBg = when (session.formQuality) {
        "excellent" -> SuccessGreenLight
        "good" -> Blue50
        "needs_work" -> WarningOrangeLight
        else -> Slate100
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = session.date,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate900,
                    fontWeight = FontWeight.SemiBold
                )
                session.formQuality?.let {
                    Card(
                        shape = RoundedCornerShape(6.dp),
                        colors = CardDefaults.cardColors(containerColor = qualityBg)
                    ) {
                        Text(
                            text = it.replace("_", " ")
                                .replaceFirstChar { c -> c.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = qualityColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(
                                horizontal = 8.dp, vertical = 3.dp
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Slate100)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SessionMetric(
                    label = "Sets",
                    value = "${session.setsCompleted}"
                )
                SessionMetric(
                    label = "Reps",
                    value = "${session.repsCompleted}"
                )
                SessionMetric(
                    label = "Accuracy",
                    value = "${session.accuracyPercent.toInt()}%"
                )
                SessionMetric(
                    label = "Duration",
                    value = "${session.durationMinutes}m"
                )
            }

            session.notes?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Note: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400
                )
            }
        }
    }
}

// ── Progress Tab ──────────────────────────────────────────────────────
@Composable
fun PatientProgressTab(
    metrics: List<com.tech.stream.data.model.ProgressMetric>
) {
    if (metrics.isEmpty()) {
        EmptyStateCard(
            message = "No progress data available yet",
            icon = Icons.Default.TrendingUp
        )
    } else {
        // ROM Progress
        ProgressMetricCard(
            title = "Range of Motion",
            unit = "°",
            values = metrics.map { it.romDegrees },
            dates = metrics.map { it.date },
            color = PrimaryBlue,
            bgColor = Blue50
        )
        // Strength
        ProgressMetricCard(
            title = "Strength Score",
            unit = "/100",
            values = metrics.map { it.strengthScore },
            dates = metrics.map { it.date },
            color = SuccessGreen,
            bgColor = SuccessGreenLight
        )
        // Balance
        ProgressMetricCard(
            title = "Balance Score",
            unit = "/100",
            values = metrics.map { it.balanceScore },
            dates = metrics.map { it.date },
            color = Teal500,
            bgColor = Color(0xFFE0F7FA)
        )
        // Adherence
        ProgressMetricCard(
            title = "Adherence",
            unit = "%",
            values = metrics.map { it.adherencePercent },
            dates = metrics.map { it.date },
            color = WarningOrange,
            bgColor = WarningOrangeLight
        )
    }
}

@Composable
fun ProgressMetricCard(
    title: String,
    unit: String,
    values: List<Int>,
    dates: List<String>,
    color: Color,
    bgColor: Color
) {
    val latest = values.lastOrNull() ?: 0
    val previous = values.dropLast(1).lastOrNull() ?: latest
    val trend = latest - previous

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Slate900,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$latest$unit",
                        style = MaterialTheme.typography.titleMedium,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    if (trend != 0) {
                        Icon(
                            if (trend > 0) Icons.Default.TrendingUp
                            else Icons.Default.TrendingDown,
                            contentDescription = null,
                            tint = if (trend > 0) SuccessGreen else ErrorRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${if (trend > 0) "+" else ""}$trend",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (trend > 0) SuccessGreen else ErrorRed
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Simple bar chart using boxes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val maxVal = values.maxOrNull()?.coerceAtLeast(1) ?: 1
                values.takeLast(14).forEach { value ->
                    val heightFraction = value.toFloat() / maxVal.toFloat()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(heightFraction.coerceAtLeast(0.05f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(color.copy(alpha = 0.7f))
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Last ${values.size} records",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400
            )
        }
    }
}

// ── Reusable Small Components ─────────────────────────────────────────
@Composable
fun QuickStatChip(label: String, value: String) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = White.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = White.copy(alpha = 0.8f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Teal500,
            modifier = Modifier.size(18.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall,
                color = Slate400)
            Text(text = value, style = MaterialTheme.typography.bodyMedium,
                color = Slate900, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun PerformanceMetricCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    color: Color,
    bgColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.8f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun SessionMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = Slate900,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
            fontSize = 10.sp
        )
    }
}