package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.Notification
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.NotificationsViewModel
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.components.ScreenHeader

@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val unreadCount = viewModel.getUnreadCount()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        // ── Header ─────────────────────────────────────────────
        ScreenHeader(
            title = "Notifications",
            subtitle = if (unreadCount > 0) "$unreadCount unread" else null,
            onBack = onNavigateBack,
            trailing = if (unreadCount > 0) {
                {
                    TextButton(onClick = { viewModel.markAllAsRead() }) {
                        Text(
                            "Mark all read",
                            color = White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            } else null
        )

        // ── Loading ────────────────────────────────────────────
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlueSolid)
            }
            return@Column
        }

        // ── Empty state ────────────────────────────────────────
        if (state.notifications.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        tint = Slate300,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        "No notifications",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                }
            }
            return@Column
        }

        // ── List ───────────────────────────────────────────────
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.notifications, key = { it.id }) { notification ->
                NotificationCard(
                    notification = notification,
                    onTap = { viewModel.markAsRead(notification.id) }
                )
            }
        }
    }
}

// ── Notification Card ──────────────────────────────────────────────────
@Composable
fun NotificationCard(
    notification: Notification,
    onTap: () -> Unit
) {
    val (icon, iconColor, iconBg) = when (notification.type) {
        "session_reminder"  -> Triple(Icons.Default.Alarm,       WarningOrange, WarningOrangeLight)
        "achievement"       -> Triple(Icons.Default.EmojiEvents,  SuccessGreen,  SuccessGreenLight)
        "therapist_message" -> Triple(Icons.AutoMirrored.Filled.Message, PrimaryBlue, Blue50)
        "plan_updated"      -> Triple(Icons.Default.Info,         Teal500,       Teal100)
        else                -> Triple(Icons.Default.Notifications, Slate400,      Slate100)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = StreamShapes.Medium,
        colors = CardDefaults.cardColors(
            containerColor = if (notification.read) White else Blue50.copy(alpha = 0.5f)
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
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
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
                        fontWeight = if (notification.read)
                            FontWeight.Normal else FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = notification.createdAt.take(10),  // show date portion only
                        style = MaterialTheme.typography.labelSmall, // caption
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }

            if (!notification.read) {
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
