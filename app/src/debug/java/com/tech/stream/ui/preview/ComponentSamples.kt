package com.tech.stream.ui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.components.MessageKind
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.screens.patient.MessagesHeader
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.WarningOrangeText
import com.tech.stream.ui.theme.White
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import com.tech.stream.ui.screens.patient.AssignedExerciseCard
import com.tech.stream.ui.screens.patient.PatientHomeContent
import com.tech.stream.ui.screens.session.ExerciseDetailContent
import com.tech.stream.ui.screens.session.SessionSummaryContent
import com.tech.stream.ui.screens.patient.ProfileContent
import com.tech.stream.ui.screens.patient.CaregiverContent
import com.tech.stream.ui.components.SectionCard
import com.tech.stream.ui.components.InfoRow
import com.tech.stream.ui.components.NavRow
import com.tech.stream.ui.screens.patient.ScoreChartCard
import com.tech.stream.ui.screens.patient.ProgressContent
import com.tech.stream.ui.screens.patient.NotificationsContent
import com.tech.stream.ui.screens.patient.ChatInputBar
import com.tech.stream.data.model.Notification
import com.tech.stream.ui.components.LoadingScreen
import androidx.compose.foundation.layout.PaddingValues
import com.tech.stream.ui.screens.patient.ExercisesContent
import com.tech.stream.ui.screens.patient.HeaderSection
import com.tech.stream.ui.screens.auth.ForgotPasswordScreen
import com.tech.stream.ui.screens.auth.LoginContent
import com.tech.stream.ui.screens.auth.RegisterContent
import com.tech.stream.viewmodel.AuthUiState
import com.tech.stream.viewmodel.RegisterUiState

/**
 * B5: the shared components, each at the sizes where it can go wrong. Preview-only fixture data;
 * debug source set, never reachable from a shipped screen.
 */
object ComponentSamples {

    val all: List<BaselineSamples.Sample> = listOf(
        BaselineSamples.Sample("screen_header_plain") {
            ScreenHeader(title = "Help & Support", subtitle = "Frequently asked questions", onBack = {})
        },
        BaselineSamples.Sample("screen_header_with_action") {
            ScreenHeader(
                title = "Notifications",
                subtitle = "3 unread",
                onBack = {},
                trailing = {
                    TextButton(onClick = {}) {
                        Text("Mark all read", color = White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        },
        BaselineSamples.Sample("screen_header_messages") {
            MessagesHeader(title = "Dr. Ramirez", onNavigateBack = {})
        },
        BaselineSamples.Sample("stat_cards_profile_labels") {
            StatCardRow(
                modifier = Modifier.padding(16.dp),
                items = listOf(
                    StatItem("12", "Sessions", StreamIcons.Exercise, PrimaryBlueText, Blue50),
                    StatItem("80%", "Adherence", StreamIcons.Check, SuccessGreenText, SuccessGreenLight),
                    StatItem("91%", "Avg Accuracy", StreamIcons.TrendingUp, WarningOrangeText, WarningOrangeLight)
                )
            )
        },
        // A long Filipino word ("Pagpapabuti", improvement): the row falls back to full-width cards when it no longer fits.
        BaselineSamples.Sample("stat_cards_long_labels") {
            StatCardRow(
                modifier = Modifier.padding(16.dp),
                items = listOf(
                    StatItem("12", "Mga Sesyon", StreamIcons.Exercise, PrimaryBlueText, Blue50),
                    StatItem("80%", "Pagsunod", StreamIcons.Check, SuccessGreenText, SuccessGreenLight),
                    StatItem("3:05", "Pagpapabuti", StreamIcons.Timer, WarningOrangeText, WarningOrangeLight)
                )
            )
        },
        BaselineSamples.Sample("buttons_all_variants") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StreamButton("Start Session", onClick = {}, modifier = Modifier.fillMaxWidth(), icon = StreamIcons.Play)
                StreamButton("Retry Exercise", onClick = {}, modifier = Modifier.fillMaxWidth(), variant = ButtonVariant.Secondary)
                StreamButton("Try again", onClick = {}, modifier = Modifier.fillMaxWidth(), variant = ButtonVariant.Tertiary)
                StreamButton("Sign Out", onClick = {}, modifier = Modifier.fillMaxWidth(), variant = ButtonVariant.Destructive)
                StreamButton("Saving…", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
                StreamButton("Retry Exercise", onClick = {}, modifier = Modifier.fillMaxWidth(), variant = ButtonVariant.Secondary, enabled = false)
                StreamButton("Open the exercise details for today", onClick = {}, modifier = Modifier.fillMaxWidth())
            }
        },
        BaselineSamples.Sample("status_chips") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip("Done", ChipColors.Success, icon = StreamIcons.Check)
                    StatusChip("Assigned", ChipColors.Info)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip("Fair", ChipColors.Warning)
                    StatusChip("Needs Work", ChipColors.Error)
                }
            }
        },
        // ── B7: Home, Exercises, Detail, Summary ──
        BaselineSamples.Sample("exercise_card_full") {
            Column(modifier = Modifier.padding(16.dp)) {
                AssignedExerciseCard(ExerciseFixtures.shoulder, isDone = false, onOpenExercise = {})
            }
        },
        BaselineSamples.Sample("exercise_card_sparse") {
            Column(modifier = Modifier.padding(16.dp)) {
                AssignedExerciseCard(ExerciseFixtures.wristSparse, isDone = true, onOpenExercise = {})
            }
        },
        // Whole screens, once at 1.0x each: the order and the pinned button cannot be seen in a component render.
        BaselineSamples.Sample("home_screen_full", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                PatientHomeContent(
                    displayName = "Maria",
                    // the way the real screen is today: the statistics are hidden (PatientStatsGate)
                    stats = null,
                    assignedExercises = listOf(ExerciseFixtures.shoulder, ExerciseFixtures.wristSparse),
                    completedExerciseIdsToday = emptySet(),
                    recentSessions = ExerciseFixtures.recent,
                    isLoading = false,
                    error = null,
                    onSignOut = {}, onNotifications = {}, onStartExercise = {},
                    onHelp = {}, onMessages = {}, onCaregiverMode = {}, onRetry = {},
                    greetingHour = 9
                )
            }
        },
        BaselineSamples.Sample("exercise_detail_full", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                ExerciseDetailContent(ExerciseFixtures.shoulder, onNavigateBack = {}, onStartSession = { _, _, _ -> })
            }
        },
        BaselineSamples.Sample("exercise_detail_sparse", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                ExerciseDetailContent(ExerciseFixtures.wristSparse, onNavigateBack = {}, onStartSession = { _, _, _ -> })
            }
        },
        BaselineSamples.Sample("session_summary_full", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                SessionSummaryContent(
                    exerciseName = "Left shoulder flexion",
                    isPersisting = false,
                    repsCompleted = 8, targetReps = 10, elapsedSeconds = 185,
                    maxRangeOfMotion = 84.0, averageAccuracy = 91.0,
                    feedbackText = "Good range. Control the top of the movement",
                    onDone = {}, onRetry = {}, onNextExercise = {}
                )
            }
        },
        // ── B9: Profile, Settings, Help, Caregiver ──
        BaselineSamples.Sample("profile_screen_full", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                ProfileContent(
                    name = "Maria Santos", email = "maria@example.com", status = "Active",
                    stats = null,
                    onNavigateBack = {}, onSignOut = {}, onSettings = {}, onHelp = {}
                )
            }
        },
        BaselineSamples.Sample("profile_screen_not_loaded", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                ProfileContent(
                    name = null, email = null, status = null,
                    stats = null,
                    onNavigateBack = {}, onSignOut = {}, onSettings = {}, onHelp = {}
                )
            }
        },
        BaselineSamples.Sample("caregiver_screen_incomplete", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                CaregiverContent(
                    checked = listOf(true, true, false, false, false),
                    onToggle = { _, _ -> }, onNavigateBack = {}, onStartSupervised = {}
                )
            }
        },
        BaselineSamples.Sample("caregiver_screen_ready", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) {
                CaregiverContent(
                    checked = List(5) { true },
                    onToggle = { _, _ -> }, onNavigateBack = {}, onStartSupervised = {}
                )
            }
        },
        BaselineSamples.Sample("info_and_nav_rows") {
            SectionCard(title = "About") {
                InfoRow(StreamIcons.Check, ChipColors.Neutral, "App version", "1.0")
                NavRow(StreamIcons.Check, ChipColors.Neutral, "Help and questions", onClick = {})
            }
        },
        // ── B8: Progress, Notifications, Messages ──
        BaselineSamples.Sample("score_chart") {
            Column(modifier = Modifier.padding(vertical = 16.dp)) { ScoreChartCard(ExerciseFixtures.history) }
        },
        BaselineSamples.Sample("progress_screen_full", atNormalFontOnly = true) {
            Box(Modifier.height(800.dp)) { ProgressContent(sessions = ExerciseFixtures.history, onNavigateBack = {}, onOpenExercises = {}, onRetry = {}) }
        },
        BaselineSamples.Sample("notifications_error_empty", atNormalFontOnly = true) {
            Box(Modifier.height(480.dp)) {
                NotificationsContent(
                    isLoading = false, notifications = emptyList(), error = "Can't reach the server. Check your connection.",
                    onNavigateBack = {}, onMarkAllRead = {}, onMarkRead = {}, onRetry = {}
                )
            }
        },
        BaselineSamples.Sample("notifications_error_with_list", atNormalFontOnly = true) {
            Box(Modifier.height(640.dp)) {
                NotificationsContent(
                    isLoading = false,
                    notifications = listOf(
                        Notification(id = "1", title = "Time for your exercises", body = "You have 3 exercises waiting today.", type = "session_reminder", read = false, createdAt = "2026-10-10T07:00:00Z")
                    ),
                    error = "Could not refresh. Showing what you already had.",
                    onNavigateBack = {}, onMarkAllRead = {}, onMarkRead = {}, onRetry = {}
                )
            }
        },
        BaselineSamples.Sample("chat_input_bar") {
            Column { ChatInputBar(text = "", onTextChange = {}, onSend = {}, enabled = true) }
        },
        // ── B10: sign-in screens and the splash ──
        BaselineSamples.Sample("auth_login_screen") {
            Box(Modifier.height(800.dp)) {
                LoginContent(AuthUiState(isRestoring = false), onSignIn = { _, _ -> }, onForgotPassword = {}, onRegister = {})
            }
        },
        BaselineSamples.Sample("auth_login_error") {
            Box(Modifier.height(800.dp)) {
                LoginContent(
                    AuthUiState(isRestoring = false, error = "Wrong email or password. Check them and try again."),
                    onSignIn = { _, _ -> }, onForgotPassword = {}, onRegister = {}
                )
            }
        },
        BaselineSamples.Sample("auth_register_patient") {
            Box(Modifier.height(800.dp)) {
                RegisterContent("PATIENT", RegisterUiState(), onNavigateBack = {}, onSubmit = {})
            }
        },
        BaselineSamples.Sample("auth_register_therapist") {
            Box(Modifier.height(800.dp)) {
                RegisterContent("THERAPIST", RegisterUiState(), onNavigateBack = {}, onSubmit = {})
            }
        },
        BaselineSamples.Sample("auth_forgot_password") {
            Box(Modifier.height(800.dp)) { ForgotPasswordScreen(onNavigateBack = {}) }
        },
        BaselineSamples.Sample("splash_screen") {
            Box(Modifier.height(800.dp)) { LoadingScreen(branded = true) }
        },
        BaselineSamples.Sample("loading_screen") {
            Box(Modifier.height(480.dp)) { LoadingScreen() }
        },
        // ── B11: greeting, empty states, Try again ──
        BaselineSamples.Sample("home_header_evening") {
            HeaderSection(
                onSignOut = {}, onNotifications = {}, displayName = "Maria Santos", streakDisplay = null,
                completedExercises = 0, totalExercises = 0, greetingHour = 0
            )
        },
        BaselineSamples.Sample("home_screen_error") {
            Box(Modifier.height(800.dp)) {
                PatientHomeContent(
                    displayName = "Maria", stats = null,
                    assignedExercises = emptyList(), completedExerciseIdsToday = emptySet(),
                    recentSessions = emptyList(), isLoading = false,
                    error = "Can't reach the server. Check your connection.",
                    onSignOut = {}, onNotifications = {}, onStartExercise = {},
                    onHelp = {}, onMessages = {}, onCaregiverMode = {}, onRetry = {},
                    greetingHour = 9
                )
            }
        },
        BaselineSamples.Sample("exercises_empty") {
            Box(Modifier.height(480.dp)) {
                ExercisesContent(
                    padding = PaddingValues(), assignedExercises = emptyList(), completedExerciseIdsToday = emptySet(),
                    isLoading = false, error = null, onRetry = {}, onMessages = {}, onOpenExercise = {}
                )
            }
        },
        BaselineSamples.Sample("exercises_error_empty") {
            Box(Modifier.height(480.dp)) {
                ExercisesContent(
                    padding = PaddingValues(), assignedExercises = emptyList(), completedExerciseIdsToday = emptySet(),
                    isLoading = false, error = "Can't reach the server. Check your connection.",
                    onRetry = {}, onMessages = {}, onOpenExercise = {}
                )
            }
        },
        BaselineSamples.Sample("exercises_error_with_list") {
            Box(Modifier.height(640.dp)) {
                ExercisesContent(
                    padding = PaddingValues(), assignedExercises = listOf(ExerciseFixtures.shoulder),
                    completedExerciseIdsToday = emptySet(),
                    isLoading = false, error = "Could not refresh. Showing what you already had.",
                    onRetry = {}, onMessages = {}, onOpenExercise = {}
                )
            }
        },
        BaselineSamples.Sample("exercises_loading") {
            Box(Modifier.height(480.dp)) {
                ExercisesContent(
                    padding = PaddingValues(), assignedExercises = emptyList(), completedExerciseIdsToday = emptySet(),
                    isLoading = true, error = null, onRetry = {}, onMessages = {}, onOpenExercise = {}
                )
            }
        },
        BaselineSamples.Sample("progress_empty") {
            Box(Modifier.height(800.dp)) {
                ProgressContent(sessions = emptyList(), onNavigateBack = {}, onOpenExercises = {}, onRetry = {})
            }
        },
        BaselineSamples.Sample("progress_error_empty") {
            Box(Modifier.height(480.dp)) {
                ProgressContent(
                    sessions = emptyList(), onNavigateBack = {}, onOpenExercises = {}, onRetry = {},
                    error = "Can't reach the server. Check your connection."
                )
            }
        },
        BaselineSamples.Sample("progress_error_with_list") {
            Box(Modifier.height(800.dp)) {
                ProgressContent(
                    sessions = ExerciseFixtures.history, onNavigateBack = {}, onOpenExercises = {}, onRetry = {},
                    error = "Could not refresh. Showing what you already had."
                )
            }
        },
        BaselineSamples.Sample("progress_loading") {
            Box(Modifier.height(480.dp)) {
                ProgressContent(
                    sessions = emptyList(), onNavigateBack = {}, onOpenExercises = {}, onRetry = {}, isLoading = true
                )
            }
        },
        BaselineSamples.Sample("notifications_empty") {
            Box(Modifier.height(480.dp)) {
                NotificationsContent(
                    isLoading = false, notifications = emptyList(), error = null,
                    onNavigateBack = {}, onMarkAllRead = {}, onMarkRead = {}, onRetry = {}
                )
            }
        },
        BaselineSamples.Sample("inline_message_kinds") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 16.dp)) {
                InlineMessage("Can't reach the server. Check your connection.", kind = MessageKind.Error)
                InlineMessage("Your session is saved, but it may take a minute to show.", kind = MessageKind.Warning)
                InlineMessage("Your therapist updated your plan.", kind = MessageKind.Info)
                InlineMessage("Session saved.", kind = MessageKind.Success)
            }
        }
    )
}
