package com.tech.stream.ui.screens.therapist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.TrendingDown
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.Exercise
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.model.SessionWithExercise
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.PatientDetailState
import com.tech.stream.viewmodel.TherapistViewModel
import kotlin.math.roundToInt
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.screens.patient.PatientStatsGate
import com.tech.stream.ui.screens.patient.statPercentText
import com.tech.stream.ui.screens.patient.statText

@Composable
fun PatientDetailScreen(
    patientId: String,
    onNavigateBack: () -> Unit,
    therapistViewModel: TherapistViewModel = viewModel()
) {
    val detailState by therapistViewModel.detailState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showAssignDialog by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }

    LaunchedEffect(patientId) {
        therapistViewModel.loadPatientDetail(patientId)
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Teal500, Color(0xFF00897B))))
                    .padding(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.clip(CircleShape).background(White.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = White)
                    }

                    if (detailState.isLoading) {
                        CircularProgressIndicator(color = White, modifier = Modifier.size(24.dp))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(56.dp).clip(CircleShape).background(White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = detailState.patient?.name?.firstOrNull()?.uppercase() ?: "P",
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // no made-up numbers: the stored statistics are hidden until the patient_stats view exists
                            if (PatientStatsGate.shown) {
                                QuickStatChip("Sessions", statText(detailState.patient?.totalSessions))
                            }
                            QuickStatChip("Assigned", "${detailState.assignedExercises.size}")
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.End
            ) {
                ExtendedFloatingActionButton(
                    onClick = { showAssignDialog = true },
                    containerColor = PrimaryBlue
                ) {
                    Icon(Icons.Default.Add, "Assign Exercise", tint = White)
                    Spacer(Modifier.width(8.dp))
                    Text("Assign Exercise", color = White)
                }
                FloatingActionButton(
                    onClick = { showNoteDialog = true },
                    containerColor = Teal500
                ) {
                    Icon(Icons.AutoMirrored.Filled.NoteAdd, "Add Note", tint = White)
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate50)
                .padding(paddingValues)
        ) {
            TabRow(selectedTabIndex = selectedTab, containerColor = White, contentColor = Teal500) {
                listOf("Overview", "Sessions", "Progress").forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            detailState.assignmentMessage?.let {
                DetailBanner(
                    message = it,
                    icon = Icons.Default.CheckCircle,
                    containerColor = SuccessGreenLight,
                    contentColor = SuccessGreenText
                )
            }
            detailState.error?.let {
                DetailBanner(
                    message = it,
                    icon = Icons.Default.Warning,
                    containerColor = ErrorRedLight,
                    contentColor = ErrorRedText
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> PatientOverviewTab(detailState = detailState, onAssignExercise = { showAssignDialog = true })
                    1 -> PatientSessionsTab(detailState.sessions)
                    else -> PatientProgressTab(detailState.progressMetrics)
                }
            }
        }
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Add Session Note", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Enter your note here...") },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    shape = StreamShapes.Small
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
                ) { Text("Save Note", color = White) }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Cancel", color = Slate400)
                }
            },
            shape = StreamShapes.Large
        )
    }

    if (showAssignDialog) {
        AssignExerciseDialog(
            availableExercises = detailState.availableExercises,
            isAssigning = detailState.isAssigningExercise,
            onDismiss = { showAssignDialog = false },
            onAssign = { exerciseId, sets, reps, durationMinutes, difficulty, instructions ->
                therapistViewModel.assignExerciseToPatient(
                    patientId = patientId,
                    exerciseId = exerciseId,
                    sets = sets,
                    reps = reps,
                    durationMinutes = durationMinutes,
                    difficulty = difficulty,
                    specialInstructions = instructions
                )
                showAssignDialog = false
            }
        )
    }
}

@Composable
fun PatientOverviewTab(
    detailState: PatientDetailState,
    onAssignExercise: () -> Unit
) {
    val patient = detailState.patient

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Patient Information", style = MaterialTheme.typography.titleSmall, color = Slate900, fontWeight = FontWeight.Bold)
            HorizontalDivider(color = Slate100)
            DetailRow("Full Name", patient?.name ?: "—", Icons.Default.Person)
            DetailRow("Age", patient?.age?.toString() ?: "—", Icons.Default.Cake)
            DetailRow("Stroke Type", patient?.strokeType ?: "Not specified", Icons.Default.MonitorHeart)
            DetailRow("Condition", patient?.condition ?: "Not specified", Icons.Default.MedicalInformation)
            DetailRow("Status", patient?.status?.replace("_", " ")?.replaceFirstChar { it.uppercase() } ?: "—", Icons.Default.Circle)
            DetailRow("Enrolled", patient?.enrolledDate ?: "—", Icons.Default.CalendarToday)
            DetailRow("Last Session", patient?.lastSession ?: "No sessions yet", Icons.Default.AccessTime)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Assigned Exercises", style = MaterialTheme.typography.titleSmall, color = Slate900, fontWeight = FontWeight.Bold)
                    Text(
                        text = detailState.activePlan?.name ?: "No active plan yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                }
                Button(
                    onClick = onAssignExercise,
                    shape = StreamShapes.Small,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Icon(Icons.Default.Add, null, tint = White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Assign", color = White)
                }
            }

            if (detailState.assignedExercises.isEmpty()) {
                Text(
                    text = "This patient does not have a live exercise assignment yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400
                )
            } else {
                detailState.assignedExercises.forEachIndexed { index, exercise ->
                    AssignedExerciseRow(exercise)
                    if (index < detailState.assignedExercises.lastIndex) {
                        HorizontalDivider(color = Slate100)
                    }
                }
            }
        }
    }

    if (PatientStatsGate.shown) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = StreamShapes.Large,
            colors = CardDefaults.cardColors(containerColor = White)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Performance Overview", style = MaterialTheme.typography.titleSmall, color = Slate900, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = Slate100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // "Adherence" is gone for good (plans store no frequency); the other two come back with the view.
                    PerformanceMetricCard(Modifier.weight(1f), statText(patient?.totalSessions), "Sessions", PrimaryBlue, Blue50)
                    PerformanceMetricCard(Modifier.weight(1f), statPercentText(patient?.avgAccuracy), "Avg Score", Teal500, Color(0xFFE0F7FA))
                }
            }
        }
    }
}

@Composable
fun PatientSessionsTab(sessions: List<SessionWithExercise>) {
    if (sessions.isEmpty()) {
        EmptyStateCard("No sessions recorded yet", Icons.Default.FitnessCenter)
    } else {
        sessions.forEach { session ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = StreamShapes.Medium,
                colors = CardDefaults.cardColors(containerColor = White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = session.exerciseName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate900,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = session.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        SessionMetric("Sets", "${session.setsCompleted}")
                        SessionMetric("Reps", "${session.repsCompleted}")
                        SessionMetric("Accuracy", session.accuracyPercent?.let { "${it.toInt()}%" } ?: "—")
                        SessionMetric("Duration", "${session.durationMinutes}m")
                    }
                    session.formQuality?.let {
                        Text(
                            text = "Form quality: ${it.replace("_", " ").replaceFirstChar { char -> char.uppercase() }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                    session.notes?.let {
                        Text("Note: $it", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    }
                }
            }
        }
    }
}

@Composable
fun PatientProgressTab(metrics: List<ProgressMetric>) {
    if (metrics.isEmpty()) {
        EmptyStateCard("No progress data available yet", Icons.AutoMirrored.Filled.TrendingUp)
    } else {
        TherapistProgressCard("Range of Motion", "°", metrics.map { it.romDegrees }, PrimaryBlue)
        TherapistProgressCard("Strength Score", "/100", metrics.map { it.strengthScore }, SuccessGreen)
        TherapistProgressCard("Balance Score", "/100", metrics.map { it.balanceScore }, Teal500)
        // no "Adherence" chart: nothing writes progress_metrics.adherence_percent and plans have no frequency to measure it against
    }
}

@Composable
fun AssignedExerciseRow(exercise: AssignedExercise) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.exerciseName, style = MaterialTheme.typography.bodyMedium, color = Slate900, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${exercise.sets} sets x ${exercise.reps} reps • ${exercise.durationMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )
            }
            Card(
                shape = StreamShapes.Chip,
                colors = CardDefaults.cardColors(containerColor = assignmentDifficultyBg(exercise.difficulty))
            ) {
                Text(
                    text = exercise.difficulty.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall,
                    color = assignmentDifficultyColor(exercise.difficulty),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        exercise.specialInstructions?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = Slate500)
        }
    }
}

@Composable
fun TherapistProgressCard(title: String, unit: String, values: List<Double>, color: Color) {
    val latest = values.lastOrNull() ?: 0.0
    val previous = values.dropLast(1).lastOrNull() ?: latest
    val trend = latest - previous

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = StreamShapes.Medium,
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Slate900, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${latest.roundToInt()}$unit", style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
                    if (trend != 0.0) {
                        Icon(
                            if (trend > 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            null,
                            tint = if (trend > 0) SuccessGreen else ErrorRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(60.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val maxVal = values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
                values.takeLast(14).forEach { value ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight((value.toFloat() / maxVal.toFloat()).coerceAtLeast(0.05f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(color.copy(alpha = 0.75f))
                    )
                }
            }
        }
    }
}

@Composable
fun QuickStatChip(label: String, value: String) {
    Card(
        shape = StreamShapes.Chip,
        colors = CardDefaults.cardColors(containerColor = White.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
            )
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = Teal500, modifier = Modifier.size(20.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = Slate900,
                fontWeight = FontWeight.Medium
            )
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
        shape = StreamShapes.Small,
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
        )
    }
}

@Composable
fun DetailBanner(
    message: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = StreamShapes.Small
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = contentColor, modifier = Modifier.size(16.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = contentColor)
        }
    }
}

@Composable
fun AssignExerciseDialog(
    availableExercises: List<Exercise>,
    isAssigning: Boolean,
    onDismiss: () -> Unit,
    onAssign: (String, Int, Int, Int, String, String?) -> Unit
) {
    var selectedExerciseId by remember { mutableStateOf(availableExercises.firstOrNull()?.id.orEmpty()) }
    var exerciseMenuExpanded by remember { mutableStateOf(false) }
    var difficultyMenuExpanded by remember { mutableStateOf(false) }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("10") }
    var durationText by remember { mutableStateOf((availableExercises.firstOrNull()?.durationMinutes ?: 10).toString()) }
    var difficulty by remember { mutableStateOf(availableExercises.firstOrNull()?.difficulty ?: "easy") }
    var specialInstructions by remember { mutableStateOf("") }

    LaunchedEffect(availableExercises) {
        if (selectedExerciseId.isBlank() && availableExercises.isNotEmpty()) {
            val firstExercise = availableExercises.first()
            selectedExerciseId = firstExercise.id
            durationText = firstExercise.durationMinutes.toString()
            difficulty = firstExercise.difficulty
        }
    }

    val selectedExercise = availableExercises.firstOrNull { it.id == selectedExerciseId }
    val sets = setsText.toIntOrNull()
    val reps = repsText.toIntOrNull()
    val duration = durationText.toIntOrNull()
    val isValid = selectedExercise != null && sets != null && sets > 0 && reps != null && reps > 0 && duration != null && duration > 0

    AlertDialog(
        onDismissRequest = { if (!isAssigning) onDismiss() },
        title = { Text("Assign Exercise", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (availableExercises.isEmpty()) {
                    Text("No exercises are available in Supabase yet.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                } else {
                    OutlinedButton(onClick = { exerciseMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedExercise?.name ?: "Select exercise", modifier = Modifier.weight(1f), color = Slate900)
                        Icon(Icons.Default.ArrowDropDown, null, tint = Slate400)
                    }
                    DropdownMenu(expanded = exerciseMenuExpanded, onDismissRequest = { exerciseMenuExpanded = false }) {
                        availableExercises.forEach { exercise ->
                            DropdownMenuItem(
                                text = { Text(exercise.name) },
                                onClick = {
                                    selectedExerciseId = exercise.id
                                    durationText = exercise.durationMinutes.toString()
                                    difficulty = exercise.difficulty
                                    exerciseMenuExpanded = false
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = setsText,
                            onValueChange = { setsText = it.filter(Char::isDigit) },
                            label = { Text("Sets") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = repsText,
                            onValueChange = { repsText = it.filter(Char::isDigit) },
                            label = { Text("Reps") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Minutes") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    OutlinedButton(onClick = { difficultyMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(difficulty.replaceFirstChar { it.uppercase() }, modifier = Modifier.weight(1f), color = Slate900)
                        Icon(Icons.Default.ArrowDropDown, null, tint = Slate400)
                    }
                    DropdownMenu(expanded = difficultyMenuExpanded, onDismissRequest = { difficultyMenuExpanded = false }) {
                        listOf("easy", "medium", "hard").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    difficulty = option
                                    difficultyMenuExpanded = false
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = specialInstructions,
                        onValueChange = { specialInstructions = it },
                        label = { Text("Special Instructions") },
                        placeholder = { Text("Optional coaching notes") },
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        shape = StreamShapes.Small
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid) {
                        onAssign(
                            selectedExerciseId,
                            sets ?: return@Button,
                            reps ?: return@Button,
                            duration ?: return@Button,
                            difficulty,
                            specialInstructions.takeIf { it.isNotBlank() }
                        )
                    }
                },
                enabled = availableExercises.isNotEmpty() && isValid && !isAssigning,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                if (isAssigning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = White)
                } else {
                    Text("Assign", color = White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isAssigning) {
                Text("Cancel", color = Slate400)
            }
        },
        shape = StreamShapes.Large
    )
}

private fun assignmentDifficultyColor(difficulty: String): Color = when (difficulty) {
    "easy" -> SuccessGreenText
    "medium" -> WarningOrangeText
    "hard" -> ErrorRedText
    else -> Slate500
}

private fun assignmentDifficultyBg(difficulty: String): Color = when (difficulty) {
    "easy" -> SuccessGreenLight
    "medium" -> WarningOrangeLight
    "hard" -> ErrorRedLight
    else -> Slate100
}
