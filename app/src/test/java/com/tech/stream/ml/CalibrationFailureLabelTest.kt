package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.TestHandResults
import com.tech.stream.viewmodel.CalibrationMessages
import com.tech.stream.viewmodel.calibrationFailureMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Optional

/**
 * Calibration now tells the patient what actually failed: "Can't see your hips" when the hip was the only
 * landmark below the visibility minimum, "Can't see your arm" when an arm landmark was. This is a label: the
 * frame is invalid in exactly the same cases as before (the calibrator counts both reasons the same), which
 * these tests pin next to the label.
 */
class CalibrationFailureLabelTest {

    private fun lm(x: Float, y: Float, visibility: Float) =
        NormalizedLandmark.create(x, y, 0f, Optional.of(visibility), Optional.of(visibility))

    /** Left arm hanging, hip below; each landmark with its own visibility. */
    private fun frame(shoulder: Float = 1f, elbow: Float = 1f, wrist: Float = 1f, hip: Float = 1f): List<NormalizedLandmark> {
        val list = MutableList(33) { lm(0f, 0f, 1f) }
        list[11] = lm(0.5f, 0.3f, shoulder)
        list[13] = lm(0.5f, 0.5f, elbow)
        list[15] = lm(0.5f, 0.7f, wrist)
        list[23] = lm(0.5f, 0.9f, hip)
        return list
    }

    private fun observe(pose: List<NormalizedLandmark>, type: RepCounter.ExerciseType = RepCounter.ExerciseType.ELBOW_FLEXION) =
        RepCounter(type, RepCounter.ArmSide.LEFT).observeForCalibration(pose, hand(), 0L)

    /** A hand at the wrist with the index tip off to the side, so the wrist angle (elbow-wrist-index tip) is 90. */
    private fun hand() = TestHandResults.fromPoints(List(21) { i -> if (i == 8) 0.6f to 0.7f else 0.5f to 0.7f })

    private val arm = BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE
    private val hip = BaselineCalibrator.FailureReason.HIP_NOT_VISIBLE

    // ---- the label follows the landmark that failed (the log of 2026-10-14: hip 0.00, the rest 0.96 and up)

    @Test
    fun onlyTheHipBelowTheMinimumIsLabelledAsTheHip() {
        assertEquals(RepCounter.CalibrationObservation.Invalid(hip), observe(frame(hip = 0.0f)))
        assertEquals(RepCounter.CalibrationObservation.Invalid(hip), observe(frame(hip = 0.49f)))
    }

    @Test
    fun anArmLandmarkBelowTheMinimumIsLabelledAsTheArm() {
        assertEquals(RepCounter.CalibrationObservation.Invalid(arm), observe(frame(shoulder = 0.2f)))
        assertEquals(RepCounter.CalibrationObservation.Invalid(arm), observe(frame(elbow = 0.2f)))
        assertEquals(RepCounter.CalibrationObservation.Invalid(arm), observe(frame(wrist = 0.2f)))
    }

    @Test
    fun theHipAndAnArmLandmarkTogetherAreLabelledAsTheArm() {
        assertEquals(RepCounter.CalibrationObservation.Invalid(arm), observe(frame(wrist = 0.1f, hip = 0.0f)))
        assertEquals(RepCounter.CalibrationObservation.Invalid(arm), observe(frame(shoulder = 0.1f, elbow = 0.1f, wrist = 0.1f, hip = 0.0f)))
    }

    // ---- the decision is unchanged: valid exactly when all four are visible, invalid otherwise

    @Test
    fun aFrameIsValidExactlyWhenAllFourLandmarksAreVisible() {
        assertTrue(observe(frame()) is RepCounter.CalibrationObservation.Valid)
        assertTrue(observe(frame(hip = 0.5f)) is RepCounter.CalibrationObservation.Valid)
        val broken = listOf(frame(hip = 0f), frame(shoulder = 0f), frame(elbow = 0f), frame(wrist = 0f), frame(wrist = 0.3f, hip = 0.3f))
        broken.forEach { assertTrue(observe(it) is RepCounter.CalibrationObservation.Invalid) }
    }

    @Test
    fun aWristExerciseStillDoesNotNeedTheHip() {
        // elbow and wrist only; the hip at 0 must not matter (and no label for it)
        val pose = frame(hip = 0f)
        assertTrue(observe(pose, RepCounter.ExerciseType.WRIST_ROTATION) is RepCounter.CalibrationObservation.Valid)
    }

    // ---- the calibrator treats the two labels alike

    private fun timeOut(reasonFor: (Int) -> BaselineCalibrator.FailureReason): Pair<Long, BaselineCalibrator.Status> {
        val calibrator = BaselineCalibrator().apply { begin(0L) }
        var status: BaselineCalibrator.Status = BaselineCalibrator.Status.Collecting
        var t = 0L
        var i = 0
        while (status is BaselineCalibrator.Status.Collecting && t < 20_000L) {
            status = calibrator.onInvalid(t, reasonFor(i++))
            t += 33L
        }
        return t to status
    }

    @Test
    fun theHipLabelTimesOutAtTheSameMomentAsTheArmLabelAndNamesItself() {
        val (armTime, armStatus) = timeOut { arm }
        val (hipTime, hipStatus) = timeOut { hip }
        assertEquals("same timeout moment", armTime, hipTime)
        assertEquals(BaselineCalibrator.Status.TimedOut(arm), armStatus)
        assertEquals(BaselineCalibrator.Status.TimedOut(hip), hipStatus)
    }

    @Test
    fun aMixOfFramesIsStillInvalidAndTheMostFrequentLabelWins() {
        val (_, status) = timeOut { i -> if (i % 3 == 0) arm else hip }
        assertEquals(BaselineCalibrator.Status.TimedOut(hip), status)
    }

    // ---- the sentences

    @Test
    fun eachFailureHasItsOwnSentence() {
        assertEquals("Can't see your hips. Step back so your head to your hips are in the picture.", calibrationFailureMessage(hip))
        assertEquals("Can't see your arm. Keep your whole arm in the picture.", calibrationFailureMessage(arm))
        assertEquals("Hand not visible", calibrationFailureMessage(BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE))
        assertEquals("Hold still", calibrationFailureMessage(BaselineCalibrator.FailureReason.NOT_STABLE))
        assertEquals(CalibrationMessages.HIPS, calibrationFailureMessage(hip))
    }
}
