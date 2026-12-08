package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.handlandmarker.TestHandResults
import java.util.Optional
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepCounterTest {

    private fun lm(x: Float, y: Float, visibility: Float = 1f): NormalizedLandmark =
        NormalizedLandmark.create(x, y, 0f, Optional.of(visibility), Optional.of(visibility))

    private fun rad(deg: Float) = Math.toRadians(deg.toDouble())

    internal data class Frame(
        val pose: List<NormalizedLandmark>,
        val hand: HandLandmarkerResult
    )

    /** Hand with all five fingers straight, wrist at ([wx],[wy]); optional override for the index tip. */
    private fun hand(wx: Float, wy: Float, indexTip: Pair<Float, Float>? = null): HandLandmarkerResult {
        val points = List(21) { i ->
            if (i == 8 && indexTip != null) indexTip else wx to (wy - 0.01f * i)
        }
        return TestHandResults.fromPoints(points)
    }

    private fun pose(
        shoulder: Pair<Float, Float>,
        elbow: Pair<Float, Float>,
        wrist: Pair<Float, Float>,
        hip: Pair<Float, Float>,
        visibility: Float = 1f
    ): List<NormalizedLandmark> {
        val list = MutableList(33) { lm(0f, 0f, visibility) }
        list[11] = lm(shoulder.first, shoulder.second, visibility)
        list[13] = lm(elbow.first, elbow.second, visibility)
        list[15] = lm(wrist.first, wrist.second, visibility)
        list[23] = lm(hip.first, hip.second, visibility)
        return list
    }

    /** Shoulder-elbow-wrist angle == [degrees]; elbow beside the hip. */
    internal fun elbowFrame(degrees: Float, visibility: Float = 1f): Frame {
        val shoulder = 0.5f to 0.3f
        val elbow = 0.5f to 0.5f
        val hip = 0.5f to 0.7f
        val wrist = (elbow.first + 0.2f * sin(rad(degrees)).toFloat()) to
            (elbow.second - 0.2f * cos(rad(degrees)).toFloat())
        return Frame(pose(shoulder, elbow, wrist, hip, visibility), hand(wrist.first, wrist.second))
    }

    /** Hip-shoulder-elbow angle == [degrees]; arm straight (elbow angle [elbowDegrees] 180). */
    private fun shoulderFrame(degrees: Float, bentElbowDegrees: Float = 180f): Frame {
        val shoulder = 0.5f to 0.3f
        val hip = 0.5f to 0.7f
        val dx = sin(rad(degrees)).toFloat()
        val dy = cos(rad(degrees)).toFloat()
        val elbow = (shoulder.first + 0.2f * dx) to (shoulder.second + 0.2f * dy)
        val wrist = if (bentElbowDegrees >= 180f) {
            (elbow.first + 0.2f * dx) to (elbow.second + 0.2f * dy)
        } else {
            // Rotate the forearm so shoulder-elbow-wrist == bentElbowDegrees.
            val back = rad(180f - bentElbowDegrees)
            val fx = dx * cos(back).toFloat() - dy * sin(back).toFloat()
            val fy = dx * sin(back).toFloat() + dy * cos(back).toFloat()
            (elbow.first + 0.2f * fx) to (elbow.second + 0.2f * fy)
        }
        return Frame(pose(shoulder, elbow, wrist, hip), hand(wrist.first, wrist.second))
    }

    /** Elbow-wrist-indexTip angle == [degrees]. */
    private fun wristFrame(degrees: Float): Frame {
        val elbow = 0.5f to 0.4f
        val wrist = 0.5f to 0.6f
        val tip = (wrist.first + 0.1f * sin(rad(degrees)).toFloat()) to
            (wrist.second - 0.1f * cos(rad(degrees)).toFloat())
        return Frame(
            pose(0.5f to 0.2f, elbow, wrist, 0.5f to 0.8f),
            hand(wrist.first, wrist.second, indexTip = tip)
        )
    }

    private var frameIndex = 0L

    private fun RepCounter.feed(frame: Frame) = processLandmarks(frame.pose, frame.hand, frameIndex++ * 33L)

    /** Holds [from] briefly, sweeps to [to], holds, and sweeps back. Returns the final rep count. */
    private fun RepCounter.cycle(frameAt: (Float) -> Frame, from: Float, to: Float): RepCounter.RepResult {
        var last = feed(frameAt(from))
        repeat(3) { last = feed(frameAt(from)) }
        val steps = 12
        for (i in 1..steps) last = feed(frameAt(from + (to - from) * i / steps))
        repeat(3) { last = feed(frameAt(to)) }
        for (i in steps - 1 downTo 0) last = feed(frameAt(from + (to - from) * i / steps))
        repeat(2) { last = feed(frameAt(from)) }
        return last
    }

    private fun baseline(angle: Float, elbowAngle: Float = 175f, side: RepCounter.ArmSide = RepCounter.ArmSide.LEFT) =
        RepCounter.Baseline(
            angle = angle,
            elbowAngle = elbowAngle,
            elbowHipOffset = 0f,
            torsoLength = 0.4f,
            side = side
        )

    // ---- thresholds ---------------------------------------------------------------------

    @Test
    fun `default thresholds for a straight elbow baseline`() {
        val result = RepCounter.computeThresholds(RepCounter.ExerciseType.ELBOW_FLEXION, 170f, null)
        val ok = result as RepCounter.ThresholdResult.Ok
        assertEquals(93.5f, ok.thresholds.peakDelta, 0.01f)
        assertEquals(16.5f, ok.thresholds.resetDelta, 0.01f)
    }

    @Test
    fun `therapist rom_min drives the target excursion`() {
        val result = RepCounter.computeThresholds(RepCounter.ExerciseType.ELBOW_FLEXION, 170f, 60.0)
        val ok = result as RepCounter.ThresholdResult.Ok
        assertEquals(51f, ok.thresholds.peakDelta, 0.01f)
        assertEquals(10f, ok.thresholds.resetDelta, 0.01f)
    }

    @Test
    fun `peak never drops below the 25 degree noise floor`() {
        val result = RepCounter.computeThresholds(RepCounter.ExerciseType.SHOULDER_FLEXION, 10f, 15.0)
        val ok = result as RepCounter.ThresholdResult.Ok
        assertEquals(25f, ok.thresholds.peakDelta, 0.01f)
        assertEquals(10f, ok.thresholds.resetDelta, 0.01f)
    }

    @Test
    fun `default target is clamped when the start pose cannot reach it`() {
        // Elbow Extension style start: 90 degrees bent. Reachable = max(75, 90) - 10 = 80.
        val result = RepCounter.computeThresholds(RepCounter.ExerciseType.ELBOW_FLEXION, 90f, null)
        val ok = result as RepCounter.ThresholdResult.Ok
        assertEquals(80f, ok.thresholds.peakDelta, 0.01f)
    }

    @Test
    fun `therapist target that cannot be reached from the baseline is rejected`() {
        val result = RepCounter.computeThresholds(RepCounter.ExerciseType.ELBOW_FLEXION, 90f, 140.0)
        assertTrue(result is RepCounter.ThresholdResult.Rejected)
        assertEquals(
            "Straighten your arm first",
            (result as RepCounter.ThresholdResult.Rejected).message
        )
    }

    @Test
    fun `shoulder baseline with the arm already raised is rejected`() {
        val counter = RepCounter(RepCounter.ExerciseType.SHOULDER_FLEXION, RepCounter.ArmSide.LEFT)
        val rejection = counter.setBaseline(baseline(angle = 60f))
        assertNotNull(rejection)
        assertEquals("Lower your arm to your side first", rejection!!.message)
        assertFalse(counter.isCalibrated)
    }

    @Test
    fun `shoulder baseline with a bent elbow is rejected`() {
        val counter = RepCounter(RepCounter.ExerciseType.SHOULDER_FLEXION, RepCounter.ArmSide.LEFT)
        val rejection = counter.setBaseline(baseline(angle = 10f, elbowAngle = 120f))
        assertEquals("Keep your arm straight", rejection?.message)
    }

    // ---- rep counting -------------------------------------------------------------------

    @Test
    fun `calibrated elbow flexion counts a curl and reports its peak excursion`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)
        assertNull(counter.setBaseline(baseline(170f)))

        var completed: RepCounter.RepResult? = null
        var last = counter.feed(elbowFrame(170f))
        repeat(3) { last = counter.feed(elbowFrame(170f)) }
        for (i in 1..12) {
            last = counter.feed(elbowFrame(170f - 130f * i / 12))
            if (last.repCompleted) completed = last
        }
        repeat(3) { last = counter.feed(elbowFrame(40f)) }
        for (i in 11 downTo 0) {
            last = counter.feed(elbowFrame(170f - 130f * i / 12))
            if (last.repCompleted) completed = last
        }

        assertEquals(1, last.repCount)
        assertNotNull(completed)
        assertEquals(130f, completed!!.completedRepPeakExcursion, 1f)
        assertEquals(true, completed.completedRepRuleForm)
    }

    @Test
    fun `calibrated Elbow Extension starting bent counts a rep in its real direction`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)
        assertNull(counter.setBaseline(baseline(90f)))

        val last = counter.cycle(::elbowFrame, from = 90f, to = 175f)

        assertEquals(1, last.repCount)
    }

    @Test
    fun `uncalibrated fallback keeps the legacy fixed thresholds`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)

        // Legacy curl direction still counts.
        assertEquals(1, counter.cycle(::elbowFrame, from = 175f, to = 40f).repCount)

        // The extension-style motion never sets the peak flag under the old thresholds.
        val extension = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)
        assertEquals(0, extension.cycle(::elbowFrame, from = 90f, to = 175f).repCount)
    }

    @Test
    fun `a peak and reset 101 ms after a counted rep do not count again`() {
        for (calibrated in listOf(false, true)) {
            val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)
            if (calibrated) assertNull(counter.setBaseline(baseline(170f)))

            fun feedAt(timestampMs: Long, angle: Float): RepCounter.RepResult {
                val frame = elbowFrame(angle)
                return counter.processLandmarks(frame.pose, frame.hand, timestampMs)
            }

            feedAt(1_000L, 175f)
            feedAt(2_200L, 40f)
            val firstRep = feedAt(3_000L, 175f)
            assertTrue(firstRep.repCompleted)
            assertEquals(1, firstRep.repCount)

            assertEquals("PEAK", feedAt(3_048L, 40f).zone)
            val duplicate = feedAt(3_101L, 175f)
            assertEquals("RESET", duplicate.zone)
            assertFalse(duplicate.repCompleted)
            assertNull(duplicate.completedRepRuleForm)
            assertEquals(1, duplicate.repCount)
            assertEquals(0f, duplicate.completedRepPeakExcursion, 0f)
            assertEquals(1, feedAt(3_250L, 175f).repCount)

            feedAt(3_900L, 40f)
            val nextRep = feedAt(4_500L, 175f)
            assertTrue(nextRep.repCompleted)
            assertEquals(2, nextRep.repCount)
        }
    }

    @Test
    fun `uncalibrated fallback still reports a scoreable rep excursion`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)
        var completed: RepCounter.RepResult? = null

        for (angle in listOf(175f, 175f, 120f, 60f, 40f, 40f, 90f, 150f, 175f, 175f)) {
            val result = counter.feed(elbowFrame(angle))
            if (result.repCompleted) completed = result
        }

        assertNotNull(completed)
        assertFalse(completed!!.isCalibrated)
        // Excursion is measured from the legacy 170 degree reference: |40 - 170| = 130.
        assertEquals(130f, completed.completedRepPeakExcursion, 1f)
        assertEquals(true, completed.completedRepRuleForm)
    }

    @Test
    fun `small movement below the peak does not count`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)
        assertNull(counter.setBaseline(baseline(170f)))

        // 40 degrees of travel is well short of the 93.5 degree peak.
        assertEquals(0, counter.cycle(::elbowFrame, from = 170f, to = 130f).repCount)
    }

    @Test
    fun `calibrated shoulder flexion counts a raise relative to the baseline`() {
        val counter = RepCounter(RepCounter.ExerciseType.SHOULDER_FLEXION, RepCounter.ArmSide.LEFT)
        assertNull(counter.setBaseline(baseline(angle = 15f)))

        assertEquals(1, counter.cycle(::shoulderFrame, from = 15f, to = 90f).repCount)
    }

    @Test
    fun `completed elbow rep retains a failed peak rule after reset`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)
        assertNull(counter.setBaseline(baseline(170f)))
        val start = elbowFrame(170f)
        counter.processLandmarks(start.pose, start.hand, 0L)

        val elbow = 0.5f to 0.5f
        val wrist = (elbow.first + 0.2f * sin(rad(40f)).toFloat()) to
            (elbow.second + 0.2f * cos(rad(40f)).toFloat())
        val weakPeak = Frame(
            pose(0.5f to 0.7f, elbow, wrist, 0.5f to 0.9f),
            hand(wrist.first, wrist.second)
        )
        val peak = counter.processLandmarks(weakPeak.pose, weakPeak.hand, 1_000L)
        assertEquals("PEAK", peak.zone)
        assertFalse(peak.isCorrectForm)

        val completed = counter.processLandmarks(start.pose, start.hand, 2_000L)
        assertTrue(completed.repCompleted)
        assertEquals(false, completed.completedRepRuleForm)
        assertTrue("reset-frame form is not evidence of peak form", completed.isCorrectForm)
    }

    @Test
    fun `calibrated shoulder flexion rejects a bent-elbow raise`() {
        val counter = RepCounter(RepCounter.ExerciseType.SHOULDER_FLEXION, RepCounter.ArmSide.LEFT)
        assertNull(counter.setBaseline(baseline(angle = 15f, elbowAngle = 178f)))

        val bent = { degrees: Float -> shoulderFrame(degrees, bentElbowDegrees = 120f) }
        assertEquals(0, counter.cycle(bent, from = 15f, to = 90f).repCount)
    }

    @Test
    fun `calibrated wrist bend counts a full bend relative to the baseline`() {
        val counter = RepCounter(RepCounter.ExerciseType.WRIST_BEND, RepCounter.ArmSide.LEFT)
        assertNull(counter.setBaseline(baseline(angle = 165f)))

        var completed: RepCounter.RepResult? = null
        for (angle in listOf(165f, 165f, 100f, 50f, 50f, 100f, 165f)) {
            val result = counter.feed(wristFrame(angle))
            if (result.repCompleted) completed = result
        }
        assertEquals(1, completed?.repCount)
        assertNull("wrist tracking gates do not judge bend form", completed?.completedRepRuleForm)
    }

    @Test
    fun `therapist ROM raises the required excursion for counting`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT, romMinDegrees = 120.0)
        assertNull(counter.setBaseline(baseline(175f)))

        // Peak needs 102 degrees of travel; 80 degrees is not enough...
        assertEquals(0, counter.cycle(::elbowFrame, from = 175f, to = 95f).repCount)
        // ...but 110 degrees is.
        assertEquals(1, counter.cycle(::elbowFrame, from = 175f, to = 65f).repCount)
    }

    // ---- calibration observation --------------------------------------------------------

    @Test
    fun `calibration sample requires visible arm landmarks`() {
        val counter = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT)

        val good = elbowFrame(170f)
        assertTrue(counter.observeForCalibration(good.pose, good.hand, 0L) is RepCounter.CalibrationObservation.Valid)

        val faint = elbowFrame(170f, visibility = 0.3f)
        val observation = counter.observeForCalibration(faint.pose, faint.hand, 0L)
        assertEquals(
            RepCounter.CalibrationObservation.Invalid(BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE),
            observation
        )
    }

    @Test
    fun `wrist calibration without a hand reports HAND_NOT_VISIBLE`() {
        val counter = RepCounter(RepCounter.ExerciseType.WRIST_BEND, RepCounter.ArmSide.LEFT)
        val frame = wristFrame(165f)

        val observation = counter.observeForCalibration(frame.pose, null, 0L)

        assertEquals(
            RepCounter.CalibrationObservation.Invalid(BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE),
            observation
        )
    }
}
