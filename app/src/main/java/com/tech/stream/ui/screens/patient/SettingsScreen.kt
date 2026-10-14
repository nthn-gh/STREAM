package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.BuildConfig
import com.tech.stream.R
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.InfoRow
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.components.SectionCard
import com.tech.stream.ui.components.ToggleRow
import com.tech.stream.ui.theme.Slate100
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.viewmodel.PatientViewModel
import androidx.compose.material3.HorizontalDivider

/**
 * Settings. Only what works is shown:
 *  - the four notification switches are saved to the profile (each row is one switch you can tap
 *    anywhere on; while the profile has not loaded they are shown unavailable, not guessed);
 *  - High Contrast, Large Text, Haptic Feedback and Voice Guidance are NOT shown. They saved a value
 *    that nothing in the app reads (audit F-18), so they are hidden until they work. The stored fields
 *    and the ViewModel setters are untouched; showing a row again is one ToggleRow here.
 *  - "Data & Privacy: View Policy" and "Platform" are not shown (the first went nowhere).
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    patientViewModel: PatientViewModel = viewModel()
) {
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()
    val profile = patientState.profile
    val loaded = profile != null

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

        SettingsNotificationsSection(
            remindersOn = profile?.remindersEnabled ?: false,
            summariesOn = profile?.sessionSummariesEnabled ?: false,
            messagesOn = profile?.therapistMessagesEnabled ?: false,
            weeklyOn = profile?.weeklyReportsEnabled ?: false,
            enabled = loaded,
            onReminders = patientViewModel::setRemindersEnabled,
            onSummaries = patientViewModel::setSessionSummariesEnabled,
            onMessages = patientViewModel::setTherapistMessagesEnabled,
            onWeekly = patientViewModel::setWeeklyReportsEnabled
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

/** The four notification switches. [enabled] is false until the profile has loaded. */
@Composable
internal fun SettingsNotificationsSection(
    remindersOn: Boolean,
    summariesOn: Boolean,
    messagesOn: Boolean,
    weeklyOn: Boolean,
    enabled: Boolean,
    onReminders: (Boolean) -> Unit,
    onSummaries: (Boolean) -> Unit,
    onMessages: (Boolean) -> Unit,
    onWeekly: (Boolean) -> Unit
) {
    SectionCard(title = stringResource(R.string.settings_notifications)) {
        ToggleRow(
            icon = Icons.Default.Alarm,
            iconColors = ChipColors.Warning,
            label = stringResource(R.string.settings_reminders),
            subtitle = stringResource(R.string.settings_reminders_sub),
            checked = remindersOn,
            enabled = enabled,
            onCheckedChange = onReminders
        )
        HorizontalDivider(color = Slate100)
        ToggleRow(
            icon = Icons.Default.Assessment,
            iconColors = ChipColors.Success,
            label = stringResource(R.string.settings_summaries),
            subtitle = stringResource(R.string.settings_summaries_sub),
            checked = summariesOn,
            enabled = enabled,
            onCheckedChange = onSummaries
        )
        HorizontalDivider(color = Slate100)
        ToggleRow(
            icon = Icons.AutoMirrored.Filled.Message,
            iconColors = ChipColors.Info,
            label = stringResource(R.string.settings_messages),
            subtitle = stringResource(R.string.settings_messages_sub),
            checked = messagesOn,
            enabled = enabled,
            onCheckedChange = onMessages
        )
        HorizontalDivider(color = Slate100)
        ToggleRow(
            icon = Icons.Default.BarChart,
            iconColors = ChipColors.Teal,
            label = stringResource(R.string.settings_weekly),
            subtitle = stringResource(R.string.settings_weekly_sub),
            checked = weeklyOn,
            enabled = enabled,
            onCheckedChange = onWeekly
        )
    }
}
