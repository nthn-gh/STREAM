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
import com.tech.stream.ui.theme.*

data class SafetyCheckItem(
    val id: String,
    val label: String,
    val description: String,
    val icon: ImageVector,
    var isChecked: Boolean = false
)

@Composable
fun CaregiverModeScreen(
    onNavigateBack: () -> Unit,
    onStartSupervised: () -> Unit
) {
    val checkItems = remember {
        mutableStateListOf(
            SafetyCheckItem("1", "Clear Space", "Ensure 2 metres of free space around the patient", Icons.Default.SpaceBar, false),
            SafetyCheckItem("2", "Seating Ready", "Chair or support available if patient needs to rest", Icons.Default.Chair, false),
            SafetyCheckItem("3", "Camera Positioned", "Patient's full upper body is visible in frame", Icons.Default.CameraAlt, false),
            SafetyCheckItem("4", "Patient Comfortable", "Patient has no acute pain or dizziness", Icons.Default.Favorite, false),
            SafetyCheckItem("5", "Caregiver Present", "You will remain in the room during the session", Icons.Default.People, false)
        )
    }

    val allChecked = checkItems.all { it.isChecked }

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
                    Brush.linearGradient(
                        colors = listOf(Purple500, PurpleText)
                    )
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back", tint = White)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SupervisedUserCircle,
                            contentDescription = null, tint = White,
                            modifier = Modifier.size(32.dp))
                    }
                    Column {
                        Text(
                            text = "Caregiver Mode",
                            style = MaterialTheme.typography.headlineSmall,
                            color = White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Supervised exercise session",
                            style = MaterialTheme.typography.bodyMedium,
                            color = White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Info Card ──────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Purple100),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.Info, contentDescription = null,
                    tint = Purple500, modifier = Modifier.size(20.dp))
                Text(
                    text = "Complete the safety checklist before starting. All items must be confirmed to proceed with the supervised session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PurpleText,
                    lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Emergency: what to do if the patient has pain or dizziness (checklist item 4) ──
        EmergencyNoticeCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            compact = true,
            compactMessage = EmergencyCompactMessage.PAIN
        )

        Spacer(Modifier.height(16.dp))

        // ── Safety Checklist ───────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Safety Checklist",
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
                Column(modifier = Modifier.padding(8.dp)) {
                    checkItems.forEachIndexed { index, item ->
                        SafetyCheckRow(
                            item = item,
                            onToggle = {
                                checkItems[index] = checkItems[index].copy(
                                    isChecked = !checkItems[index].isChecked
                                )
                            }
                        )
                        if (index < checkItems.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = Slate100
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Progress ───────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Checklist Progress",
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate600)
                    Text("${checkItems.count { it.isChecked }}/${checkItems.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (allChecked) SuccessGreenText else TextSecondary,
                        fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = {
                        checkItems.count { it.isChecked }.toFloat() / checkItems.size
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (allChecked) SuccessGreenSolid else Purple500,
                    trackColor = Slate100
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // ── Start Button ───────────────────────────────────────
        Button(
            onClick = onStartSupervised,
            enabled = allChecked,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (allChecked) SuccessGreenSolid else Slate200,
                disabledContainerColor = Slate200
            )
        ) {
            Icon(
                if (allChecked) Icons.Default.PlayArrow else Icons.Default.Lock,
                contentDescription = null,
                tint = if (allChecked) White else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (allChecked) "Start Supervised Session"
                else "Complete checklist to continue",
                color = if (allChecked) White else TextSecondary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}

// ── Safety Check Row ──────────────────────────────────────────────────
@Composable
fun SafetyCheckRow(
    item: SafetyCheckItem,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (item.isChecked) SuccessGreenLight else Slate100),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                item.icon,
                contentDescription = null,
                tint = if (item.isChecked) SuccessGreen else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                color = Slate900,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = item.description,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
        Checkbox(
            checked = item.isChecked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = SuccessGreen,
                uncheckedColor = Slate500
            )
        )
    }
}