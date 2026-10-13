package com.tech.stream.ui.screens.patient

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.PatientViewModel
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    patientViewModel: PatientViewModel = viewModel()
) {
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()
    val profile = patientState.profile

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        // ── Header ─────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryBlue, PrimaryBlueDark)
                    )
                )
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back", tint = White)
                }
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "App preferences",
                        style = MaterialTheme.typography.bodySmall,
                        color = White.copy(alpha = 0.8f)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Notifications ──────────────────────────────────────
        SettingsSection(title = "Notifications") {
            SettingsToggleRow(
                icon = Icons.Default.Alarm,
                iconColor = WarningOrange,
                label = "Exercise Reminders",
                subtitle = "Daily reminders to complete your exercises",
                checked = profile?.remindersEnabled ?: true,
                onToggle = { patientViewModel.setRemindersEnabled(it) }
            )
            HorizontalDivider(color = Slate100)
            SettingsToggleRow(
                icon = Icons.Default.Assessment,
                iconColor = SuccessGreen,
                label = "Session Summaries",
                subtitle = "Notification after each completed session",
                checked = profile?.sessionSummariesEnabled ?: true,
                onToggle = { patientViewModel.setSessionSummariesEnabled(it) }
            )
            HorizontalDivider(color = Slate100)
            SettingsToggleRow(
                icon = Icons.AutoMirrored.Filled.Message,
                iconColor = PrimaryBlue,
                label = "Therapist Messages",
                subtitle = "Alert when your therapist sends a message",
                checked = profile?.therapistMessagesEnabled ?: true,
                onToggle = { patientViewModel.setTherapistMessagesEnabled(it) }
            )
            HorizontalDivider(color = Slate100)
            SettingsToggleRow(
                icon = Icons.Default.BarChart,
                iconColor = Teal500,
                label = "Weekly Reports",
                subtitle = "Weekly progress summary every Sunday",
                checked = profile?.weeklyReportsEnabled ?: false,
                onToggle = { patientViewModel.setWeeklyReportsEnabled(it) }
            )
        }

        Spacer(Modifier.height(16.dp))

        // ── Exercise Preferences ───────────────────────────────
        SettingsSection(title = "Exercise Preferences") {
            SettingsToggleRow(
                icon = Icons.Default.Vibration,
                iconColor = PrimaryBlue,
                label = "Haptic Feedback",
                subtitle = "Vibrate on rep count and feedback events",
                checked = profile?.hapticFeedbackEnabled ?: true,
                onToggle = { patientViewModel.setHapticFeedbackEnabled(it) }
            )
            HorizontalDivider(color = Slate100)
            SettingsToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                iconColor = Teal500,
                label = "Voice Guidance",
                subtitle = "Audio cues during exercise sessions",
                checked = profile?.voiceGuidanceEnabled ?: false,
                onToggle = { patientViewModel.setVoiceGuidanceEnabled(it) }
            )
        }

        Spacer(Modifier.height(16.dp))

        // ── Accessibility ──────────────────────────────────────
        SettingsSection(title = "Accessibility") {
            SettingsToggleRow(
                icon = Icons.Default.Contrast,
                iconColor = Slate700,
                label = "High Contrast",
                subtitle = "Increase colour contrast for visibility",
                checked = profile?.highContrastEnabled ?: false,
                onToggle = { patientViewModel.setHighContrastEnabled(it) }
            )
            HorizontalDivider(color = Slate100)
            SettingsToggleRow(
                icon = Icons.Default.TextFields,
                iconColor = Slate700,
                label = "Large Text",
                subtitle = "Increase font size throughout the app",
                checked = profile?.largeTextEnabled ?: false,
                onToggle = { patientViewModel.setLargeTextEnabled(it) }
            )
        }

        Spacer(Modifier.height(16.dp))

        // ── About ──────────────────────────────────────────────
        SettingsSection(title = "About") {
            SettingsInfoRow(
                icon = Icons.Default.Info,
                iconColor = Slate400,
                label = "App Version",
                value = "1.0.0"
            )
            HorizontalDivider(color = Slate100)
            SettingsInfoRow(
                icon = Icons.Default.MedicalServices,
                iconColor = Slate400,
                label = "Platform",
                value = "STREAM AI Telerehab"
            )
            HorizontalDivider(color = Slate100)
            SettingsInfoRow(
                icon = Icons.Default.Shield,
                iconColor = Slate400,
                label = "Data & Privacy",
                value = "View Policy →"
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}

// ── Settings Section ──────────────────────────────────────────────────
@Composable
fun SettingsSection(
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
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                content()
            }
        }
    }
}

// ── Settings Toggle Row ───────────────────────────────────────────────
@Composable
fun SettingsToggleRow(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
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
            Icon(icon, contentDescription = null,
                tint = iconColor, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Slate900, fontWeight = FontWeight.Medium)
            Text(text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = White,
                checkedTrackColor = PrimaryBlue,
                uncheckedThumbColor = White,
                uncheckedTrackColor = Slate500
            )
        )
    }
}

// ── Settings Info Row ─────────────────────────────────────────────────
@Composable
fun SettingsInfoRow(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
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
            Icon(icon, contentDescription = null,
                tint = iconColor, modifier = Modifier.size(18.dp))
        }
        Text(text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Slate600, modifier = Modifier.weight(1f))
        Text(text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary, fontWeight = FontWeight.Medium)
    }
}