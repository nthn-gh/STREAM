package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tech.stream.BuildConfig
import com.tech.stream.R
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.InfoRow
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.components.SectionCard
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing

/**
 * Settings: the app version, and nothing that does not work.
 *
 * Every switch that used to be here is hidden because nothing reads the value it saves:
 *  - High Contrast, Large Text, Haptic Feedback, Voice Guidance (audit F-18);
 *  - Exercise Reminders (reminders_enabled), Session Summaries (session_summaries_enabled), Therapist
 *    Messages (therapist_messages_enabled), Weekly Reports (weekly_reports_enabled): the app has no
 *    notification sender, the portal's only notification (a new plan) does not look at them, and the
 *    Notifications list shows everything. The trace is in docs/ui-ux-audit-2026-10-11.md (B9 follow-up).
 * The stored columns, the model fields and the ViewModel setters are untouched, and nothing here
 * depends on the profile having loaded. Bringing a switch back is one ToggleRow (components/Rows.kt)
 * once something reads it; B9SourceRulesTest guards the hidden state.
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = stringResource(R.string.settings_title),
            subtitle = stringResource(R.string.settings_subtitle),
            onBack = onNavigateBack
        )

        Spacer(Modifier.height(Spacing.lg))

        SectionCard(title = stringResource(R.string.about_title)) {
            InfoRow(
                icon = Icons.Default.Info,
                iconColors = ChipColors.Neutral,
                label = stringResource(R.string.about_app_version),
                value = BuildConfig.VERSION_NAME
            )
        }

        Spacer(Modifier.height(Spacing.xxl))
    }
}
