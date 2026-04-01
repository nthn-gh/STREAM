package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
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
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.viewmodel.SessionViewModel
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeUp

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit,
    authViewModel: AuthViewModel = viewModel(),
    sessionViewModel: SessionViewModel = viewModel()
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        sessionViewModel.loadRecentSessions()
    }

    val sessions = sessionState.recentSessions
    val totalSessions = sessions.size
    val totalReps = sessions.sumOf { it.repsCompleted }
    val avgCompletion = if (sessions.isNotEmpty())
        sessions.map { it.completionPercent }.average().toFloat()
    else 0f

    var showSignOutDialog by remember { mutableStateOf(false) }

    // ── Sign Out Confirmation Dialog ──────────────────────────
    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            icon = {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = ErrorRed
                )
            },
            title = {
                Text(
                    "Sign Out",
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
            },
            text = {
                Text(
                    "Are you sure you want to sign out of STREAM?",
                    color = Slate600
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Sign Out", color = White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = Slate600)
                }
            },
            containerColor = White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {

        // ── Header ────────────────────────────────────────────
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    // Spacer to balance the row
                    Box(modifier = Modifier.size(40.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Avatar
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                // Name + Email
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = sessionState.recentSessions.firstOrNull()?.let { "Patient" }
                            ?: authState.userEmail?.substringBefore("@") ?: "Patient",
                        style = MaterialTheme.typography.titleLarge,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = authState.userEmail ?: "patient@stream.app",
                        style = MaterialTheme.typography.bodySmall,
                        color = White.copy(alpha = 0.8f)
                    )
                }

                // Role badge
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = White.copy(alpha = 0.2f)
                    )
                ) {
                    Text(
                        text = sessionState.recentSessions.firstOrNull()?.let { "Patient" }
                            ?: authState.userEmail?.substringBefore("@") ?: "Patient",
                        style = MaterialTheme.typography.labelSmall,
                        color = White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Stats Summary ─────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileStatCard(
                modifier = Modifier.weight(1f),
                value = "$totalSessions",
                label = "Sessions",
                icon = Icons.Default.FitnessCenter,
                iconColor = PrimaryBlue,
                bgColor = Blue50
            )
            ProfileStatCard(
                modifier = Modifier.weight(1f),
                value = "$totalReps",
                label = "Total Reps",
                icon = Icons.Default.Repeat,
                iconColor = SuccessGreen,
                bgColor = SuccessGreenLight
            )
            ProfileStatCard(
                modifier = Modifier.weight(1f),
                value = "${avgCompletion.toInt()}%",
                label = "Avg Score",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                iconColor = WarningOrange,
                bgColor = WarningOrangeLight
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Account Info ──────────────────────────────────────
        ProfileSection(title = "Account Information") {
            ProfileInfoRow(
                icon = Icons.Default.Email,
                iconColor = PrimaryBlue,
                label = "Email",
                value = authState.userEmail ?: "patient@stream.app"
            )
            HorizontalDivider(color = Slate100)
            ProfileInfoRow(
                icon = Icons.Default.Person,
                iconColor = PrimaryBlue,
                label = "Role",
                value = "Patient"
            )
            HorizontalDivider(color = Slate100)
            ProfileInfoRow(
                icon = Icons.Default.Shield,
                iconColor = SuccessGreen,
                label = "Account Status",
                value = "Active"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── App Settings ──────────────────────────────────────
        ProfileSection(title = "App Settings") {
            ProfileSettingRow(
                icon = Icons.Default.Notifications,
                iconColor = WarningOrange,
                label = "Exercise Reminders",
                hasToggle = true,
                toggleState = true
            )
            HorizontalDivider(color = Slate100)
            ProfileSettingRow(
                icon = Icons.Default.Vibration,
                iconColor = PrimaryBlue,
                label = "Haptic Feedback",
                hasToggle = true,
                toggleState = true
            )
            HorizontalDivider(color = Slate100)
            ProfileSettingRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                iconColor = Teal500,
                label = "Voice Guidance",
                hasToggle = true,
                toggleState = false
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── About ─────────────────────────────────────────────
        ProfileSection(title = "About") {
            ProfileInfoRow(
                icon = Icons.Default.Info,
                iconColor = Slate400,
                label = "App Version",
                value = "1.0.0"
            )
            HorizontalDivider(color = Slate100)
            ProfileInfoRow(
                icon = Icons.Default.MedicalServices,
                iconColor = Slate400,
                label = "Platform",
                value = "STREAM AI Telerehab"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Sign Out Button ───────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Button(
                onClick = { showSignOutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRedLight)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = ErrorRed
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Sign Out",
                    color = ErrorRed,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// ── Profile Section Wrapper ───────────────────────────────────────────
@Composable
fun ProfileSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Slate400,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                content()
            }
        }
    }
}

// ── Profile Info Row ──────────────────────────────────────────────────
@Composable
fun ProfileInfoRow(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.1f)),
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
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Slate600,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Slate900,
            fontWeight = FontWeight.Medium
        )
    }
}

// ── Profile Setting Row ───────────────────────────────────────────────
@Composable
fun ProfileSettingRow(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    hasToggle: Boolean = false,
    toggleState: Boolean = false
) {
    var isEnabled by remember { mutableStateOf(toggleState) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.1f)),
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
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Slate900,
            modifier = Modifier.weight(1f)
        )
        if (hasToggle) {
            Switch(
                checked = isEnabled,
                onCheckedChange = { isEnabled = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = White,
                    checkedTrackColor = PrimaryBlue,
                    uncheckedThumbColor = White,
                    uncheckedTrackColor = Slate300
                )
            )
        }
    }
}

// ── Profile Stat Card ─────────────────────────────────────────────────
@Composable
fun ProfileStatCard(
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