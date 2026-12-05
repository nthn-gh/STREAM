package com.tech.stream.ui.screens.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ui.components.DemoIconButton
import com.tech.stream.ui.components.ExerciseDemoMedia
import com.tech.stream.ui.components.demoMotionReduced
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Slate700
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.White

/** Size of the demo in the session's control panel: small, so the rep counter keeps its room. */
internal val SESSION_DEMO_SIZE = 104.dp

/** The demo on the details screen never grows past this width (the file is 480 x 480). */
private val DETAIL_DEMO_MAX_WIDTH = 280.dp

/**
 * What a screen reader says for the demo of [exerciseName]. Only Elbow Flexion has a demo today; any
 * other exercise gets the generic line until the description comes from the exercise record.
 */
@Composable
internal fun exerciseDemoDescription(exerciseName: String): String =
    if (exerciseName.trim().equals("Elbow Flexion", ignoreCase = true)) stringResource(R.string.demo_desc_elbow_flexion)
    else stringResource(R.string.demo_desc_generic, exerciseName)

/**
 * Body of the "Demo" card on the details screen, before the patient starts.
 * No demo yet (null or blank address): the plain "Demo coming soon" line, no image, no broken image.
 * Motion is off at first when the phone's animations are off; the button still lets the patient play it.
 */
@Composable
internal fun DetailDemoContent(demoUrl: String?, exerciseName: String) {
    if (demoUrl.isNullOrBlank()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("detail_demo_placeholder")
        ) {
            Icon(StreamIcons.VideoPlay, contentDescription = null, tint = PrimaryBlueText)
            Text(
                text = stringResource(R.string.demo_coming_soon),
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
        }
        return
    }

    val context = LocalContext.current
    var playing by rememberSaveable { mutableStateOf(!demoMotionReduced(context)) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        ExerciseDemoMedia(
            demoUrl = demoUrl.trim(),
            description = exerciseDemoDescription(exerciseName),
            playing = playing,
            modifier = Modifier
                .widthIn(max = DETAIL_DEMO_MAX_WIDTH)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(StreamShapes.Medium)
                .testTag("detail_demo")
        )
        OutlinedButton(
            onClick = { playing = !playing },
            modifier = Modifier.heightIn(min = 52.dp).testTag("detail_demo_toggle"),
            shape = StreamShapes.Medium,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlueText)
        ) {
            Icon(if (playing) StreamIcons.Pause else StreamIcons.Play, contentDescription = null)
            Spacer(Modifier.size(Spacing.sm))
            Text(stringResource(if (playing) R.string.demo_pause else R.string.demo_play))
        }
    }
}

/**
 * The rep counter ([content]) with the demo beside it in the control panel, never over the camera.
 * No [demoUrl]: just [content], exactly as before. At large text sizes the demo sits under the counter
 * instead of beside it. The patient can hide or show it and pause or play it; the session itself is
 * not touched by any of this.
 */
@Composable
internal fun SessionDemoRow(demoUrl: String?, exerciseName: String, content: @Composable () -> Unit) {
    if (demoUrl.isNullOrBlank()) {
        content()
        return
    }
    if (isLargeText()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            content()
            SessionDemoPane(demoUrl, exerciseName)
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(1f)) { content() }
            SessionDemoPane(demoUrl, exerciseName)
        }
    }
}

@Composable
private fun SessionDemoPane(demoUrl: String, exerciseName: String) {
    val context = LocalContext.current
    var visible by rememberSaveable { mutableStateOf(true) }
    var playing by rememberSaveable { mutableStateOf(!demoMotionReduced(context)) }

    if (!visible) {
        DemoIconButton(
            icon = StreamIcons.VideoPlay,
            label = stringResource(R.string.demo_show),
            onClick = { visible = true },
            container = Slate700,
            content = White,
            modifier = Modifier.testTag("session_demo_show")
        )
        return
    }

    Column(
        modifier = Modifier.width(SESSION_DEMO_SIZE).testTag("session_demo"),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        ExerciseDemoMedia(
            demoUrl = demoUrl.trim(),
            description = exerciseDemoDescription(exerciseName),
            playing = playing,
            modifier = Modifier.size(SESSION_DEMO_SIZE).clip(StreamShapes.Small)
        )
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            DemoIconButton(
                icon = if (playing) StreamIcons.Pause else StreamIcons.Play,
                label = stringResource(if (playing) R.string.demo_pause else R.string.demo_play),
                onClick = { playing = !playing },
                container = Slate700,
                content = White,
                modifier = Modifier.testTag("session_demo_toggle")
            )
            DemoIconButton(
                icon = StreamIcons.Close,
                label = stringResource(R.string.demo_hide),
                onClick = { visible = false },
                container = Slate700,
                content = White,
                modifier = Modifier.testTag("session_demo_hide")
            )
        }
    }
}
