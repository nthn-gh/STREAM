package com.tech.stream.ui.preview

import androidx.compose.runtime.Composable

// One @Preview per BaselineSamples entry (each renders at 1.0x / 1.3x / 2.0x).

@FontScalePreviews @Composable fun PreviewEmergencyNotice() = Show("emergency_notice")
@FontScalePreviews @Composable fun PreviewHomeHeader() = Show("home_header")
@FontScalePreviews @Composable fun PreviewHomeStatsRow() = Show("home_stats_row")
@FontScalePreviews @Composable fun PreviewHomeEmptyPlan() = Show("home_empty_plan")
@FontScalePreviews @Composable fun PreviewHomeErrorMessage() = Show("home_error_message")
@FontScalePreviews @Composable fun PreviewBottomNav() = Show("bottom_nav")
@FontScalePreviews @Composable fun PreviewSessionHistoryScoreChips() = Show("session_history_score_chips")
@FontScalePreviews @Composable fun PreviewScoreLegend() = Show("score_legend")
@FontScalePreviews @Composable fun PreviewHelpQuickCards() = Show("help_quick_cards")
@FontScalePreviews @Composable fun PreviewHelpFaqRow() = Show("help_faq_row")
@FontScalePreviews @Composable fun PreviewCaregiverChecklistRows() = Show("caregiver_checklist_rows")
@FontScalePreviews @Composable fun PreviewSettingsToggleRows() = Show("settings_toggle_rows")
@FontScalePreviews @Composable fun PreviewMessageBubbles() = Show("message_bubbles")
@FontScalePreviews @Composable fun PreviewEmergencyNoticeCompact() = Show("emergency_notice_compact")
@FontScalePreviews @Composable fun PreviewEmergencyNoticeCompactUrgent() = Show("emergency_notice_compact_urgent")
@FontScalePreviews @Composable fun PreviewSessionEmergencyStrip() = Show("session_emergency_strip_on_dark_panel")
@FontScalePreviews @Composable fun PreviewHomeHelpEntries() = Show("home_help_entries")
@FontScalePreviews @Composable fun PreviewDeadEndSessionNoActive() = Show("dead_end_session_no_active")
@FontScalePreviews @Composable fun PreviewDeadEndDetailLoading() = Show("dead_end_detail_loading")
@FontScalePreviews @Composable fun PreviewDeadEndDetailUnavailable() = Show("dead_end_detail_unavailable")
@FontScalePreviews @Composable fun PreviewCameraPermissionAsk() = Show("camera_permission_ask")
@FontScalePreviews @Composable fun PreviewCameraPermissionBlocked() = Show("camera_permission_blocked")
@FontScalePreviews @Composable fun PreviewSessionPanelViewport() = Show("session_panel_in_360x800_viewport")
@FontScalePreviews @Composable fun PreviewSessionPanelWorstCase() = Show("session_panel_worst_case_360x800")
@FontScalePreviews @Composable fun PreviewColorPairs() = Show("color_pairs")
@FontScalePreviews @Composable fun PreviewNotificationCards() = Show("notification_cards")
@FontScalePreviews @Composable fun PreviewAuthLogin() = Show("auth_login_screen")
@FontScalePreviews @Composable fun PreviewAuthLoginError() = Show("auth_login_error")
@FontScalePreviews @Composable fun PreviewAuthRegisterPatient() = Show("auth_register_patient")
@FontScalePreviews @Composable fun PreviewAuthRegisterTherapist() = Show("auth_register_therapist")
@FontScalePreviews @Composable fun PreviewAuthForgotPassword() = Show("auth_forgot_password")
@FontScalePreviews @Composable fun PreviewSplash() = Show("splash_screen")
@FontScalePreviews @Composable fun PreviewLoadingScreen() = Show("loading_screen")

@Composable
private fun Show(name: String) {
    BaselineSamples.Frame(BaselineSamples.all.first { it.name == name })
}
