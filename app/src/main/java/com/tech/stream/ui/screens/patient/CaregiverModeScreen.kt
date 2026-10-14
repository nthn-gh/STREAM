package com.tech.stream.ui.screens.patient

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.SupervisedUserCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.CheckRow
import com.tech.stream.ui.components.HeaderBackButton
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.SectionCard
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.theme.Purple100
import com.tech.stream.ui.theme.PurpleText
import com.tech.stream.ui.theme.Slate100
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.SuccessGreenSolid
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White

/** One line of the caregiver's safety checklist: words from strings.xml and an icon. */
data class SafetyCheckItem(
    @StringRes val title: Int,
    @StringRes val description: Int,
    val icon: ImageVector
)

/**
 * The checklist, in order. This is safety wording: TODO(PENDING CLINICIAN REVIEW) for the check_*
 * strings (2 metres of space, seat, pain or dizziness).
 */
val CaregiverChecklist = listOf(
    SafetyCheckItem(R.string.check_space_title, R.string.check_space_desc, Icons.Default.SpaceBar),
    SafetyCheckItem(R.string.check_seat_title, R.string.check_seat_desc, Icons.Default.Chair),
    SafetyCheckItem(R.string.check_camera_title, R.string.check_camera_desc, Icons.Default.CameraAlt),
    SafetyCheckItem(R.string.check_comfort_title, R.string.check_comfort_desc, Icons.Default.Favorite),
    SafetyCheckItem(R.string.check_present_title, R.string.check_present_desc, Icons.Default.People)
)

@Composable
fun CaregiverModeScreen(
    onNavigateBack: () -> Unit,
    onStartSupervised: () -> Unit
) {
    val checked = remember { mutableStateListOf(*BooleanArray(CaregiverChecklist.size).toTypedArray()) }
    CaregiverContent(
        checked = checked,
        onToggle = { index, value -> checked[index] = value },
        onNavigateBack = onNavigateBack,
        onStartSupervised = onStartSupervised
    )
}

/**
 * The caregiver screen with its state passed in. The Start button is disabled until every item is
 * ticked; a line above it says so (so the reason is not hidden inside a faded button), and the
 * disabled button keeps a readable label (audit F-29).
 */
@Composable
internal fun CaregiverContent(
    checked: List<Boolean>,
    onToggle: (Int, Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onStartSupervised: () -> Unit
) {
    val done = checked.count { it }
    val allChecked = done == checked.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        HeaderSurface(containerColor = PurpleText) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                HeaderBackButton(onClick = onNavigateBack)
                val icon = @Composable {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SupervisedUserCircle, contentDescription = null, tint = White, modifier = Modifier.size(32.dp))
                    }
                }
                val words = @Composable { modifier: Modifier ->
                    Column(modifier = modifier) {
                        Text(
                            text = stringResource(R.string.home_caregiver_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = White,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.caregiver_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = White
                        )
                    }
                }
                // the title ("Caregiver") is too wide for a row with the icon at large text
                if (isLargeText()) {
                    icon()
                    words(Modifier)
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        icon()
                        words(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            shape = StreamShapes.Large,
            colors = CardDefaults.cardColors(containerColor = Purple100),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = PurpleText, modifier = Modifier.size(Spacing.xl))
                Text(
                    text = stringResource(R.string.caregiver_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PurpleText
                )
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        // What to do if the patient has pain or dizziness (checklist item 4).
        EmergencyNoticeCard(
            modifier = Modifier.padding(horizontal = Spacing.lg),
            compact = true,
            compactMessage = EmergencyCompactMessage.PAIN
        )

        Spacer(Modifier.height(Spacing.lg))

        SectionCard(title = stringResource(R.string.caregiver_checklist_title)) {
            CaregiverChecklist.forEachIndexed { index, item ->
                CheckRow(
                    icon = item.icon,
                    iconColors = if (checked[index]) ChipColors.Success else ChipColors.Neutral,
                    label = stringResource(item.title),
                    subtitle = stringResource(item.description),
                    checked = checked[index],
                    onCheckedChange = { onToggle(index, it) }
                )
                if (index < CaregiverChecklist.lastIndex) HorizontalDivider(color = Slate100)
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            shape = StreamShapes.Large,
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = stringResource(R.string.caregiver_progress_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.caregiver_progress_count, done, checked.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (allChecked) SuccessGreenText else TextSecondary
                    )
                }
                LinearProgressIndicator(
                    progress = { done.toFloat() / checked.size },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(StreamShapes.XSmall),
                    color = if (allChecked) SuccessGreenSolid else PurpleText,
                    trackColor = Slate100
                )
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        Text(
            text = stringResource(if (allChecked) R.string.caregiver_hint_ready else R.string.caregiver_hint_incomplete),
            style = MaterialTheme.typography.bodyMedium,
            color = if (allChecked) SuccessGreenText else TextPrimary,
            modifier = Modifier
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.sm)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
        StreamButton(
            text = stringResource(R.string.caregiver_start),
            onClick = onStartSupervised,
            enabled = allChecked,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            icon = if (allChecked) Icons.Default.PlayArrow else Icons.Default.Lock
        )

        Spacer(Modifier.height(Spacing.xxl))
    }
}
