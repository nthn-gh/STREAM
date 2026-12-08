package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlin.math.abs
import kotlin.math.sqrt

class RepCounter(
    private val exerciseType: ExerciseType = ExerciseType.ELBOW_FLEXION,
    private val preferredArm: ArmSide? = null,
    private val romMinDegrees: Double? = null
) {

    private var isInUpPosition = false
    private var repCount = 0
    private var lastCompletedRepMs: Long? = null
    private var feedback = "Get ready..."
    private var isCorrectForm = true
    private var trackedArm: ArmSide? = preferredArm

    private var baseline: Baseline? = null
    private var thresholds: Thresholds? = null
    private var runningPeakExcursion = 0f
    private var debugGate = Gate.NONE
    private var debugAdvisory: List<String> = emptyList()
    private var debugZone: String? = null
    private var repJustCompleted = false
    private var completedRepPeakExcursion = 0f
    private var pendingPeakRuleForm: Boolean? = null
    private var completedRepRuleForm: Boolean? = null

    enum class ExerciseType {
        ELBOW_FLEXION,
        SHOULDER_FLEXION,
        /** Wrist bend: the angle elbow-wrist-index fingertip (not pronation/supination). */
        WRIST_BEND
    }

    enum class ArmSide {
        LEFT, RIGHT
    }

    /**
     * The patient's own starting pose, captured by [BaselineCalibrator]. Reps are counted
     * relative to [angle] instead of fixed absolute degrees.
     */
    data class Baseline(
        val angle: Float,
        val elbowAngle: Float,
        val elbowHipOffset: Float,
        val torsoLength: Float,
        val side: ArmSide
    )

    data class BaselineRejection(val message: String)

    data class Thresholds(val peakDelta: Float, val resetDelta: Float)

    sealed interface ThresholdResult {
        data class Ok(val thresholds: Thresholds) : ThresholdResult
        data class Rejected(val message: String) : ThresholdResult
    }

    sealed interface CalibrationObservation {
        data class Valid(val sample: BaselineCalibrator.Sample) : CalibrationObservation
        data class Invalid(val reason: BaselineCalibrator.FailureReason) : CalibrationObservation
    }

    data class RepResult(
        val repCount: Int,
        val angle: Float,
        val feedback: String,
        val isCorrectForm: Boolean,
        val trackedArm: ArmSide? = null,
        val handDetected: Boolean = false,
        val trackedHandIndex: Int? = null,
        val extendedFingerCount: Int = 0,
        /** Degrees moved from the baseline (or the legacy reference when uncalibrated). */
        val excursion: Float = 0f,
        val repCompleted: Boolean = false,
        /** Largest excursion reached during the rep that just completed; 0 otherwise. */
        val completedRepPeakExcursion: Float = 0f,
        /** Existing peak rule verdict for this completed rep; null means no credible rule was observed. */
        val completedRepRuleForm: Boolean? = null,
        val isCalibrated: Boolean = false,
        /**
         * Debug telemetry only (nothing reads these to decide anything): the zone this frame fell in
         * (PEAK, RESET, MID) and the first gate that stopped the frame (see [Gate]); null/NONE when no gate
         * applied.
         */
        val zone: String? = null,
        val gate: String = Gate.NONE,
        /**
         * Debug telemetry only: gates that were evaluated this frame but did not block it ([Gate.HAND_MISSING_ADVISORY],
         * [Gate.FINGERS_ADVISORY]; elbow exercises only). The frame counted regardless.
         */
        val advisoryGates: List<String> = emptyList()
    )

    /** Names of the gates, for the debug telemetry line. */
    object Gate {
        const val NONE = "PASS"
        const val NO_ARM = "NO_ARM"
        const val NO_ANGLE = "NO_ANGLE"
        const val HAND_MISSING = "HAND_MISSING"
        const val FINGERS = "FINGERS"
        const val ELBOW_FAR = "ELBOW_FAR"
        const val ARM_BENT = "ARM_BENT"

        /** Elbow exercises: no hand found / fewer than 3 fingers extended. Evaluated and reported, never blocking. */
        const val HAND_MISSING_ADVISORY = "HAND_MISSING_ADV"
        const val FINGERS_ADVISORY = "FINGERS_ADV"

        fun isAdvisory(name: String): Boolean = name == HAND_MISSING_ADVISORY || name == FINGERS_ADVISORY
    }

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

    private enum class Zone { PEAK, RESET, MID }

    val activeArm: ArmSide? get() = trackedArm

    /** The calibrated start angle, or null; read only by the debug telemetry. */
    val baselineAngle: Float? get() = baseline?.angle
    val isCalibrated: Boolean get() = baseline != null

    /**
     * Validates [newBaseline] against this exercise and, if usable, installs it. Returns null
     * on success or the reason it was rejected (in which case the previous state is kept).
     */
    fun setBaseline(newBaseline: Baseline): BaselineRejection? {
        if (exerciseType == ExerciseType.SHOULDER_FLEXION) {
            if (newBaseline.angle > SHOULDER_MAX_START_ANGLE) {
                return BaselineRejection("Lower your arm to your side first")
            }
            if (newBaseline.elbowAngle < SHOULDER_MIN_ELBOW_ANGLE) {
                return BaselineRejection("Keep your arm straight")
            }
        }

        return when (val result = computeThresholds(exerciseType, newBaseline.angle, romMinDegrees)) {
            is ThresholdResult.Rejected -> BaselineRejection(result.message)
            is ThresholdResult.Ok -> {
                baseline = newBaseline
                thresholds = result.thresholds
                isInUpPosition = false
                runningPeakExcursion = 0f
                null
            }
        }
    }

    fun clearBaseline() {
        baseline = null
        thresholds = null
    }

    /** Peak/reset distances (degrees from baseline) currently in force, or null if uncalibrated. */
    fun currentThresholds(): Thresholds? = thresholds

    /**
     * Reads one frame for calibration: either a sample of the starting pose or the reason the
     * frame can't be used (arm landmarks not visible, hand missing where the exercise needs it).
     */
    fun observeForCalibration(
        poseLandmarks: List<NormalizedLandmark>,
        handLandmarkerResult: HandLandmarkerResult?,
        timestampMs: Long
    ): CalibrationObservation {
        val arm = selectTrackedArm(
            extractArmPose(poseLandmarks, ArmSide.LEFT),
            extractArmPose(poseLandmarks, ArmSide.RIGHT)
        ) ?: return CalibrationObservation.Invalid(BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE)

        val required = when (exerciseType) {
            ExerciseType.WRIST_BEND -> listOf(arm.elbow, arm.wrist)
            else -> listOf(arm.shoulder, arm.elbow, arm.wrist, arm.hip)
        }
        val notVisible = required.filter { it.visibility().orElse(0f) < MIN_LANDMARK_VISIBILITY }
        if (notVisible.isNotEmpty()) {
            // Same invalid frame as before; only the label says what to tell the patient: the hip alone
            // (head to hips must be in the picture) or the arm.
            val onlyTheHip = notVisible.size == 1 && notVisible[0] === arm.hip
            return CalibrationObservation.Invalid(
                if (onlyTheHip) BaselineCalibrator.FailureReason.HIP_NOT_VISIBLE
                else BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE
            )
        }

        val hand = selectTrackedHand(handLandmarkerResult, arm)
        if (exerciseType == ExerciseType.WRIST_BEND && hand == null) {
            return CalibrationObservation.Invalid(BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE)
        }

        val angle = calculateExerciseAngle(arm, hand)
        if (angle == null || angle <= 0f) {
            return CalibrationObservation.Invalid(BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE)
        }

        return CalibrationObservation.Valid(
            BaselineCalibrator.Sample(
                timestampMs = timestampMs,
                angle = angle,
                elbowAngle = calculateAngle(arm.shoulder, arm.elbow, arm.wrist),
                elbowHipOffset = abs(arm.elbow.x() - arm.hip.x()),
                torsoLength = distance(arm.shoulder, arm.hip)
            )
        )
    }

    /** [timestampMs] is the monotonic timestamp of this pose frame. */
    fun processLandmarks(
        poseLandmarks: List<NormalizedLandmark>,
        handLandmarkerResult: HandLandmarkerResult? = null,
        timestampMs: Long
    ): RepResult {
        repJustCompleted = false
        completedRepPeakExcursion = 0f
        completedRepRuleForm = null

        val leftArm = extractArmPose(poseLandmarks, ArmSide.LEFT)
        val rightArm = extractArmPose(poseLandmarks, ArmSide.RIGHT)
        val armPose = selectTrackedArm(leftArm, rightArm)

        // Elbow exercises no longer lean on the hand gates to drop frames where tracking is lost, so the arm
        // counts as found only when its three measured landmarks are visible (same bar as calibration).
        // The hip is deliberately not part of this.
        if (armPose == null || (exerciseType == ExerciseType.ELBOW_FLEXION && !measuredArmVisible(armPose))) {
            return RepResult(
                repCount = repCount,
                angle = 0f,
                feedback = preferredArm?.let { "Move your ${it.label()} arm into frame" }
                    ?: "Move your full arm into frame",
                isCorrectForm = false,
                trackedArm = preferredArm,
                isCalibrated = isCalibrated,
                gate = Gate.NO_ARM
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
                extendedFingerCount = trackedHand?.fingerExtendedCount ?: 0,
                isCalibrated = isCalibrated,
                gate = Gate.NO_ANGLE
            )
        }

        val excursion = abs(angle - referenceAngle())
        debugGate = Gate.NONE
        debugAdvisory = emptyList()
        debugZone = null
        countRep(angle, excursion, armPose, trackedHand, timestampMs)

        return RepResult(
            repCount = repCount,
            angle = angle,
            feedback = feedback,
            isCorrectForm = isCorrectForm,
            trackedArm = armPose.side,
            handDetected = trackedHand != null,
            trackedHandIndex = trackedHand?.index,
            extendedFingerCount = trackedHand?.fingerExtendedCount ?: 0,
            excursion = excursion,
            repCompleted = repJustCompleted,
            completedRepPeakExcursion = completedRepPeakExcursion,
            completedRepRuleForm = completedRepRuleForm,
            isCalibrated = isCalibrated,
            zone = debugZone,
            gate = debugGate,
            advisoryGates = debugAdvisory
        )
    }

    private fun measuredArmVisible(armPose: ArmPose): Boolean =
        listOf(armPose.shoulder, armPose.elbow, armPose.wrist).all { it.visibility().orElse(0f) >= MIN_LANDMARK_VISIBILITY }

    private fun referenceAngle(): Float = baseline?.angle ?: LEGACY_REFERENCE_ANGLE.getValue(exerciseType)

    private fun zoneOf(angle: Float, excursion: Float): Zone {
        thresholds?.let { t ->
            return when {
                excursion >= t.peakDelta -> Zone.PEAK
                excursion <= t.resetDelta -> Zone.RESET
                else -> Zone.MID
            }
        }
        // Uncalibrated fallback: the original fixed absolute thresholds.
        return when (exerciseType) {
            ExerciseType.ELBOW_FLEXION -> when {
                angle > 160f -> Zone.RESET
                angle < 55f -> Zone.PEAK
                else -> Zone.MID
            }
            ExerciseType.SHOULDER_FLEXION -> when {
                angle < 30f -> Zone.RESET
                angle > 80f -> Zone.PEAK
                else -> Zone.MID
            }
            ExerciseType.WRIST_BEND -> when {
                angle > 150f -> Zone.RESET
                angle < 60f -> Zone.PEAK
                else -> Zone.MID
            }
        }
    }

    private fun tryCompleteRep(timestampMs: Long): Boolean {
        val last = lastCompletedRepMs
        if (last != null && timestampMs - last < MIN_REP_INTERVAL_MS) return false

        lastCompletedRepMs = timestampMs
        repCount++
        repJustCompleted = true
        completedRepPeakExcursion = runningPeakExcursion
        return true
    }

    private fun countRep(angle: Float, excursion: Float, armPose: ArmPose, handPose: HandPose?, timestampMs: Long) {
        when (exerciseType) {
            ExerciseType.ELBOW_FLEXION -> countElbowFlexion(angle, excursion, armPose, handPose, timestampMs)
            ExerciseType.SHOULDER_FLEXION -> countShoulderFlexion(angle, excursion, armPose, handPose, timestampMs)
            ExerciseType.WRIST_BEND -> countWristBend(angle, excursion, armPose, handPose, timestampMs)
        }
    }

    private fun countElbowFlexion(angle: Float, excursion: Float, armPose: ArmPose, handPose: HandPose?, timestampMs: Long) {
        val armLabel = armPose.side.label()
        val elbowOffsetLimit = baseline?.let { it.elbowHipOffset + ELBOW_OFFSET_TORSO_FRACTION * it.torsoLength }
            ?: LEGACY_ELBOW_OFFSET_LIMIT
        val elbowCloseToBody = abs(armPose.elbow.x() - armPose.hip.x()) < elbowOffsetLimit
        val wristAboveElbow = armPose.wrist.y() < armPose.elbow.y()
        val openHand = handPose != null && handPose.fingerExtendedCount >= 3
        // The elbow angle is shoulder-elbow-wrist from the pose model, so the hand does not protect the
        // measurement: these two are evaluated for the telemetry but never block a frame.
        debugAdvisory = when {
            handPose == null -> listOf(Gate.HAND_MISSING_ADVISORY)
            !openHand -> listOf(Gate.FINGERS_ADVISORY)
            else -> emptyList()
        }
        // "Wrist above elbow" only describes the flexed (curled) side of the movement.
        val flexedSide = baseline?.let { angle < it.angle } ?: true

        when {
            !elbowCloseToBody -> {
                isCorrectForm = false
                debugGate = Gate.ELBOW_FAR
                feedback = "Keep your $armLabel elbow close to your side"
            }
            else -> applyZone(
                zone = zoneOf(angle, excursion),
                excursion = excursion,
                timestampMs = timestampMs,
                repFeedback = "Rep ${repCount + 1}! Great $armLabel arm control",
                startFeedback = "Start moving your $armLabel arm",
                peakFeedback = "Nice. Return your $armLabel arm slowly",
                peakForm = if (flexedSide) wristAboveElbow else true,
                ruleFormObserved = flexedSide,
                weakPeakFeedback = "Lift your $armLabel hand a little higher"
            )
        }
    }

    private fun countShoulderFlexion(angle: Float, excursion: Float, armPose: ArmPose, handPose: HandPose?, timestampMs: Long) {
        val armLabel = armPose.side.label()
        val elbowAngle = calculateAngle(armPose.shoulder, armPose.elbow, armPose.wrist)
        val elbowFloor = baseline?.let { it.elbowAngle - ELBOW_STRAIGHT_TOLERANCE } ?: LEGACY_ELBOW_STRAIGHT_ANGLE
        val elbowStraight = elbowAngle > elbowFloor
        val openHand = handPose != null && handPose.fingerExtendedCount >= 4

        when {
            handPose == null -> {
                isCorrectForm = false
                debugGate = Gate.HAND_MISSING
                feedback = "Keep your $armLabel hand visible while lifting"
            }
            !openHand -> {
                isCorrectForm = false
                debugGate = Gate.FINGERS
                feedback = "Extend your fingers on the $armLabel hand"
            }
            !elbowStraight -> {
                isCorrectForm = false
                debugGate = Gate.ARM_BENT
                feedback = "Keep your $armLabel arm straighter"
            }
            else -> applyZone(
                zone = zoneOf(angle, excursion),
                excursion = excursion,
                timestampMs = timestampMs,
                repFeedback = "Rep ${repCount + 1}! Nice $armLabel shoulder raise",
                startFeedback = "Start raising your $armLabel arm",
                peakFeedback = "Good height. Lower your $armLabel arm with control",
                peakForm = true,
                ruleFormObserved = true,
                weakPeakFeedback = null
            )
        }
    }

    private fun countWristBend(angle: Float, excursion: Float, armPose: ArmPose, handPose: HandPose?, timestampMs: Long) {
        val armLabel = armPose.side.label()
        val openHand = handPose != null && handPose.fingerExtendedCount >= 4

        when {
            handPose == null -> {
                isCorrectForm = false
                debugGate = Gate.HAND_MISSING
                feedback = "Show your $armLabel hand for wrist tracking"
            }
            !openHand -> {
                isCorrectForm = false
                debugGate = Gate.FINGERS
                feedback = "Spread your $armLabel fingers while you bend your wrist"
            }
            else -> applyZone(
                zone = zoneOf(angle, excursion),
                excursion = excursion,
                timestampMs = timestampMs,
                repFeedback = "Rep ${repCount + 1}! Good $armLabel wrist control",
                startFeedback = "Bend your $armLabel wrist through the full range",
                peakFeedback = "Nice bend. Bring your $armLabel wrist back slowly",
                peakForm = true,
                ruleFormObserved = false,
                weakPeakFeedback = null
            )
        }
    }

    /** Shared hysteresis state machine: count on returning to the reset zone after a peak. */
    private fun applyZone(
        zone: Zone,
        excursion: Float,
        timestampMs: Long,
        repFeedback: String,
        startFeedback: String,
        peakFeedback: String,
        peakForm: Boolean,
        ruleFormObserved: Boolean,
        weakPeakFeedback: String?
    ) {
        debugZone = zone.name
        when (zone) {
            Zone.RESET -> {
                val counted = isInUpPosition && tryCompleteRep(timestampMs)
                feedback = if (counted) repFeedback else startFeedback
                if (counted) completedRepRuleForm = pendingPeakRuleForm
                pendingPeakRuleForm = null
                isInUpPosition = false
                isCorrectForm = true
                runningPeakExcursion = 0f
            }
            Zone.PEAK -> {
                runningPeakExcursion = maxOf(runningPeakExcursion, excursion)
                isInUpPosition = true
                val observedForm = if (ruleFormObserved) peakForm else null
                pendingPeakRuleForm = when {
                    observedForm == false || pendingPeakRuleForm == false -> false
                    observedForm == true -> true
                    else -> pendingPeakRuleForm
                }
                isCorrectForm = peakForm
                feedback = if (peakForm || weakPeakFeedback == null) peakFeedback else weakPeakFeedback
            }
            Zone.MID -> {
                runningPeakExcursion = maxOf(runningPeakExcursion, excursion)
                isCorrectForm = true
                feedback = if (isInUpPosition) "Control the return" else "Keep going"
            }
        }
    }

    private fun calculateExerciseAngle(armPose: ArmPose, handPose: HandPose?): Float? {
        return when (exerciseType) {
            ExerciseType.ELBOW_FLEXION -> calculateAngle(armPose.shoulder, armPose.elbow, armPose.wrist)
            ExerciseType.SHOULDER_FLEXION -> calculateAngle(armPose.hip, armPose.shoulder, armPose.elbow)
            ExerciseType.WRIST_BEND -> {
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

        (preferredArm ?: baseline?.side)?.let { forcedSide ->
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

    internal fun countExtendedFingers(landmarks: List<NormalizedLandmark>): Int {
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
        return JointAngleCalculator.calculateAngle(a, b, c).toFloat()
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
        lastCompletedRepMs = null
        isInUpPosition = false
        runningPeakExcursion = 0f
        repJustCompleted = false
        completedRepPeakExcursion = 0f
        pendingPeakRuleForm = null
        completedRepRuleForm = null
        feedback = "Get ready..."
        isCorrectForm = true
        trackedArm = preferredArm
    }

    companion object {
        internal const val MIN_LANDMARK_VISIBILITY = 0.5f
        // Use frame time so the duplicate guard behaves the same at different inference rates.
        private const val MIN_REP_INTERVAL_MS = 250L
        private const val LEGACY_ELBOW_OFFSET_LIMIT = 0.18f
        private const val LEGACY_ELBOW_STRAIGHT_ANGLE = 145f
        private const val ELBOW_OFFSET_TORSO_FRACTION = 0.4f
        private const val ELBOW_STRAIGHT_TOLERANCE = 20f
        private const val SHOULDER_MAX_START_ANGLE = 50f
        private const val SHOULDER_MIN_ELBOW_ANGLE = 130f

        private const val PEAK_FRACTION = 0.85f
        private const val MIN_PEAK_DELTA = 25f
        private const val RESET_FRACTION = 0.15f
        private const val MIN_RESET_DELTA = 10f
        private const val MIN_HYSTERESIS_GAP = 10f

        /** Default target excursion (degrees) when the therapist set no rom_min_degrees. */
        val DEFAULT_TARGET_EXCURSION = mapOf(
            ExerciseType.ELBOW_FLEXION to 110f,
            ExerciseType.SHOULDER_FLEXION to 70f,
            ExerciseType.WRIST_BEND to 90f
        )

        /** Typical start angles the old fixed thresholds assumed; used only in the uncalibrated fallback. */
        private val LEGACY_REFERENCE_ANGLE = mapOf(
            ExerciseType.ELBOW_FLEXION to 170f,
            ExerciseType.SHOULDER_FLEXION to 10f,
            ExerciseType.WRIST_BEND to 165f
        )

        /**
         * Baseline-relative peak/reset distances. D is the therapist's rom_min_degrees if set,
         * else the per-type default. Peak = max(0.85 D, 25 deg); reset = max(10 deg, 0.15 D).
         *
         * The peak must be physically reachable from the baseline: a joint angle can only move
         * max(B - 15, 180 - B) - 10 degrees. If the therapist's own ROM target can't fit, the
         * baseline is rejected; if only the generic default can't fit, the peak is clamped to what
         * is reachable instead of rejecting a patient over a number nobody set for them.
         */
        fun computeThresholds(
            type: ExerciseType,
            baselineAngle: Float,
            romMinDegrees: Double?
        ): ThresholdResult {
            val therapistTarget = romMinDegrees?.takeIf { it > 0.0 }?.toFloat()
            val target = therapistTarget ?: DEFAULT_TARGET_EXCURSION.getValue(type)
            val reset = maxOf(MIN_RESET_DELTA, RESET_FRACTION * target)
            var peak = maxOf(PEAK_FRACTION * target, MIN_PEAK_DELTA)

            val rejection = ThresholdResult.Rejected(
                if (type == ExerciseType.SHOULDER_FLEXION) "Lower your arm first"
                else "Straighten your arm first"
            )

            val reachable = maxOf(baselineAngle - 15f, 180f - baselineAngle) - 10f
            if (peak > reachable) {
                if (therapistTarget != null) return rejection
                peak = reachable
            }
            if (peak - reset < MIN_HYSTERESIS_GAP) return rejection
            return ThresholdResult.Ok(Thresholds(peakDelta = peak, resetDelta = reset))
        }
    }
}
