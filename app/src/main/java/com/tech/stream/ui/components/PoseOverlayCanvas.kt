package com.tech.stream.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.tech.stream.ml.RepCounter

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

@Composable
fun PoseOverlayCanvas(
    result: PoseLandmarkerResult?,
    handResult: HandLandmarkerResult?,
    imageWidth: Int,
    imageHeight: Int,
    isGoodForm: Boolean,
    trackedArm: RepCounter.ArmSide? = null,
    trackedHandIndex: Int? = null,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (imageWidth <= 1 || imageHeight <= 1) return@Canvas

        val poseLandmarks = result?.landmarks()?.firstOrNull()
        val activeColor = if (isGoodForm) Color(0xFF10B981) else Color(0xFFEF4444)
        val passiveColor = Color.White.copy(alpha = 0.28f)
        val torsoColor = Color.White.copy(alpha = 0.22f)
        val handPassiveColor = Color(0xFF93C5FD).copy(alpha = 0.45f)

        fun project(landmark: NormalizedLandmark): Offset {
            return Offset(
                x = (1f - landmark.x()) * size.width,
                y = landmark.y() * size.height
            )
        }

        fun drawLines(
            landmarks: List<NormalizedLandmark>,
            connections: List<Pair<Int, Int>>,
            color: Color,
            strokeWidth: Float
        ) {
            connections.forEach { (startIdx, endIdx) ->
                if (startIdx < landmarks.size && endIdx < landmarks.size) {
                    drawLine(
                        color = color,
                        start = project(landmarks[startIdx]),
                        end = project(landmarks[endIdx]),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        poseLandmarks?.let { landmarks ->
            drawLines(landmarks, TORSO_CONNECTIONS, torsoColor, 6f)
            drawLines(landmarks, LEG_CONNECTIONS, torsoColor.copy(alpha = 0.14f), 4f)

            drawLines(
                landmarks,
                LEFT_ARM_CONNECTIONS,
                if (trackedArm == null || trackedArm == RepCounter.ArmSide.LEFT) activeColor else passiveColor,
                if (trackedArm == RepCounter.ArmSide.LEFT) 8f else 5f
            )
            drawLines(
                landmarks,
                RIGHT_ARM_CONNECTIONS,
                if (trackedArm == null || trackedArm == RepCounter.ArmSide.RIGHT) activeColor else passiveColor,
                if (trackedArm == RepCounter.ArmSide.RIGHT) 8f else 5f
            )

            listOf(11, 12, 13, 14, 15, 16).forEach { index ->
                if (index < landmarks.size) {
                    val color = when {
                        trackedArm == RepCounter.ArmSide.LEFT && index in listOf(11, 13, 15) -> activeColor
                        trackedArm == RepCounter.ArmSide.RIGHT && index in listOf(12, 14, 16) -> activeColor
                        trackedArm == null && index in listOf(11, 12, 13, 14, 15, 16) -> activeColor
                        else -> passiveColor
                    }

                    drawCircle(
                        color = color,
                        radius = if (index == 15 || index == 16) 10f else 8f,
                        center = project(landmarks[index])
                    )
                }
            }
        }

        handResult?.landmarks()?.forEachIndexed { index, landmarks ->
            val isTrackedHand = trackedHandIndex == null || trackedHandIndex == index
            val color = if (isTrackedHand) activeColor else handPassiveColor
            val strokeWidth = if (isTrackedHand) 7f else 4f

            drawLines(landmarks, HAND_CONNECTIONS, color, strokeWidth)

            landmarks.forEachIndexed { landmarkIndex, landmark ->
                drawCircle(
                    color = color,
                    radius = when {
                        landmarkIndex == 0 -> 8f
                        landmarkIndex in setOf(4, 8, 12, 16, 20) -> if (isTrackedHand) 6.5f else 5f
                        else -> if (isTrackedHand) 5.5f else 4f
                    },
                    center = project(landmark)
                )
            }
        }
    }
}
