package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt

class RepCounter(
    private val exerciseType: ExerciseType = ExerciseType.ELBOW_FLEXION,
    private val preferredArm: ArmSide? = null
) {

    private var isInUpPosition = false
    private var repCount = 0
    private var feedback = "Get ready..."
    private var isCorrectForm = true
    private var trackedArm: ArmSide? = preferredArm

    enum class ExerciseType {
        ELBOW_FLEXION,
        SHOULDER_FLEXION,
        WRIST_ROTATION
    }

    enum class ArmSide {
        LEFT, RIGHT
    }

    data class RepResult(
        val repCount: Int,
        val angle: Float,
        val feedback: String,
        val isCorrectForm: Boolean,
        val trackedArm: ArmSide? = null,
        val handDetected: Boolean = false,
        val trackedHandIndex: Int? = null,
        val extendedFingerCount: Int = 0
    )

    private data class ArmPose(
        val side: ArmSide,
        val shoulder: NormalizedLandmark,
        val elbow: NormalizedLandmark,
        val wrist: NormalizedLandmark,
        val hip: NormalizedLandmark
    )

    private data class HandPose(
        val index: Int,
        val landmarks: List<NormalizedLandmark>,
        val wrist: NormalizedLandmark,
        val thumbTip: NormalizedLandmark,
        val indexTip: NormalizedLandmark,
        val middleTip: NormalizedLandmark,
        val ringTip: NormalizedLandmark,
        val pinkyTip: NormalizedLandmark,
        val fingerExtendedCount: Int
    )

    fun processLandmarks(
        poseLandmarks: List<NormalizedLandmark>,
        handLandmarkerResult: HandLandmarkerResult? = null
    ): RepResult {
        val leftArm = extractArmPose(poseLandmarks, ArmSide.LEFT)
        val rightArm = extractArmPose(poseLandmarks, ArmSide.RIGHT)
        val armPose = selectTrackedArm(leftArm, rightArm)

        if (armPose == null) {
            return RepResult(
                repCount = repCount,
                angle = 0f,
                feedback = preferredArm?.let { "Move your ${it.label()} arm into frame" }
                    ?: "Move your full arm into frame",
                isCorrectForm = false,
                trackedArm = preferredArm
            )
        }

        val trackedHand = selectTrackedHand(handLandmarkerResult, armPose)
        val angle = calculateExerciseAngle(armPose, trackedHand)

        if (angle == null) {
            return RepResult(
                repCount = repCount,
                angle = 0f,
                feedback = "Align your ${armPose.side.label()} arm with the camera",
                isCorrectForm = false,
                trackedArm = armPose.side,
                handDetected = trackedHand != null,
                trackedHandIndex = trackedHand?.index,
                extendedFingerCount = trackedHand?.fingerExtendedCount ?: 0
            )
        }

        countRep(angle, armPose, trackedHand)

        return RepResult(
            repCount = repCount,
            angle = angle,
            feedback = feedback,
            isCorrectForm = isCorrectForm,
            trackedArm = armPose.side,
            handDetected = trackedHand != null,
            trackedHandIndex = trackedHand?.index,
            extendedFingerCount = trackedHand?.fingerExtendedCount ?: 0
        )
    }

    private fun countRep(angle: Float, armPose: ArmPose, handPose: HandPose?) {
        when (exerciseType) {
            ExerciseType.ELBOW_FLEXION -> countElbowFlexion(angle, armPose, handPose)
            ExerciseType.SHOULDER_FLEXION -> countShoulderFlexion(angle, armPose, handPose)
            ExerciseType.WRIST_ROTATION -> countWristRotation(angle, armPose, handPose)
        }
    }

    private fun countElbowFlexion(angle: Float, armPose: ArmPose, handPose: HandPose?) {
        val armLabel = armPose.side.label()
        val elbowCloseToBody = abs(armPose.elbow.x() - armPose.hip.x()) < 0.18f
        val wristAboveElbow = armPose.wrist.y() < armPose.elbow.y()
        val openHand = handPose != null && handPose.fingerExtendedCount >= 3

        when {
            handPose == null -> {
                isCorrectForm = false
                feedback = "Show your $armLabel hand for full tracking"
            }
            !openHand -> {
                isCorrectForm = false
                feedback = "Open at least 3 fingers on your $armLabel hand"
            }
            !elbowCloseToBody -> {
                isCorrectForm = false
                feedback = "Keep your $armLabel elbow close to your side"
            }
            angle > 160f -> {
                if (isInUpPosition) {
                    repCount++
                    feedback = "Rep $repCount! Great $armLabel arm control"
                } else {
                    feedback = "Curl your $armLabel arm upward"
                }
                isInUpPosition = false
                isCorrectForm = true
            }
            angle < 55f -> {
                isInUpPosition = true
                isCorrectForm = wristAboveElbow
                feedback = if (wristAboveElbow) {
                    "Nice curl. Lower your $armLabel arm slowly"
                } else {
                    "Lift your $armLabel hand a little higher"
                }
            }
            else -> {
                isCorrectForm = true
                feedback = if (angle < 100f) {
                    "Keep curling your $armLabel arm"
                } else {
                    "Lower your $armLabel arm slowly"
                }
            }
        }
    }

    private fun countShoulderFlexion(angle: Float, armPose: ArmPose, handPose: HandPose?) {
        val armLabel = armPose.side.label()
        val elbowAngle = calculateAngle(armPose.shoulder, armPose.elbow, armPose.wrist)
        val elbowStraight = elbowAngle > 145f
        val openHand = handPose != null && handPose.fingerExtendedCount >= 4

        when {
            handPose == null -> {
                isCorrectForm = false
                feedback = "Keep your $armLabel hand visible while lifting"
            }
            !openHand -> {
                isCorrectForm = false
                feedback = "Extend your fingers on the $armLabel hand"
            }
            !elbowStraight -> {
                isCorrectForm = false
                feedback = "Keep your $armLabel arm straighter"
            }
            angle < 30f -> {
                if (isInUpPosition) {
                    repCount++
                    feedback = "Rep $repCount! Nice $armLabel shoulder raise"
                } else {
                    feedback = "Start raising your $armLabel arm"
                }
                isInUpPosition = false
                isCorrectForm = true
            }
            angle > 80f -> {
                isInUpPosition = true
                isCorrectForm = true
                feedback = "Good height. Lower your $armLabel arm with control"
            }
            else -> {
                isCorrectForm = true
                feedback = if (angle < 50f) {
                    "Raise your $armLabel arm higher"
                } else {
                    "Control the lowering phase"
                }
            }
        }
    }

    private fun countWristRotation(angle: Float, armPose: ArmPose, handPose: HandPose?) {
        val armLabel = armPose.side.label()
        val openHand = handPose != null && handPose.fingerExtendedCount >= 4

        when {
            handPose == null -> {
                isCorrectForm = false
                feedback = "Show your $armLabel hand for wrist tracking"
            }
            !openHand -> {
                isCorrectForm = false
                feedback = "Spread your $armLabel fingers during the wrist rotation"
            }
            angle > 150f -> {
                if (isInUpPosition) {
                    repCount++
                    feedback = "Rep $repCount! Good $armLabel wrist control"
                } else {
                    feedback = "Rotate your $armLabel wrist through the full range"
                }
                isInUpPosition = false
                isCorrectForm = true
            }
            angle < 60f -> {
                isInUpPosition = true
                isCorrectForm = true
                feedback = "Nice turn. Rotate your $armLabel wrist back slowly"
            }
            else -> {
                isCorrectForm = true
                feedback = "Keep rotating your $armLabel wrist smoothly"
            }
        }
    }

    private fun calculateExerciseAngle(armPose: ArmPose, handPose: HandPose?): Float? {
        return when (exerciseType) {
            ExerciseType.ELBOW_FLEXION -> calculateAngle(armPose.shoulder, armPose.elbow, armPose.wrist)
            ExerciseType.SHOULDER_FLEXION -> calculateAngle(armPose.hip, armPose.shoulder, armPose.elbow)
            ExerciseType.WRIST_ROTATION -> {
                val hand = handPose ?: return null
                calculateAngle(armPose.elbow, armPose.wrist, hand.indexTip)
            }
        }
    }

    private fun selectTrackedArm(leftArm: ArmPose?, rightArm: ArmPose?): ArmPose? {
        val candidates = listOfNotNull(leftArm, rightArm)
        if (candidates.isEmpty()) {
            trackedArm = preferredArm
            return null
        }

        preferredArm?.let { forcedSide ->
            trackedArm = forcedSide
            return candidates.firstOrNull { it.side == forcedSide }
        }

        trackedArm?.let { preferredSide ->
            val preferredArm = candidates.firstOrNull { it.side == preferredSide }
            if (preferredArm != null && armScore(preferredArm) > 0.12f) {
                return preferredArm
            }
        }

        val selected = candidates.maxByOrNull(::armScore)
        trackedArm = selected?.side
        return selected
    }

    private fun selectTrackedHand(
        handLandmarkerResult: HandLandmarkerResult?,
        armPose: ArmPose
    ): HandPose? {
        val hands = handLandmarkerResult
            ?.landmarks()
            ?.mapIndexedNotNull { index, landmarks -> toHandPose(index, landmarks) }
            .orEmpty()

        if (hands.isEmpty()) return null

        return hands
            .filter { distance(it.wrist, armPose.wrist) < 0.25f }
            .minByOrNull { distance(it.wrist, armPose.wrist) }
            ?: hands.minByOrNull { distance(it.wrist, armPose.wrist) }
    }

    private fun toHandPose(index: Int, landmarks: List<NormalizedLandmark>): HandPose? {
        if (landmarks.size < 21) return null

        return HandPose(
            index = index,
            landmarks = landmarks,
            wrist = landmarks[0],
            thumbTip = landmarks[4],
            indexTip = landmarks[8],
            middleTip = landmarks[12],
            ringTip = landmarks[16],
            pinkyTip = landmarks[20],
            fingerExtendedCount = countExtendedFingers(landmarks)
        )
    }

    private fun countExtendedFingers(landmarks: List<NormalizedLandmark>): Int {
        var extended = 0

        if (calculateAngle(landmarks[1], landmarks[2], landmarks[4]) > 145f) extended++
        if (calculateAngle(landmarks[5], landmarks[6], landmarks[8]) > 160f) extended++
        if (calculateAngle(landmarks[9], landmarks[10], landmarks[12]) > 160f) extended++
        if (calculateAngle(landmarks[13], landmarks[14], landmarks[16]) > 160f) extended++
        if (calculateAngle(landmarks[17], landmarks[18], landmarks[20]) > 155f) extended++

        return extended
    }

    private fun extractArmPose(
        landmarks: List<NormalizedLandmark>,
        side: ArmSide
    ): ArmPose? {
        val indices = when (side) {
            ArmSide.LEFT -> intArrayOf(11, 13, 15, 23)
            ArmSide.RIGHT -> intArrayOf(12, 14, 16, 24)
        }

        if (indices.any { it >= landmarks.size }) return null

        return ArmPose(
            side = side,
            shoulder = landmarks[indices[0]],
            elbow = landmarks[indices[1]],
            wrist = landmarks[indices[2]],
            hip = landmarks[indices[3]]
        )
    }

    private fun armScore(armPose: ArmPose): Float {
        return distance(armPose.shoulder, armPose.elbow) + distance(armPose.elbow, armPose.wrist)
    }

    private fun calculateAngle(
        a: NormalizedLandmark,
        b: NormalizedLandmark,
        c: NormalizedLandmark
    ): Float {
        return calculateAngle(a.x(), a.y(), b.x(), b.y(), c.x(), c.y())
    }

    private fun calculateAngle(
        ax: Float, ay: Float,
        bx: Float, by: Float,
        cx: Float, cy: Float
    ): Float {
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

    private fun distance(a: NormalizedLandmark, b: NormalizedLandmark): Float {
        val dx = a.x() - b.x()
        val dy = a.y() - b.y()
        return sqrt(dx * dx + dy * dy)
    }

    private fun ArmSide.label(): String {
        return if (this == ArmSide.LEFT) "left" else "right"
    }

    fun reset() {
        repCount = 0
        isInUpPosition = false
        feedback = "Get ready..."
        isCorrectForm = true
        trackedArm = preferredArm
    }
}
