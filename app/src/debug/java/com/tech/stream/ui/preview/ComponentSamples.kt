package com.tech.stream.ui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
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
import com.tech.stream.ui.screens.patient.MessagesHeader
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.WarningOrangeText
import com.tech.stream.ui.theme.White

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
                    StatItem("12", "Sessions", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
                    StatItem("80%", "Adherence", Icons.Default.Check, SuccessGreenText, SuccessGreenLight),
                    StatItem("91%", "Avg Accuracy", Icons.AutoMirrored.Filled.TrendingUp, WarningOrangeText, WarningOrangeLight)
                )
            )
        },
        // A long Filipino word ("Pagpapabuti", improvement): the row falls back to full-width cards when it no longer fits.
        BaselineSamples.Sample("stat_cards_long_labels") {
            StatCardRow(
                modifier = Modifier.padding(16.dp),
                items = listOf(
                    StatItem("12", "Mga Sesyon", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
                    StatItem("80%", "Pagsunod", Icons.Default.Check, SuccessGreenText, SuccessGreenLight),
                    StatItem("3:05", "Pagpapabuti", Icons.Default.Timer, WarningOrangeText, WarningOrangeLight)
                )
            )
        },
        BaselineSamples.Sample("buttons_all_variants") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StreamButton("Start Session", onClick = {}, modifier = Modifier.fillMaxWidth(), icon = Icons.Default.PlayArrow)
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
                    StatusChip("Done", ChipColors.Success, icon = Icons.Default.Check)
                    StatusChip("Assigned", ChipColors.Info)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip("Fair", ChipColors.Warning)
                    StatusChip("Try Again", ChipColors.Error)
                }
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
