package com.tech.stream.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.tech.stream.ml.RepCounter
import com.tech.stream.ui.theme.CameraScrim
import com.tech.stream.ui.theme.FormAdjust
import com.tech.stream.ui.theme.FormGood

private val TORSO_CONNECTIONS = listOf(
    11 to 12,
    11 to 23,
    12 to 24,
    23 to 24
)

private val LEFT_ARM_CONNECTIONS = listOf(11 to 13, 13 to 15)
private val RIGHT_ARM_CONNECTIONS = listOf(12 to 14, 14 to 16)
private val LEG_CONNECTIONS = listOf(23 to 25, 25 to 27, 24 to 26, 26 to 28)

private val HAND_CONNECTIONS = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 4,
    0 to 5, 5 to 6, 6 to 7, 7 to 8,
    5 to 9, 9 to 10, 10 to 11, 11 to 12,
    9 to 13, 13 to 14, 14 to 15, 15 to 16,
    13 to 17, 17 to 18, 18 to 19, 19 to 20,
    0 to 17
)

/** Dash and gap, in px, of the "adjust" skeleton: the shape that says it without the colour. */
private val ADJUST_DASH = floatArrayOf(18f, 14f)

/**
 * The skeleton over the live preview, for the form check, where **good form and "adjust" must differ by more than colour**. The tracked arm and hand are
 *  - good form: solid teal line, filled joints;
 *  - adjust: dashed orange line, hollow ring joints (same line weight, different shape).
 * Teal and orange are a colour-blind-safe pair (they differ on the blue-yellow axis, not red-green) and
 * come out almost the same grey in a greyscale render, which is why the dash and the ring carry the
 * message. Every coloured line has a dark halo (the camera scrim colour) so it stays visible over a
 * bright wall or a dark room.
 *
 * Landmarks are placed with [OverlayTransform]: the same crop and mirror as the preview underneath.
 */
@Composable
fun PoseOverlayCanvas(
    result: PoseLandmarkerResult?,
    handResult: HandLandmarkerResult?,
    imageWidth: Int,
    imageHeight: Int,
    isGoodForm: Boolean,
    trackedArm: RepCounter.ArmSide? = null,
    trackedHandIndex: Int? = null,
    mirrored: Boolean = true,
    modifier: Modifier = Modifier
) {
    SkeletonCanvas(
        pose = result?.landmarks()?.firstOrNull(),
        hands = handResult?.landmarks().orEmpty(),
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        isGoodForm = isGoodForm,
        trackedArm = trackedArm,
        trackedHandIndex = trackedHandIndex,
        mirrored = mirrored,
        modifier = modifier
    )
}

/** The drawing itself, from plain landmark lists so it can be rendered and tested without a camera. */
@Composable
fun SkeletonCanvas(
    pose: List<NormalizedLandmark>?,
    hands: List<List<NormalizedLandmark>>,
    imageWidth: Int,
    imageHeight: Int,
    isGoodForm: Boolean,
    trackedArm: RepCounter.ArmSide? = null,
    trackedHandIndex: Int? = null,
    mirrored: Boolean = true,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawSkeleton(pose, hands, imageWidth, imageHeight, isGoodForm, trackedArm, trackedHandIndex, mirrored)
    }
}

/** The drawing, as a function of a draw scope so a test can draw it into a bitmap without a screen. */
internal fun DrawScope.drawSkeleton(
    pose: List<NormalizedLandmark>?,
    hands: List<List<NormalizedLandmark>>,
    imageWidth: Int,
    imageHeight: Int,
    isGoodForm: Boolean,
    trackedArm: RepCounter.ArmSide?,
    trackedHandIndex: Int?,
    mirrored: Boolean
) {
    if (imageWidth <= 1 || imageHeight <= 1 || size.width <= 0f || size.height <= 0f) return

    val transform = OverlayTransform(imageWidth, imageHeight, size.width, size.height, mirrored)
    val activeColor = if (isGoodForm) FormGood else FormAdjust
    val passiveColor = Color.White.copy(alpha = 0.35f)
    val torsoColor = Color.White.copy(alpha = 0.28f)
    val handPassiveColor = Color.White.copy(alpha = 0.45f)

    fun project(landmark: NormalizedLandmark): Offset = transform.map(landmark.x(), landmark.y())

    fun drawLines(
        landmarks: List<NormalizedLandmark>,
        connections: List<Pair<Int, Int>>,
        color: Color,
        strokeWidth: Float,
        emphasised: Boolean
    ) {
        connections.forEach { (startIdx, endIdx) ->
            if (startIdx < landmarks.size && endIdx < landmarks.size) {
                val start = project(landmarks[startIdx])
                val end = project(landmarks[endIdx])
                if (emphasised) {
                    // dark halo first, solid even for a dashed line, so the edge is visible on any picture
                    drawLine(CameraScrim, start, end, strokeWidth + 6f, StrokeCap.Round)
                }
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = strokeWidth,
                    cap = if (emphasised && !isGoodForm) StrokeCap.Butt else StrokeCap.Round,
                    pathEffect = if (emphasised && !isGoodForm) PathEffect.dashPathEffect(ADJUST_DASH) else null
                )
            }
        }
    }

    /** Filled disc for good form, hollow ring for adjust; emphasised joints get the dark halo. */
    fun drawJoint(center: Offset, radius: Float, color: Color, emphasised: Boolean) {
        if (!emphasised) {
            drawCircle(color = color, radius = radius, center = center)
            return
        }
        drawCircle(color = CameraScrim, radius = radius + 4f, center = center)
        if (isGoodForm) {
            drawCircle(color = color, radius = radius, center = center)
        } else {
            drawCircle(color = color, radius = radius + 1f, center = center, style = Stroke(width = 5f))
        }
    }

    pose?.let { landmarks ->
        drawLines(landmarks, TORSO_CONNECTIONS, torsoColor, 6f, emphasised = false)
        drawLines(landmarks, LEG_CONNECTIONS, torsoColor.copy(alpha = 0.16f), 4f, emphasised = false)

        val leftTracked = trackedArm == null || trackedArm == RepCounter.ArmSide.LEFT
        val rightTracked = trackedArm == null || trackedArm == RepCounter.ArmSide.RIGHT
        drawLines(
            landmarks, LEFT_ARM_CONNECTIONS,
            if (leftTracked) activeColor else passiveColor,
            if (trackedArm == RepCounter.ArmSide.LEFT) 8f else if (leftTracked) 7f else 5f,
            emphasised = leftTracked
        )
        drawLines(
            landmarks, RIGHT_ARM_CONNECTIONS,
            if (rightTracked) activeColor else passiveColor,
            if (trackedArm == RepCounter.ArmSide.RIGHT) 8f else if (rightTracked) 7f else 5f,
            emphasised = rightTracked
        )

        listOf(11, 12, 13, 14, 15, 16).forEach { index ->
            if (index < landmarks.size) {
                val tracked = when (index) {
                    11, 13, 15 -> leftTracked
                    else -> rightTracked
                }
                drawJoint(
                    center = project(landmarks[index]),
                    radius = if (index == 15 || index == 16) 10f else 8f,
                    color = if (tracked) activeColor else passiveColor,
                    emphasised = tracked
                )
            }
        }
    }

    hands.forEachIndexed { index, landmarks ->
        val isTrackedHand = trackedHandIndex == null || trackedHandIndex == index
        val color = if (isTrackedHand) activeColor else handPassiveColor
        val strokeWidth = if (isTrackedHand) 7f else 4f

        drawLines(landmarks, HAND_CONNECTIONS, color, strokeWidth, emphasised = isTrackedHand)

        landmarks.forEachIndexed { landmarkIndex, landmark ->
            drawJoint(
                center = project(landmark),
                radius = when {
                    landmarkIndex == 0 -> 8f
                    landmarkIndex in setOf(4, 8, 12, 16, 20) -> if (isTrackedHand) 6.5f else 5f
                    else -> if (isTrackedHand) 5.5f else 4f
                },
                color = color,
                emphasised = isTrackedHand && landmarkIndex in setOf(0, 4, 8, 12, 16, 20)
            )
        }
    }
}
