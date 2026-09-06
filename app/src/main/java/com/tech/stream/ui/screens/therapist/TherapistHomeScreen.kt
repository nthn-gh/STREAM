package com.tech.stream.ui.screens.therapist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import com.tech.stream.data.model.Alert
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.TherapistViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TherapistHomeScreen(
    onSignOut: () -> Unit,
    onPatientClick: (String) -> Unit,
    therapistViewModel: TherapistViewModel = viewModel()
) {
    val state by therapistViewModel.state.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) isRefreshing = false
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = White, tonalElevation = 8.dp) {
                listOf(
                    Triple(Icons.Default.Dashboard, "Dashboard", 0),
                    Triple(Icons.Default.People, "Patients", 1),
                    Triple(Icons.Default.Notifications, "Alerts", 2),
                    Triple(Icons.Default.Person, "Profile", 3)
                ).forEach { (icon, label, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = {
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Teal500,
                            selectedTextColor = Teal500,
                            indicatorColor = Color(0xFFE0F7FA),
                            unselectedIconColor = Slate400,
                            unselectedTextColor = Slate400
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                therapistViewModel.loadDashboard()
            },
            state = pullToRefreshState,
            modifier = Modifier.padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Slate50)
                    .verticalScroll(rememberScrollState())
            ) {
                when (selectedTab) {
                    0 -> TherapistDashboardTab(
                        state = state,
                        therapistViewModel = therapistViewModel,
                        onPatientClick = onPatientClick,
                        onSignOut = onSignOut
                    )
                    1 -> TherapistPatientsTab(
                        patients = state.patients,
                        onPatientClick = onPatientClick
                    )
                    2 -> TherapistAlertsTab(
                        alerts = state.alerts,
                        onResolve = { therapistViewModel.resolveAlert(it) }
                    )
                    3 -> TherapistProfileTab(
                        state = state,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}

// ── Dashboard Tab ─────────────────────────────────────────────────────
@Composable
fun TherapistDashboardTab(
    state: com.tech.stream.viewmodel.TherapistState,
    therapistViewModel: TherapistViewModel,
    onPatientClick: (String) -> Unit,
    onSignOut: () -> Unit
) {
    Column {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Teal500, Color(0xFF00897B)))
                )
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            text = "Dr. ${therapistViewModel.getDisplayName()}",
                            style = MaterialTheme.typography.titleLarge,
                            color = White,
                            fontWeight = FontWeight.Bold
                        )
                        state.profile?.clinicName?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = White.copy(alpha = 0.7f)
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
        }

        Spacer(Modifier.height(16.dp))

        // Stats
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TherapistStatCard(
                modifier = Modifier.weight(1f),
                value = "${therapistViewModel.getPatientCount()}",
                label = "Total Patients",
                icon = Icons.Default.People,
                iconColor = Teal500,
                bgColor = Color(0xFFE0F7FA)
            )
            TherapistStatCard(
                modifier = Modifier.weight(1f),
                value = "${therapistViewModel.getActiveAlertCount()}",
                label = "Active Alerts",
                icon = Icons.Default.NotificationImportant,
                iconColor = ErrorRed,
                bgColor = ErrorRedLight
            )
            TherapistStatCard(
                modifier = Modifier.weight(1f),
                value = "${therapistViewModel.getNeedsAttentionPatients().size}",
                label = "Need Attention",
                icon = Icons.Default.Warning,
                iconColor = WarningOrange,
                bgColor = WarningOrangeLight
            )
        }

        Spacer(Modifier.height(16.dp))

        // High Priority Alerts
        val highAlerts = therapistViewModel.getHighPriorityAlerts()
        if (highAlerts.isNotEmpty()) {
            Text(
                text = "HIGH PRIORITY ALERTS",
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
            )
            highAlerts.take(3).forEach { alert ->
                AlertCard(
                    alert = alert,
                    onResolve = {},
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // Patients needing attention
        val attentionPatients = therapistViewModel.getNeedsAttentionPatients()
        if (attentionPatients.isNotEmpty()) {
            Text(
                text = "NEEDS ATTENTION",
                style = MaterialTheme.typography.labelSmall,
                color = WarningOrange,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
            )
            attentionPatients.take(3).forEach { patient ->
                PatientRowCard(
                    patient = patient,
                    onClick = { onPatientClick(patient.id) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // All active patients
        Text(
            text = "ACTIVE PATIENTS",
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
        )
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Teal500)
            }
        } else if (state.patients.isEmpty()) {
            EmptyStateCard(
                message = "No patients available yet",
                icon = Icons.Default.PersonAdd
            )
        } else {
            therapistViewModel.getActivePatients().forEach { patient ->
                PatientRowCard(
                    patient = patient,
                    onClick = { onPatientClick(patient.id) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ── Patients Tab ──────────────────────────────────────────────────────
@Composable
fun TherapistPatientsTab(
    patients: List<PatientProfile>,
    onPatientClick: (String) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "All Patients",
            style = MaterialTheme.typography.titleLarge,
            color = Slate900,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        if (patients.isEmpty()) {
            EmptyStateCard(
                message = "No patients available yet",
                icon = Icons.Default.PersonAdd
            )
        } else {
            patients.forEach { patient ->
                PatientRowCard(
                    patient = patient,
                    onClick = { onPatientClick(patient.id) },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

// ── Alerts Tab ────────────────────────────────────────────────────────
@Composable
fun TherapistAlertsTab(
    alerts: List<Alert>,
    onResolve: (String) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "Alerts",
            style = MaterialTheme.typography.titleLarge,
            color = Slate900,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        if (alerts.isEmpty()) {
            EmptyStateCard(
                message = "No active alerts — all clear!",
                icon = Icons.Default.CheckCircle
            )
        } else {
            alerts.forEach { alert ->
                AlertCard(
                    alert = alert,
                    onResolve = { onResolve(alert.id) },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

// ── Profile Tab ───────────────────────────────────────────────────────
@Composable
fun TherapistProfileTab(
    state: com.tech.stream.viewmodel.TherapistState,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "My Profile",
            style = MaterialTheme.typography.titleLarge,
            color = Slate900,
            fontWeight = FontWeight.Bold
        )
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
                ProfileInfoRow(
                    label = "Name",
                    value = state.profile?.name ?: "—",
                    icon = Icons.Default.Person
                )
                HorizontalDivider(color = Slate100)
                ProfileInfoRow(
                    label = "Clinic",
                    value = state.profile?.clinicName ?: "—",
                    icon = Icons.Default.LocalHospital
                )
                HorizontalDivider(color = Slate100)
                ProfileInfoRow(
                    label = "License No.",
                    value = state.profile?.licenseNumber ?: "—",
                    icon = Icons.Default.Badge
                )
            }
        }

        Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", color = White, fontWeight = FontWeight.Bold)
        }
    }
}

// ── Reusable Components ───────────────────────────────────────────────
@Composable
fun PatientRowCard(
    patient: PatientProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (patient.status) {
        "active" -> SuccessGreen
        "needs_attention" -> WarningOrange
        else -> Slate400
    }
    val statusBg = when (patient.status) {
        "active" -> SuccessGreenLight
        "needs_attention" -> WarningOrangeLight
        else -> Slate100
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0F7FA)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = patient.name.firstOrNull()?.uppercase() ?: "P",
                    style = MaterialTheme.typography.titleMedium,
                    color = Teal500,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = patient.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate900,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = patient.condition ?: patient.strokeType ?: "No condition noted",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Card(
                    shape = RoundedCornerShape(6.dp),
                    colors = CardDefaults.cardColors(containerColor = statusBg)
                ) {
                    Text(
                        text = patient.status.replace("_", " ")
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${patient.adherenceRate}% adherence",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun AlertCard(
    alert: Alert,
    onResolve: () -> Unit,
    modifier: Modifier = Modifier
) {
    val priorityColor = when (alert.priority) {
        "high" -> ErrorRed
        "moderate" -> WarningOrange
        else -> PrimaryBlue
    }
    val priorityBg = when (alert.priority) {
        "high" -> ErrorRedLight
        "moderate" -> WarningOrangeLight
        else -> Blue50
    }
    val typeIcon = when (alert.type) {
        "missed_session" -> Icons.Default.EventBusy
        "low_performance" -> Icons.AutoMirrored.Filled.TrendingDown
        else -> Icons.Default.Warning
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(priorityBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(typeIcon, contentDescription = null, tint = priorityColor,
                    modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        shape = RoundedCornerShape(4.dp),
                        colors = CardDefaults.cardColors(containerColor = priorityBg)
                    ) {
                        Text(
                            text = alert.priority.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate900,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            TextButton(onClick = onResolve) {
                Text(
                    text = "Resolve",
                    color = Teal500,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TherapistStatCard(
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
                modifier = Modifier.size(36.dp).clip(CircleShape).background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor,
                    modifier = Modifier.size(18.dp))
            }
            Text(text = value, style = MaterialTheme.typography.titleMedium,
                color = Slate900, fontWeight = FontWeight.Bold)
            Text(text = label, style = MaterialTheme.typography.labelSmall,
                color = Slate400, fontSize = 10.sp)
        }
    }
}

@Composable
fun ProfileInfoRow(label: String, value: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Teal500,
            modifier = Modifier.size(20.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall,
                color = Slate400)
            Text(text = value, style = MaterialTheme.typography.bodyMedium,
                color = Slate900, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun EmptyStateCard(message: String, icon: ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(
            modifier = Modifier.padding(32.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Slate300,
                modifier = Modifier.size(40.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium,
                color = Slate400)
        }
    }
}
