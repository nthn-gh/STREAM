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
@FontScalePreviews @Composable fun PreviewNotificationCards() = Show("notification_cards")

@Composable
private fun Show(name: String) {
    BaselineSamples.Frame(BaselineSamples.all.first { it.name == name })
}
