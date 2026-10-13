package com.tech.stream.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.data.model.Message
import com.tech.stream.data.model.Notification
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.components.DeadEndScreen
import com.tech.stream.ui.screens.patient.BottomNavBar
import com.tech.stream.ui.screens.patient.EmergencyCompactMessage
import com.tech.stream.ui.screens.patient.EmergencyNoticeCard
import com.tech.stream.ui.screens.patient.EmptyPlanState
import com.tech.stream.ui.screens.patient.FaqItem
import com.tech.stream.ui.screens.patient.FaqRow
import com.tech.stream.ui.screens.patient.HeaderSection
import com.tech.stream.ui.screens.patient.HelpEntryCards
import com.tech.stream.ui.screens.patient.InlineMessageCard
import com.tech.stream.ui.screens.patient.LegendItem
import com.tech.stream.ui.screens.patient.MessageBubble
import com.tech.stream.ui.screens.patient.NotificationCard
import com.tech.stream.ui.screens.patient.QuickHelpCard
import com.tech.stream.ui.screens.patient.SafetyCheckItem
import com.tech.stream.ui.screens.patient.SafetyCheckRow
import com.tech.stream.ui.screens.patient.SessionHistoryRow
import com.tech.stream.ui.screens.patient.SettingsToggleRow
import com.tech.stream.ui.screens.patient.StatsRow
import com.tech.stream.ui.screens.session.CameraPermissionContent
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.ColorPairs
import com.tech.stream.ui.theme.ErrorRed
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.ErrorRedText
import com.tech.stream.ui.theme.PrimaryBlue
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.SuccessGreen
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.StreamTheme
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.WarningOrange
import com.tech.stream.ui.theme.WarningOrangeLight

/**
 * Fixture gallery of the existing, stateless patient-app composables. It is the UI
 * "before" baseline for the redesign batches: every entry is rendered by
 * [BaselinePreviews] (Android Studio) and by the Paparazzi snapshot test, at the
 * font scales in [FontScalePreviews]. The data below is preview-only fixture data;
 * it lives in the debug source set and is never reachable from a shipped screen.
 */
object BaselineSamples {

    /** [atNormalFontOnly]: samples where font scale adds nothing (a colour reference) are rendered once. */
    class Sample(val name: String, val atNormalFontOnly: Boolean = false, val content: @Composable () -> Unit)

    private val sessions = listOf(
        SessionHistoryItem(exerciseName = "Shoulder flexion", repsCompleted = 10, targetReps = 10, durationSeconds = 185),
        SessionHistoryItem(exerciseName = "Elbow extension", repsCompleted = 8, targetReps = 10, durationSeconds = 150),
        SessionHistoryItem(exerciseName = "Wrist rotation", repsCompleted = 6, targetReps = 12, durationSeconds = 120),
        SessionHistoryItem(exerciseName = "Grip and release", repsCompleted = 2, targetReps = 10, durationSeconds = 45)
    )

    val all: List<Sample> = listOf(
        Sample("emergency_notice") { EmergencyNoticeCard() },
        Sample("home_header") {
            HeaderSection(
                onSignOut = {},
                displayName = "Maria Santos",
                streakDisplay = "3",
                completedExercises = 1,
                totalExercises = 3
            )
        },
        Sample("home_stats_row") { StatsRow(adherence = "80%", sessions = "12", streak = "3") },
        Sample("home_empty_plan") { EmptyPlanState() },
        Sample("home_error_message") {
            InlineMessageCard(
                message = "Can't reach the server. Check your connection.",
                icon = Icons.Default.Warning,
                containerColor = ErrorRedLight,
                contentColor = ErrorRedText
            )
        },
        Sample("bottom_nav") { BottomNavBar(selectedTab = 0) },
        Sample("session_history_score_chips") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) { sessions.forEach { SessionHistoryRow(it) } }
        },
        Sample("score_legend") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendItem(color = SuccessGreen, label = "Excellent")
                LegendItem(color = PrimaryBlue, label = "Good")
                LegendItem(color = WarningOrange, label = "Fair")
                LegendItem(color = ErrorRed, label = "Try Again")
            }
        },
        Sample("help_quick_cards") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickHelpCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Filled.Message,
                    label = "Message\nTherapist",
                    color = PrimaryBlue,
                    bg = Blue50
                )
                QuickHelpCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Email,
                    label = "Email\nSupport",
                    color = SuccessGreen,
                    bg = SuccessGreenLight,
                    enabled = false,
                    subtitle = "Coming soon"
                )
            }
        },
        Sample("help_faq_row") {
            FaqRow(
                FaqItem(
                    "What should I do if I feel pain during an exercise?",
                    "Stop immediately and do not continue."
                )
            )
        },
        Sample("caregiver_checklist_rows") {
            Column(modifier = Modifier.padding(8.dp)) {
                SafetyCheckRow(
                    SafetyCheckItem("1", "Clear Space", "Area is free of tripping hazards", Icons.Default.Warning, true),
                    onToggle = {}
                )
                SafetyCheckRow(
                    SafetyCheckItem("2", "Seating Ready", "Chair or support available if patient needs to rest", Icons.Default.Chair, false),
                    onToggle = {}
                )
            }
        },
        Sample("settings_toggle_rows") {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                SettingsToggleRow(
                    icon = Icons.Default.Alarm,
                    iconColor = WarningOrange,
                    label = "Exercise Reminders",
                    subtitle = "Daily reminders to complete your exercises",
                    checked = true,
                    onToggle = {}
                )
                SettingsToggleRow(
                    icon = Icons.Default.Alarm,
                    iconColor = WarningOrange,
                    label = "Weekly Reports",
                    subtitle = "Weekly progress summary every Sunday",
                    checked = false,
                    onToggle = {}
                )
            }
        },
        Sample("message_bubbles") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MessageBubble(
                    Message(id = "1", senderId = "t", content = "Great work today. How did your shoulder feel?", createdAt = "2026-10-10T08:15:22.123+00:00"),
                    isFromCurrentUser = false
                )
                MessageBubble(
                    Message(id = "2", senderId = "p", content = "A little stiff at the top, but no pain.", createdAt = "2026-10-10T08:17:05.456+00:00"),
                    isFromCurrentUser = true
                )
            }
        },
        // ── B1 additions: emergency notice variants and the Home help entries ──
        Sample("emergency_notice_compact") {
            EmergencyNoticeCard(
                modifier = Modifier.padding(16.dp),
                compact = true,
                compactMessage = EmergencyCompactMessage.PAIN
            )
        },
        Sample("emergency_notice_compact_urgent") {
            EmergencyNoticeCard(
                modifier = Modifier.padding(16.dp),
                compact = true,
                compactMessage = EmergencyCompactMessage.URGENT
            )
        },
        Sample("session_emergency_strip_on_dark_panel") {
            // The exercise-session control panel is Slate900; the strip sits at its top.
            Column(
                modifier = Modifier.background(Slate900).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                EmergencyNoticeCard(compact = true, compactMessage = EmergencyCompactMessage.PAIN)
                Text("4 / 10 reps", color = White, style = MaterialTheme.typography.headlineMedium)
            }
        },
        Sample("home_help_entries") {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                HelpEntryCards(onHelp = {}, onMessages = {})
            }
        },
        // ── B2 additions: dead-end states (whole-screen state: the buttons are the point) ──
        Sample("dead_end_session_no_active") {
            Box(Modifier.height(560.dp)) {
                DeadEndScreen(
                    title = stringResource(R.string.session_no_active_title),
                    message = stringResource(R.string.session_no_active_message),
                    onBack = {}
                )
            }
        },
        Sample("dead_end_detail_loading") {
            Box(Modifier.height(480.dp)) {
                DeadEndScreen(
                    title = stringResource(R.string.detail_loading_title),
                    loading = true,
                    onBack = {}
                )
            }
        },
        Sample("dead_end_detail_unavailable") {
            Box(Modifier.height(680.dp)) {
                DeadEndScreen(
                    title = stringResource(R.string.detail_unavailable_title),
                    message = stringResource(R.string.detail_unavailable_message),
                    primaryLabel = stringResource(R.string.action_try_again),
                    onPrimary = {},
                    onBack = {},
                    extra = {
                        InlineMessageCard(
                            message = "Can't reach the server. Check your connection.",
                            icon = Icons.Default.Warning,
                            containerColor = ErrorRedLight,
                            contentColor = ErrorRedText
                        )
                    }
                )
            }
        },
        Sample("camera_permission_ask") {
            Box(Modifier.height(680.dp)) {
                CameraPermissionContent(blocked = false, onAllow = {}, onOpenSettings = {}, onNavigateBack = {})
            }
        },
        Sample("camera_permission_blocked") {
            Box(Modifier.height(900.dp)) {
                CameraPermissionContent(blocked = true, onAllow = {}, onOpenSettings = {}, onNavigateBack = {})
            }
        },
        // The control panel under a fixed 360x800dp viewport; the grey box reports the camera area left.
        Sample("session_panel_in_360x800_viewport") { SessionPanelViewport() },
        Sample("session_panel_worst_case_360x800") { SessionPanelViewport(SessionPanelFixtures.worstCase) },
        // ── B3: every approved colour pairing, drawn the way the app uses it (for review) ──
        Sample("color_pairs", atNormalFontOnly = true) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ColorPairs.all.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.background(pair.behind)) {
                            Box(
                                modifier = Modifier
                                    .background(pair.background)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Aa Text", color = pair.foreground, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(
                            text = "${pair.name} (min ${pair.minRatio})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        },
        Sample("notification_cards") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationCard(
                    Notification(id = "1", title = "Time for your exercises", body = "You have 3 exercises waiting today.", type = "session_reminder", read = false, createdAt = "2026-10-10T07:00:00Z"),
                    onTap = {}
                )
                NotificationCard(
                    Notification(id = "2", title = "Plan updated", body = "Your therapist changed your plan.", type = "plan_updated", read = true, createdAt = "2026-10-09T07:00:00Z"),
                    onTap = {}
                )
            }
        }
    )

    /** Wraps a sample the same way the app does (theme + app background). */
    @Composable
    fun Frame(sample: Sample) {
        StreamTheme {
            Column(modifier = Modifier.background(Slate50)) { sample.content() }
        }
    }
}
