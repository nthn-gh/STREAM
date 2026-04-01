package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String,
    val type: NotificationType,
    var isRead: Boolean = false
)

enum class NotificationType {
    REMINDER, ACHIEVEMENT, MESSAGE, ALERT
}

@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit
) {
    val notifications = remember {
        mutableStateListOf(
            AppNotification("1", "Exercise Reminder", "Time for your Shoulder Flexion session. Stay on track!", "2 min ago", NotificationType.REMINDER, false),
            AppNotification("2", "New Message", "Dr. Santos sent you a message about today's session.", "15 min ago", NotificationType.MESSAGE, false),
            AppNotification("3", "7-Day Streak! 🔥", "Amazing! You've completed exercises 7 days in a row.", "1 hour ago", NotificationType.ACHIEVEMENT, false),
            AppNotification("4", "Session Complete", "Great job completing Wrist Rotation — Score: Excellent!", "3 hours ago", NotificationType.ACHIEVEMENT, true),
            AppNotification("5", "Plan Updated", "Dr. Santos updated your exercise plan with 2 new exercises.", "Yesterday", NotificationType.ALERT, true),
            AppNotification("6", "Exercise Reminder", "Don't forget your afternoon Elbow Flexion session.", "Yesterday", NotificationType.REMINDER, true),
            AppNotification("7", "Weekly Summary", "You completed 5/6 sessions this week. Keep it up!", "2 days ago", NotificationType.ACHIEVEMENT, true)
        )
    }

    val unreadCount = notifications.count { !it.isRead }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        // ── Header ─────────────────────────────────────────────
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
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleLarge,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    if (unreadCount > 0) {
                        Text(
                            text = "$unreadCount unread",
                            style = MaterialTheme.typography.bodySmall,
                            color = White.copy(alpha = 0.8f)
                        )
                    }
                }
                if (unreadCount > 0) {
                    TextButton(
                        onClick = { notifications.replaceAll { it.copy(isRead = true) } }
                    ) {
                        Text("Mark all read", color = White,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null,
                        tint = Slate300, modifier = Modifier.size(64.dp))
                    Text("No notifications", style = MaterialTheme.typography.titleMedium,
                        color = Slate400)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notifications, key = { it.id }) { notification ->
                    NotificationCard(
                        notification = notification,
                        onTap = {
                            val index = notifications.indexOfFirst { it.id == notification.id }
                            if (index >= 0) {
                                notifications[index] = notifications[index].copy(isRead = true)
                            }
                        }
                    )
                }
            }
        }
    }
}

// ── Notification Card ─────────────────────────────────────────────────
@Composable
fun NotificationCard(
    notification: AppNotification,
    onTap: () -> Unit
) {
    val (icon, iconColor, iconBg) = when (notification.type) {
        NotificationType.REMINDER -> Triple(Icons.Default.Alarm, WarningOrange, WarningOrangeLight)
        NotificationType.ACHIEVEMENT -> Triple(Icons.Default.EmojiEvents, SuccessGreen, SuccessGreenLight)
        NotificationType.MESSAGE -> Triple(Icons.Default.Message, PrimaryBlue, Blue50)
        NotificationType.ALERT -> Triple(Icons.Default.Info, Teal500, Color(0xFFE0F7FA))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) White else Blue50.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = onTap
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null,
                    tint = iconColor, modifier = Modifier.size(22.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Slate900,
                        fontWeight = if (notification.isRead) FontWeight.Normal
                        else FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = notification.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                )
            }

            if (!notification.isRead) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue)
                        .align(Alignment.CenterVertically)
                )
            }
        }
    }
}