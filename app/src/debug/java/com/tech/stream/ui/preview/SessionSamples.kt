package com.tech.stream.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.tech.stream.ml.RepCounter
import com.tech.stream.ui.components.SkeletonCanvas
import com.tech.stream.ui.screens.session.FormStatusPill
import com.tech.stream.ui.theme.Spacing
import java.util.Optional

/**
 * Fixtures for the exercise-session renders that are not the whole screen: the skeleton in both
 * form states over a bright wall and a dark room, in colour and run through a greyscale filter (what a
 * colour-blind person with no colour vision would see). Preview-only data.
 */
object SessionSamples {

    private fun lm(x: Float, y: Float): NormalizedLandmark =
        NormalizedLandmark.create(x, y, 0f, Optional.of(1f), Optional.of(1f))

    /** A person facing the camera, the left arm raised and bent. Normalised to a 480 x 640 frame. */
    val pose: List<NormalizedLandmark> = MutableList(33) { lm(0f, 0f) }.also {
        it[11] = lm(0.38f, 0.30f); it[12] = lm(0.62f, 0.30f)
        it[13] = lm(0.26f, 0.46f); it[14] = lm(0.74f, 0.46f)
        it[15] = lm(0.16f, 0.28f); it[16] = lm(0.76f, 0.64f)
        it[23] = lm(0.42f, 0.62f); it[24] = lm(0.58f, 0.62f)
        it[25] = lm(0.42f, 0.82f); it[26] = lm(0.58f, 0.82f)
        it[27] = lm(0.42f, 0.98f); it[28] = lm(0.58f, 0.98f)
    }

    const val FRAME_WIDTH = 480
    const val FRAME_HEIGHT = 640

    val brightWall = Color(0xFFE9ECEF)
    val darkRoom = Color(0xFF1B1F23)

    /** One skeleton cell: [good] form or "adjust", over [background]. */
    @Composable
    fun SkeletonCell(good: Boolean, background: Color, tag: String, modifier: Modifier = Modifier) {
        Box(modifier = modifier.testTag(tag).background(background)) {
            SkeletonCanvas(
                pose = pose,
                hands = emptyList(),
                imageWidth = FRAME_WIDTH,
                imageHeight = FRAME_HEIGHT,
                isGoodForm = good,
                trackedArm = RepCounter.ArmSide.LEFT,
                mirrored = false,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    /** Good form (left) and "adjust" (right), on a bright wall (top) and a dark room (bottom). */
    @Composable
    fun SkeletonPair(greyscale: Boolean) {
        Column(
            modifier = (if (greyscale) Modifier.greyscale() else Modifier).testTag("skeleton_pair"),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Good form: solid line, filled joints", modifier = Modifier.width(170.dp), style = MaterialTheme.typography.bodyMedium)
                Text("Adjust: dashed line, hollow joints", modifier = Modifier.width(170.dp), style = MaterialTheme.typography.bodyMedium)
            }
            listOf(brightWall to "wall", darkRoom to "room").forEach { (bg, name) ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SkeletonCell(true, bg, "skeleton_good_$name", Modifier.size(width = 170.dp, height = 226.dp))
                    SkeletonCell(false, bg, "skeleton_adjust_$name", Modifier.size(width = 170.dp, height = 226.dp))
                }
            }
        }
    }

    /** The two pill states, as the camera shows them. */
    @Composable
    fun PillStates() {
        Box(Modifier.background(Color(0xFF5F6D6A)).fillMaxWidth().padding(Spacing.lg)) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                FormStatusPill(isGoodForm = true, coaching = "Keep going")
                FormStatusPill(isGoodForm = false, coaching = "Keep your left elbow close to your side")
            }
        }
    }
}

/** Draws the content with all colour taken out (luminance only), to check what survives without colour. */
fun Modifier.greyscale(): Modifier = drawWithContent {
    val paint = Paint().apply {
        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), paint)
        drawContent()
        canvas.restore()
    }
}
