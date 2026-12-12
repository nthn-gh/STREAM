package com.tech.stream.ui.screens.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.R
import com.tech.stream.ui.components.DeadEndScreen
import com.tech.stream.ui.components.RefreshOnResume
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.WarningOrangeText
import com.tech.stream.viewmodel.PatientViewModel
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.HeaderBackButton
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.theme.Spacing
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.tech.stream.data.model.assignedExerciseSide
import com.tech.stream.ui.components.StatusChip
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.screens.patient.exerciseDurationStatValue
import com.tech.stream.ui.screens.patient.exerciseDurationText
import com.tech.stream.ui.screens.patient.exerciseRomValue
import com.tech.stream.ui.screens.patient.sideLabel
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.screens.patient.EmergencyNoticeCard
import com.tech.stream.ui.screens.patient.EmergencyCompactMessage

@Composable
fun ExerciseDetailScreen(
    planExerciseId: String,
    onNavigateBack: () -> Unit,
    onStartSession: (AssignedExercise, Boolean, Boolean) -> Unit,
    patientViewModel: PatientViewModel = viewModel()
) {
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()
    val exercise = patientState.assignedExercises.firstOrNull { it.planExerciseId == planExerciseId }

    LaunchedEffect(planExerciseId) {
        patientViewModel.refreshAssignmentsIfNeeded()
    }

    RefreshOnResume {
        patientViewModel.refreshAssignmentsIfNeeded()
    }

    when {
        patientState.isLoading && exercise == null -> {
            DeadEndScreen(
                title = stringResource(R.string.detail_loading_title),
                loading = true,
                onBack = onNavigateBack
            )
        }

        exercise == null -> {
            DeadEndScreen(
                title = stringResource(R.string.detail_unavailable_title),
                message = stringResource(R.string.detail_unavailable_message),
                primaryLabel = stringResource(R.string.action_try_again),
                onPrimary = { patientViewModel.loadPatientData(forceRefresh = true) },
                onBack = onNavigateBack,
                extra = {
                    patientState.error?.let { error ->
                        InlineMessage(message = error, icon = StreamIcons.Goal)
                    }
                }
            )
        }

        else -> {
            ExerciseDetailContent(
                exercise = exercise,
                onNavigateBack = onNavigateBack,
                onStartSession = onStartSession
            )
        }
    }
}

@Composable
internal fun ExerciseDetailContent(
    exercise: AssignedExercise,
    onNavigateBack: () -> Unit,
    onStartSession: (AssignedExercise, Boolean, Boolean) -> Unit
) {
    val side = exercise.assignedExerciseSide()
    // Plain remember deliberately resets both choices on every new visit/session.
    var replayOptedIn by remember(exercise.planExerciseId) { mutableStateOf(false) }
    var videoOptedIn by remember(exercise.planExerciseId) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        // The page scrolls; the Start button below it does not, so it is never nine cards away.
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            HeaderSurface {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    HeaderBackButton(onClick = onNavigateBack)

                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = White,
                        modifier = Modifier.semantics { heading() }
                    )
                    exercise.description?.takeIf { it.isNotBlank() }?.let {
                        Text(text = it, style = MaterialTheme.typography.bodyMedium, color = White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            StatCardRow(
                items = listOf(
                    StatItem("${exercise.sets}", stringResource(R.string.stat_sets), StreamIcons.Exercise, PrimaryBlueText, Blue50),
                    StatItem("${exercise.reps}", stringResource(R.string.stat_reps), StreamIcons.Goal, SuccessGreenText, SuccessGreenLight),
                    StatItem(
                        value = exerciseDurationStatValue(exercise.durationSeconds),
                        label = stringResource(R.string.stat_time),
                        icon = StreamIcons.Timer,
                        iconTint = WarningOrangeText,
                        iconBackground = WarningOrangeLight,
                        spokenValue = exerciseDurationText(exercise.durationSeconds)
                    )
                ),
                modifier = Modifier.padding(horizontal = Spacing.lg)
            )

            if (exercise.difficulty.isNotBlank()) {
                StatusChip(
                    text = stringResource(R.string.detail_difficulty, exercise.difficulty),
                    colors = ChipColors.Info,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
                )
            }

            // Seen before Start. No demo yet shows "Demo coming soon"; nothing is invented.
            DetailCard(stringResource(R.string.detail_demo_gif_title)) {
                DetailDemoContent(demoUrl = exercise.demoUrl, exerciseName = exercise.exerciseName)
            }

            // Only what the therapist or the exercise library actually provided is shown.
            DetailCard(stringResource(R.string.detail_rom_title)) {
                Text(
                    text = exerciseRomValue(exercise.romMinDegrees, exercise.romMaxDegrees)
                        ?: stringResource(R.string.detail_rom_unspecified),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
            }

            if (exercise.targetJoints.isNotEmpty()) {
                DetailCard(stringResource(R.string.detail_joints_title)) {
                    Text(
                        text = exercise.targetJoints.joinToString(", "),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                }
            }

            sideLabel(side)?.let { label ->
                DetailCard(stringResource(R.string.detail_side_title)) {
                    Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }

            exercise.instructions?.takeIf { it.isNotBlank() }?.let { text ->
                DetailCard(stringResource(R.string.detail_instructions_title)) {
                    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }

            exercise.specialInstructions?.takeIf { it.isNotBlank() }?.let { text ->
                DetailCard(stringResource(R.string.detail_therapist_title)) {
                    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }

            if (!exercise.videoUrl.isNullOrBlank()) {
                DetailCard(stringResource(R.string.detail_demo_title)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(StreamIcons.VideoPlay, contentDescription = null, tint = PrimaryBlueText)
                        Text(
                            text = stringResource(R.string.detail_demo_message),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            DetailCard(stringResource(R.string.detail_tips_title)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(StreamIcons.Tip, contentDescription = null, tint = WarningOrangeText)
                    Text(
                        text = sideLabel(side, lowercase = true)
                            ?.let { stringResource(R.string.detail_tip_side, it) }
                            ?: stringResource(R.string.detail_tip_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                }
                // The calibration needs the head-to-hips view; say so before Start, not only when it fails.
                Spacer(modifier = Modifier.height(Spacing.md))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(StreamIcons.Camera, contentDescription = null, tint = PrimaryBlueText)
                    Text(
                        text = stringResource(R.string.frame_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                }
            }

            DetailCard(stringResource(R.string.detail_sharing_title)) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        val label = stringResource(R.string.replay_opt_in)
                        Text(label, style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = replayOptedIn, onCheckedChange = { replayOptedIn = it },
                            modifier = Modifier.semantics { contentDescription = label })
                    }
                    Text(stringResource(R.string.replay_disclosure),
                        style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        val label = stringResource(R.string.video_opt_in)
                        Text(label, style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = videoOptedIn, onCheckedChange = { videoOptedIn = it },
                            modifier = Modifier.semantics { contentDescription = label })
                    }
                    Text(stringResource(R.string.video_disclosure),
                        style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = White,
            tonalElevation = Spacing.sm
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Standing safety reminder, always shown, in the app's notice style (not therapist
                // instructions). Same wording as the session strip: emergency_compact_pain.
                // TODO(PENDING CLINICIAN REVIEW): wording lives in the emergency_* strings.
                EmergencyNoticeCard(
                    compact = true,
                    compactMessage = EmergencyCompactMessage.PAIN,
                    collapseAtLargeFonts = true,
                    showCallButton = false
                )
                StreamButton(
                    text = stringResource(R.string.detail_start),
                    onClick = { onStartSession(exercise, replayOptedIn, videoOptedIn) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = StreamIcons.Play
                )
            }
        }
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
    ) {
        Text(
            text = title,
            color = TextSecondary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .padding(bottom = Spacing.sm)
                .semantics { heading() }
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = White)
        ) {
            Column(modifier = Modifier.padding(Spacing.lg), content = content)
        }
    }
}
