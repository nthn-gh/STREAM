package com.tech.stream.ui.screens.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ui.components.ExerciseDemoMedia
import com.tech.stream.ui.components.demoMotionReduced
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.White

/** The demo's own button ("Hide demo" / "Show demo"): at least this tall, on a screen where nothing else is smaller. */
internal val DEMO_BUTTON_MIN_HEIGHT = 52.dp

/** In the session the demo is never drawn larger than this (the file is 480 x 480, so it is still sharp). */
internal val SESSION_DEMO_MAX_SIZE = 200.dp

/**
 * Normal text sizes: the demo and its button sit side by side. The button column is never narrower than
 * this, so "Hide demo" stays on one line (the picture gives up width first).
 */
private val SESSION_DEMO_SIDE_COLUMN_WIDTH = 124.dp

/** The least room the demo block asks for before the scroll area scrolls instead (side by side). */
private val SESSION_DEMO_MIN_BLOCK_SIDE_BY_SIDE = 108.dp

/** The same at large text sizes, where the caption, the picture and the button are stacked. */
private val SESSION_DEMO_MIN_BLOCK_STACKED = 232.dp

/** Height given to the demo block when the room around it is not bounded (a layout with no cap). */
private val SESSION_DEMO_UNBOUNDED_BLOCK_HEIGHT = 300.dp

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
 * Whether the patient has hidden the session demo. One state for the get-ready card and the control
 * panel, so hiding it in one place keeps it hidden in the other. It only decides what is drawn.
 * At large text sizes it starts hidden ("Show demo" is on screen): there is no room for the picture
 * without pushing it below the fold, and a demo you have to scroll to is no use.
 */
@Stable
internal class SessionDemoState(visible: Boolean = true, forced: Boolean = false, repsVisible: Boolean = false) {
    /** The demo in the get-ready card. */
    var visible by mutableStateOf(visible)

    /** True once the patient has used Hide / Show in the card: from then on it is never hidden for them. */
    var forced by mutableStateOf(forced)

    /**
     * The demo in the control panel during the reps. It starts hidden: the panel keeps the height it had
     * while getting ready (the camera must not resize when the reps start), and that height has no spare
     * room. Show demo is the patient's choice; the panel then grows by the picture.
     */
    var repsVisible by mutableStateOf(repsVisible)

    fun toggleGetReady() {
        visible = !visible
        forced = true
    }

    fun toggleReps() {
        repsVisible = !repsVisible
    }
}

@Composable
internal fun rememberSessionDemoState(): SessionDemoState {
    val startsVisible = !isLargeText()
    return rememberSaveable(
        saver = listSaver<SessionDemoState, Boolean>(
            save = { listOf(it.visible, it.forced, it.repsVisible) },
            restore = { SessionDemoState(it[0], it[1], it[2]) }
        )
    ) {
        SessionDemoState(startsVisible)
    }
}

/** The demo address when there is one to show (not null, not blank), else null: then nothing demo-related is drawn. */
internal fun sessionDemoAddress(demoUrl: String?): String? = demoUrl?.takeIf { it.isNotBlank() }?.trim()

/**
 * Whether the session demo is animating: yes while the session runs, no while it is paused (the session's
 * own Pause button pauses it, and resuming plays it again), and never when the phone's animations are off.
 */
@Composable
internal fun sessionDemoPlaying(sessionPaused: Boolean): Boolean {
    val context = LocalContext.current
    val reduced = remember(context) { demoMotionReduced(context) }
    return !sessionPaused && !reduced
}

/** The demo picture in the control panel (under the counter), at most [SESSION_REPS_DEMO_MAX_SIZE] square. */
@Composable
internal fun RepsDemoPicture(demoUrl: String, exerciseName: String, playing: Boolean, modifier: Modifier = Modifier) {
    DemoPicture(
        demoUrl, exerciseName, playing, "session_demo",
        modifier
            .sizeIn(maxWidth = SESSION_REPS_DEMO_MAX_SIZE, maxHeight = SESSION_REPS_DEMO_MAX_SIZE)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
    )
}

/** How much room the demo block asks for at least (see [DemoBelowContent]). */
@Composable
internal fun sessionDemoMinBlockHeight(): Dp =
    if (isLargeText()) SESSION_DEMO_MIN_BLOCK_STACKED else SESSION_DEMO_MIN_BLOCK_SIDE_BY_SIDE

/**
 * The session demo: the picture as large as the room allows (at most [SESSION_DEMO_MAX_SIZE]), a caption
 * ("Watch, then copy", only when [showCaption]) and one labelled button, "Hide demo" / "Show demo".
 * Hidden, only the button is left. Normal text sizes: picture on the left, caption and button on the right.
 * Large text sizes: caption, picture and button stacked. The picture takes whatever height [modifier]
 * allows. [tagPrefix] names the nodes for tests: the picture is [tagPrefix], the button [tagPrefix]_toggle.
 */
@Composable
internal fun SessionDemoBlock(
    demoUrl: String,
    exerciseName: String,
    state: SessionDemoState,
    playing: Boolean,
    tagPrefix: String,
    showCaption: Boolean,
    modifier: Modifier = Modifier,
    maxPicture: Dp = SESSION_DEMO_MAX_SIZE
) {
    val stacked = isLargeText()
    BoxWithConstraints(modifier = modifier) {
        val picture: @Composable (Modifier) -> Unit = { pictureModifier ->
            DemoPicture(demoUrl, exerciseName, playing, tagPrefix, pictureModifier)
        }
        if (stacked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                if (state.visible) {
                    if (showCaption) DemoCaption()
                    picture(
                        Modifier
                            .weight(1f, fill = false)
                            .sizeIn(maxWidth = maxPicture, maxHeight = maxPicture)
                            .aspectRatio(1f)
                    )
                }
                DemoVisibilityButton(state.visible, tagPrefix, state::toggleGetReady)
            }
        } else {
            val pictureMax = minOf(maxPicture, maxWidth - Spacing.md - SESSION_DEMO_SIDE_COLUMN_WIDTH)
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.visible) {
                    picture(
                        Modifier
                            .sizeIn(maxWidth = pictureMax, maxHeight = pictureMax)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    )
                }
                Column(
                    modifier = Modifier.widthIn(min = SESSION_DEMO_SIDE_COLUMN_WIDTH),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    if (state.visible && showCaption) DemoCaption()
                    DemoVisibilityButton(state.visible, tagPrefix, state::toggleGetReady)
                }
            }
        }
    }
}

@Composable
private fun DemoPicture(demoUrl: String, exerciseName: String, playing: Boolean, tag: String, modifier: Modifier) {
    Box(modifier = modifier.clip(StreamShapes.Medium).testTag(tag)) {
        ExerciseDemoMedia(
            demoUrl = demoUrl,
            description = exerciseDemoDescription(exerciseName),
            playing = playing,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * The demo for the get-ready card, laid out as one column to the LEFT of the instruction: "Watch, then
 * copy", a square picture [pictureSize] wide, and the Hide demo button. The column is at least wide
 * enough for the button.
 */
@Composable
internal fun GetReadyDemoColumn(
    demoUrl: String,
    exerciseName: String,
    state: SessionDemoState,
    playing: Boolean,
    pictureSize: Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(maxOf(pictureSize, SESSION_DEMO_SIDE_COLUMN_WIDTH)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        DemoCaption()
        DemoPicture(demoUrl, exerciseName, playing, GET_READY_DEMO_TAG, Modifier.size(pictureSize))
        DemoVisibilityButton(state.visible, GET_READY_DEMO_TAG, state::toggleGetReady)
    }
}

internal const val GET_READY_DEMO_TAG = "calibration_demo"

/** In the reps phase the demo is a reminder, not the main thing: never larger than this, so the camera keeps its room. */
internal val SESSION_REPS_DEMO_MAX_SIZE = 128.dp

/** The smallest picture in the get-ready card; below this the card scrolls instead. */
internal val GET_READY_DEMO_MIN_PICTURE = 96.dp

/** Room the get-ready prompt keeps beside the demo: the picture gives up width before the words do. */
internal val GET_READY_PROMPT_MIN_WIDTH = 152.dp

/** What the get-ready column needs besides the picture: the caption, the button and their gaps. */
internal val GET_READY_DEMO_CHROME_HEIGHT = DEMO_BUTTON_MIN_HEIGHT + 24.dp + Spacing.sm * 2

@Composable
private fun DemoCaption() {
    Text(
        text = stringResource(R.string.demo_watch_then_copy),
        style = MaterialTheme.typography.bodyLarge,
        color = White,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}

/** "Hide demo" / "Show demo": a labelled button, at least [DEMO_BUTTON_MIN_HEIGHT] tall. */
@Composable
internal fun DemoVisibilityButton(shown: Boolean, tagPrefix: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = DEMO_BUTTON_MIN_HEIGHT).testTag("${tagPrefix}_toggle"),
        shape = StreamShapes.Medium,
        border = BorderStroke(1.dp, White),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = White),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        Text(
            text = stringResource(if (shown) R.string.demo_hide else R.string.demo_show),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * [content] with the demo block under it, the block taking the room that is left in a scrolling area
 * that is [viewportMax] tall (use the height the scroll area is capped to). [content] is never squeezed:
 * if the room left is less than [minBlockHeight] the block keeps that much and the area scrolls.
 * With no cap ([viewportMax] infinite) the block gets a fixed height.
 */
@Composable
internal fun DemoBelowContent(
    viewportMax: Dp,
    gap: Dp,
    minBlockHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
    demo: @Composable () -> Unit
) {
    Layout(
        content = {
            Box { content() }
            Box { demo() }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val main = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity))
        val gapPx = gap.roundToPx()
        val demoHeight = if (viewportMax == Dp.Infinity) {
            SESSION_DEMO_UNBOUNDED_BLOCK_HEIGHT.roundToPx()
        } else {
            (viewportMax.roundToPx() - main.height - gapPx).coerceAtLeast(minBlockHeight.roundToPx())
        }
        val block = measurables[1].measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = demoHeight))
        val width = maxOf(main.width, block.width).coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(width, main.height + gapPx + block.height) {
            main.placeRelative(0, 0)
            block.placeRelative((width - block.width) / 2, main.height + gapPx)
        }
    }
}
