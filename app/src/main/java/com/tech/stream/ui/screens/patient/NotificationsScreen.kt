package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.R
import com.tech.stream.data.model.Notification
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.IconBadge
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White
import com.tech.stream.viewmodel.NotificationsViewModel

@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    NotificationsContent(
        isLoading = state.isLoading,
        notifications = state.notifications,
        error = state.error,
        onNavigateBack = onNavigateBack,
        onMarkAllRead = { viewModel.markAllAsRead() },
        onMarkRead = { viewModel.markAsRead(it) },
        onRetry = { viewModel.loadNotifications() }
    )
}

/**
 * The notifications page with its data passed in. A failed load is shown as a message with Try
 * again (before, it looked like "No notifications"); if some notifications are already on screen the
 * message sits above them.
 */
@Composable
internal fun NotificationsContent(
    isLoading: Boolean,
    notifications: List<Notification>,
    error: String?,
    onNavigateBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onMarkRead: (String) -> Unit,
    onRetry: () -> Unit
) {
    val unreadCount = notifications.count { !it.read }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        ScreenHeader(
            title = stringResource(R.string.notifications_title),
            subtitle = if (unreadCount > 0) stringResource(R.string.notifications_unread, unreadCount) else null,
            onBack = onNavigateBack,
            trailing = if (unreadCount > 0) {
                markAllReadAction(onMarkAllRead)
            } else null
        )

        when {
            isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlueSolid)
            }

            error != null && notifications.isEmpty() -> Column(
                modifier = Modifier.padding(vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                InlineMessage(message = error)
                StreamButton(
                    text = stringResource(R.string.action_try_again),
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    variant = ButtonVariant.Secondary
                )
            }

            notifications.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = stringResource(R.string.notifications_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                }
            }

            else -> Column(modifier = Modifier.fillMaxSize()) {
                if (error != null) {
                    Spacer(Modifier.height(Spacing.md))
                    InlineMessage(message = error)
                    StreamButton(
                        text = stringResource(R.string.action_try_again),
                        onClick = onRetry,
                        modifier = Modifier.padding(horizontal = Spacing.lg),
                        variant = ButtonVariant.Tertiary
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    items(notifications, key = { it.id }) { notification ->
                        NotificationCard(
                            notification = notification,
                            onTap = { onMarkRead(notification.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun markAllReadAction(onClick: () -> Unit): @Composable RowScope.() -> Unit = {
    TextButton(onClick = onClick) {
        Text(
            stringResource(R.string.notifications_mark_all_read),
            color = White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

// ── Notification Card ──────────────────────────────────────────────────
@Composable
fun NotificationCard(
    notification: Notification,
    onTap: () -> Unit,
    zone: java.time.ZoneId = java.time.ZoneId.systemDefault()
) {
    val (icon, colors) = when (notification.type) {
        "session_reminder" -> Icons.Default.Alarm to ChipColors.Warning
        "achievement" -> Icons.Default.EmojiEvents to ChipColors.Success
        "therapist_message" -> Icons.AutoMirrored.Filled.Message to ChipColors.Info
        "plan_updated" -> Icons.Default.Info to ChipColors.Teal
        else -> Icons.Default.Notifications to ChipColors.Neutral
    }
    val unread = stringResource(R.string.notifications_unread_marker)
    val date = dayText(notification.createdAt, zone)
    // The date goes under the title at large text, so the title keeps the whole width.
    val dateBelow = isLargeText()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { if (!notification.read) stateDescription = unread },
        shape = StreamShapes.Medium,
        colors = CardDefaults.cardColors(containerColor = if (notification.read) White else Blue50),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = onTap
    ) {
        Row(
            modifier = Modifier.padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(icon, colors)

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = if (notification.read) FontWeight.Normal else FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (date != null && !dateBelow) {
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelSmall, // caption
                            color = TextSecondary
                        )
                    }
                }
                if (date != null && dateBelow) {
                    Text(text = date, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (!notification.read) {
                Box(
                    modifier = Modifier
                        .size(Spacing.sm)
                        .clip(CircleShape)
                        .background(PrimaryBlueSolid)
                        .align(Alignment.CenterVertically)
                )
            }
        }
    }
}
