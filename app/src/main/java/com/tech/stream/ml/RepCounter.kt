package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.acos
import kotlin.math.sqrt

class RepCounter(
    private val exerciseType: ExerciseType = ExerciseType.ELBOW_FLEXION
) {

    private var isInUpPosition = false
    private var repCount = 0
    private var currentAngle = 0f
    private var feedback = "Get ready..."
    private var isCorrectForm = true

    enum class ExerciseType {
        ELBOW_FLEXION,      // Bicep curls, elbow bends
        SHOULDER_FLEXION,   // Arm raises
        WRIST_ROTATION      // Wrist circles
    }

    data class RepResult(
        val repCount: Int,
        val angle: Float,
        val feedback: String,
        val isCorrectForm: Boolean
    )

    fun processLandmarks(landmarks: List<NormalizedLandmark>): RepResult {
        val angle = when (exerciseType) {
            ExerciseType.ELBOW_FLEXION -> {
                // Right arm: shoulder(12) → elbow(14) → wrist(16)
                if (landmarks.size > 16) {
                    calculateAngle(
                        landmarks[12].x(), landmarks[12].y(),
                        landmarks[14].x(), landmarks[14].y(),
                        landmarks[16].x(), landmarks[16].y()
                    )
                } else null
            }
            ExerciseType.SHOULDER_FLEXION -> {
                // Right arm: hip(24) → shoulder(12) → elbow(14)
                if (landmarks.size > 14) {
                    calculateAngle(
                        landmarks[24].x(), landmarks[24].y(),
                        landmarks[12].x(), landmarks[12].y(),
                        landmarks[14].x(), landmarks[14].y()
                    )
                } else null
            }
            ExerciseType.WRIST_ROTATION -> {
                // Elbow(14) → wrist(16) → index finger MCP(20)
                if (landmarks.size > 20) {
                    calculateAngle(
                        landmarks[14].x(), landmarks[14].y(),
                        landmarks[16].x(), landmarks[16].y(),
                        landmarks[20].x(), landmarks[20].y()
                    )
                } else null
            }
        }

        if (angle == null) {
            return RepResult(repCount, 0f, "Position yourself in frame", false)
        }

        currentAngle = angle
        countRep(angle)

        return RepResult(repCount, angle, feedback, isCorrectForm)
    }

    private fun countRep(angle: Float) {
        when (exerciseType) {
            ExerciseType.ELBOW_FLEXION -> {
                when {
                    angle > 160f -> {
                        // Arm is straight — "down" position
                        if (isInUpPosition) {
                            // Completed a rep (was bent, now straight)
                            repCount++
                            feedback = "Rep $repCount! ✓ Great job"
                        }
                        isInUpPosition = false
                        isCorrectForm = true
                    }
                    angle < 50f -> {
                        // Arm is fully bent — "up" position
                        isInUpPosition = true
                        feedback = "Good! Now lower slowly"
                        isCorrectForm = true
                    }
                    angle in 50f..160f -> {
                        feedback = if (angle < 100f) "Keep curling up!" else "Lower the arm"
                        isCorrectForm = true
                    }
                }
            }

            ExerciseType.SHOULDER_FLEXION -> {
                when {
                    angle < 30f -> {
                        if (isInUpPosition) {
                            repCount++
                            feedback = "Rep $repCount! ✓ Great job"
                        }
                        isInUpPosition = false
                        isCorrectForm = true
                    }
                    angle > 80f -> {
                        isInUpPosition = true
                        feedback = "Good! Now lower slowly"
                        isCorrectForm = true
                    }
                    else -> {
                        feedback = if (angle < 50f) "Raise your arm higher!" else "Lower slowly"
                        isCorrectForm = true
                    }
                }
            }

            ExerciseType.WRIST_ROTATION -> {
                when {
                    angle > 150f -> {
                        if (isInUpPosition) {
                            repCount++
                            feedback = "Rep $repCount! ✓ Keep going"
                        }
                        isInUpPosition = false
                        isCorrectForm = true
                    }
                    angle < 60f -> {
                        isInUpPosition = true
                        feedback = "Good rotation! Come back"
                        isCorrectForm = true
                    }
                    else -> {
                        feedback = "Rotate your wrist"
                        isCorrectForm = true
                    }
                }
            }
        }
    }

    private fun calculateAngle(
        ax: Float, ay: Float,
        bx: Float, by: Float,
        cx: Float, cy: Float
    ): Float {
        // Vector BA and BC
        val baX = ax - bx
        val baY = ay - by
        val bcX = cx - bx
        val bcY = cy - by

        val dotProduct = baX * bcX + baY * bcY
        val magBA = sqrt((baX * baX + baY * baY).toDouble())
        val magBC = sqrt((bcX * bcX + bcY * bcY).toDouble())

        if (magBA == 0.0 || magBC == 0.0) return 0f

        val cosAngle = (dotProduct / (magBA * magBC)).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosAngle)).toFloat()
    }

    fun reset() {
        repCount = 0
        isInUpPosition = false
        feedback = "Get ready..."
        isCorrectForm = true
    }

    fun getCount() = repCount
}