package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.viewmodel.PatientViewModel
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.HeaderBackButton
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.ButtonVariant

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit,
    onSettingsScreen: () -> Unit = {},
    onHelpScreen: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(),
    patientViewModel: PatientViewModel = viewModel()
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()
    val profile = patientState.profile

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
                StreamButton(
                    text = "Sign Out",
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    variant = ButtonVariant.Destructive
                )
            },
            dismissButton = {
                StreamButton(
                    text = "Cancel",
                    onClick = { showSignOutDialog = false },
                    variant = ButtonVariant.Secondary
                )
            },
            containerColor = White,
            shape = StreamShapes.Large
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {

        // ── Header ────────────────────────────────────────────
        HeaderSurface {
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
                    HeaderBackButton(onClick = onNavigateBack)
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
                        text = profile?.name ?: authState.userEmail?.substringBefore("@") ?: "Patient",
                        style = MaterialTheme.typography.titleLarge,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = authState.userEmail ?: "patient@stream.app",
                        style = MaterialTheme.typography.bodySmall,
                        color = White
                    )
                }

                // Role badge
                Card(
                    shape = StreamShapes.Large,
                    colors = CardDefaults.cardColors(
                        containerColor = OnHeaderScrim
                    )
                ) {
                    Text(
                        text = "Patient",
                        style = MaterialTheme.typography.labelMedium,
                        color = White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Stats Summary ─────────────────────────────────────
        StatCardRow(
            items = listOf(
                StatItem("${profile?.totalSessions ?: 0}", "Sessions", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
                StatItem("${profile?.adherenceRate ?: 0}%", "Adherence", Icons.Default.TaskAlt, SuccessGreenText, SuccessGreenLight),
                StatItem("${profile?.avgAccuracy?.toInt() ?: 0}%", "Avg Accuracy", Icons.AutoMirrored.Filled.TrendingUp, WarningOrangeText, WarningOrangeLight)
            ),
            modifier = Modifier.padding(horizontal = Spacing.lg)
        )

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
                label = "Name",
                value = profile?.name ?: "Patient"
            )
            HorizontalDivider(color = Slate100)
            ProfileInfoRow(
                icon = Icons.Default.Shield,
                iconColor = SuccessGreen,
                label = "Account Status",
                value = profile?.status
                    ?.replace("_", " ")
                    ?.replaceFirstChar { it.uppercase() }
                    ?: "Active"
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

        // ── Support ─────────────────────────────────────────────
        ProfileSection(title = "Support") {
            ProfileNavRow(
                icon = Icons.Default.Settings,
                iconColor = Slate700,
                label = "Settings",
                onClick = onSettingsScreen
            )
            HorizontalDivider(color = Slate100)
            ProfileNavRow(
                icon = Icons.AutoMirrored.Filled.Help,
                iconColor = Slate700,
                label = "Help & FAQ",
                onClick = onHelpScreen
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Sign Out Button ───────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = StreamShapes.Large,
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Button(
                onClick = { showSignOutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = StreamShapes.Small,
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
                    color = ErrorRedText,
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
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = StreamShapes.Large,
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
                modifier = Modifier.size(20.dp)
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

// ── Profile Nav Row ───────────────────────────────────────────────────
@Composable
fun ProfileNavRow(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Slate900,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Slate400,
            modifier = Modifier.size(20.dp)
        )
    }
}

