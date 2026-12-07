package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.handlandmarker.TestHandResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Optional
import kotlin.math.cos
import kotlin.math.sin

/**
 * Elbow exercises: "a hand is detected" and "at least 3 fingers extended" are advisory. The elbow angle is
 * shoulder-elbow-wrist from the pose model, so the arm motion alone counts reps. The arm being found and the
 * elbow being close to the body still block, and shoulder / wrist exercises keep both hand gates.
 */
class RepCounterElbowAdvisoryGatesTest {

    private enum class Hand { OPEN, FIST, NONE }

    private fun lm(x: Float, y: Float) = NormalizedLandmark.create(x, y, 0f, Optional.of(1f), Optional.of(1f))

    private fun rad(deg: Float) = Math.toRadians(deg.toDouble())

    private fun pose(
        shoulder: Pair<Float, Float>, elbow: Pair<Float, Float>, wrist: Pair<Float, Float>, hip: Pair<Float, Float>
    ): List<NormalizedLandmark> {
        val list = MutableList(33) { lm(0f, 0f) }
        list[11] = lm(shoulder.first, shoulder.second)
        list[13] = lm(elbow.first, elbow.second)
        list[15] = lm(wrist.first, wrist.second)
        list[23] = lm(hip.first, hip.second)
        return list
    }

    private fun hand(kind: Hand, wx: Float, wy: Float): HandLandmarkerResult? {
        if (kind == Hand.NONE) return null
        val points = MutableList(21) { i -> wx to (wy - 0.01f * i) }
        // A fist: every fingertip folded back onto its base joint, so no finger counts as extended.
        if (kind == Hand.FIST) listOf(4, 8, 12, 16, 20).forEach { tip -> points[tip] = points[tip - 3] }
        return TestHandResults.fromPoints(points)
    }

    private class Frame(val pose: List<NormalizedLandmark>, val hand: HandLandmarkerResult?)

    /** Shoulder-elbow-wrist angle == [degrees]; the elbow sits at [elbowX] (0.5 is beside the hip). */
    private fun elbowFrame(degrees: Float, kind: Hand, elbowX: Float = 0.5f): Frame {
        val wrist = (elbowX + 0.2f * sin(rad(degrees)).toFloat()) to (0.5f - 0.2f * cos(rad(degrees)).toFloat())
        return Frame(pose(0.5f to 0.3f, elbowX to 0.5f, wrist, 0.5f to 0.7f), hand(kind, wrist.first, wrist.second))
    }

    private fun shoulderFrame(degrees: Float, kind: Hand): Frame {
        val shoulder = 0.5f to 0.3f
        val dx = sin(rad(degrees)).toFloat()
        val dy = cos(rad(degrees)).toFloat()
        val elbow = (shoulder.first + 0.2f * dx) to (shoulder.second + 0.2f * dy)
        val wrist = (elbow.first + 0.2f * dx) to (elbow.second + 0.2f * dy)
        return Frame(pose(shoulder, elbow, wrist, 0.5f to 0.7f), hand(kind, wrist.first, wrist.second))
    }

    private fun wristFrame(degrees: Float, kind: Hand): Frame {
        val wrist = 0.5f to 0.6f
        val tip = (wrist.first + 0.1f * sin(rad(degrees)).toFloat()) to (wrist.second - 0.1f * cos(rad(degrees)).toFloat())
        val points = MutableList(21) { i -> if (i == 8) tip else wrist.first to (wrist.second - 0.01f * i) }
        if (kind == Hand.FIST) listOf(4, 12, 16, 20).forEach { t -> points[t] = points[t - 3] }
        val h = if (kind == Hand.NONE) null else TestHandResults.fromPoints(points)
        return Frame(pose(0.5f to 0.2f, 0.5f to 0.4f, wrist, 0.5f to 0.8f), h)
    }

    private var frameIndex = 0L

    private fun RepCounter.feed(f: Frame) = processLandmarks(f.pose, f.hand, frameIndex++ * 33L)

    /** Hold, sweep to [to], hold, sweep back, hold; every frame uses the same hand. Returns the last result. */
    private fun RepCounter.cycle(frameAt: (Float) -> Frame, from: Float, to: Float): RepCounter.RepResult {
        var last = feed(frameAt(from))
        repeat(3) { last = feed(frameAt(from)) }
        for (i in 1..12) last = feed(frameAt(from + (to - from) * i / 12))
        repeat(3) { last = feed(frameAt(to)) }
        for (i in 11 downTo 0) last = feed(frameAt(from + (to - from) * i / 12))
        repeat(2) { last = feed(frameAt(from)) }
        return last
    }

    private fun baseline(angle: Float) =
        RepCounter.Baseline(angle, 175f, 0f, 0.4f, RepCounter.ArmSide.LEFT)

    private fun elbowCounter(calibrated: Boolean = true) =
        RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT).also {
            if (calibrated) assertNull(it.setBaseline(baseline(170f)))
        }

    // ------------------------------------------------------------------ elbow: the hand does not matter

    @Test
    fun `elbow reps count the same with no hand, a fist, or an open hand`() {
        val counts = Hand.entries.associateWith { kind ->
            elbowCounter().cycle({ elbowFrame(it, kind) }, from = 170f, to = 50f).repCount
        }
        assertEquals(mapOf(Hand.OPEN to 1, Hand.FIST to 1, Hand.NONE to 1), counts)
    }

    @Test
    fun `elbow reps count the same with every hand state when uncalibrated`() {
        val counts = Hand.entries.map { kind ->
            elbowCounter(calibrated = false).cycle({ elbowFrame(it, kind) }, from = 175f, to = 40f).repCount
        }
        assertEquals(listOf(1, 1, 1), counts)
    }

    @Test
    fun `elbow results are identical frame for frame whatever the hand does`() {
        fun run(kind: Hand): List<List<Any?>> {
            val c = elbowCounter()
            val angles = listOf(170f, 170f, 150f, 110f, 60f, 50f, 50f, 90f, 140f, 170f, 170f)
            return angles.map { a ->
                val r = c.feed(elbowFrame(a, kind))
                listOf(r.repCount, r.angle, r.excursion, r.feedback, r.isCorrectForm, r.zone, r.gate, r.repCompleted)
            }
        }
        assertEquals(run(Hand.OPEN), run(Hand.NONE))
        assertEquals(run(Hand.OPEN), run(Hand.FIST))
    }

    @Test
    fun `a missing hand or a fist never sets the form flag to wrong and the coaching is the normal one`() {
        for (kind in listOf(Hand.NONE, Hand.FIST)) {
            val r = elbowCounter().feed(elbowFrame(170f, kind))
            assertTrue("form stays correct for $kind", r.isCorrectForm)
            assertEquals("Start moving your left arm", r.feedback)
            assertEquals(RepCounter.Gate.NONE, r.gate)
            assertEquals("RESET", r.zone)
        }
    }

    // ------------------------------------------------------------------ elbow: advisory gates are still evaluated and reported

    @Test
    fun `the advisory gates are reported while the frame still passes`() {
        assertEquals(listOf(RepCounter.Gate.HAND_MISSING_ADVISORY), elbowCounter().feed(elbowFrame(170f, Hand.NONE)).advisoryGates)
        assertEquals(listOf(RepCounter.Gate.FINGERS_ADVISORY), elbowCounter().feed(elbowFrame(170f, Hand.FIST)).advisoryGates)
        assertEquals(emptyList<String>(), elbowCounter().feed(elbowFrame(170f, Hand.OPEN)).advisoryGates)
        assertTrue(RepCounter.Gate.isAdvisory(RepCounter.Gate.HAND_MISSING_ADVISORY))
        assertTrue(RepCounter.Gate.isAdvisory(RepCounter.Gate.FINGERS_ADVISORY))
        assertTrue(!RepCounter.Gate.isAdvisory(RepCounter.Gate.HAND_MISSING))
        assertTrue(!RepCounter.Gate.isAdvisory(RepCounter.Gate.FINGERS))
    }

    @Test
    fun `the existing gate names are unchanged`() {
        assertEquals("HAND_MISSING", RepCounter.Gate.HAND_MISSING)
        assertEquals("FINGERS", RepCounter.Gate.FINGERS)
        assertEquals("ELBOW_FAR", RepCounter.Gate.ELBOW_FAR)
        assertEquals("NO_ARM", RepCounter.Gate.NO_ARM)
    }

    // ------------------------------------------------------------------ elbow: the other two gates still block

    @Test
    fun `an elbow away from the body still blocks, whatever the hand, and the advisory gate is still reported`() {
        for (kind in Hand.entries) {
            val r = elbowCounter().cycle({ elbowFrame(it, kind, elbowX = 0.85f) }, from = 170f, to = 50f)
            assertEquals("no rep with the elbow far ($kind)", 0, r.repCount)
            assertEquals(RepCounter.Gate.ELBOW_FAR, r.gate)
            assertEquals(false, r.isCorrectForm)
            assertEquals("Keep your left elbow close to your side", r.feedback)
        }
        val none = elbowCounter().feed(elbowFrame(170f, Hand.NONE, elbowX = 0.85f))
        assertEquals(listOf(RepCounter.Gate.HAND_MISSING_ADVISORY), none.advisoryGates)
    }

    @Test
    fun `no arm in frame still blocks`() {
        val r = elbowCounter().processLandmarks(emptyList(), null, timestampMs = 0L)
        assertEquals(RepCounter.Gate.NO_ARM, r.gate)
        assertEquals(false, r.isCorrectForm)
        assertEquals(emptyList<String>(), r.advisoryGates)
    }

    // ------------------------------------------------------------------ elbow: gate 1 needs the measured landmarks visible

    private fun withVisibility(f: Frame, vararg lowSlots: Int): Frame {
        val p = f.pose.toMutableList()
        lowSlots.forEach { p[it] = NormalizedLandmark.create(p[it].x(), p[it].y(), 0f, Optional.of(0.2f), Optional.of(0.2f)) }
        return Frame(p, f.hand)
    }

    @Test
    fun `an elbow arm whose shoulder, elbow or wrist is not visible counts as not found, whatever the hand`() {
        for (slot in listOf(11, 13, 15)) {
            for (kind in Hand.entries) {
                val r = elbowCounter().feed(withVisibility(elbowFrame(170f, kind), slot))
                assertEquals("landmark $slot, $kind", RepCounter.Gate.NO_ARM, r.gate)
                assertEquals(false, r.isCorrectForm)
                assertEquals("Move your left arm into frame", r.feedback)
                assertEquals(emptyList<String>(), r.advisoryGates)
            }
        }
    }

    @Test
    fun `losing the arm mid rep does not turn the next good frame into a phantom rep`() {
        val c = elbowCounter()
        repeat(3) { c.feed(elbowFrame(170f, Hand.NONE)) }
        // Tracking lost: garbage landmarks at the origin with no visibility.
        val lost = Frame(MutableList(33) { NormalizedLandmark.create(0f, 0f, 0f, Optional.of(0f), Optional.of(0f)) }, null)
        repeat(3) { c.feed(lost) }
        repeat(3) { c.feed(elbowFrame(170f, Hand.NONE)) }
        assertEquals(0, c.feed(elbowFrame(170f, Hand.NONE)).repCount)
    }

    @Test
    fun `the hip visibility is not part of the elbow arm check`() {
        val r = elbowCounter().feed(withVisibility(elbowFrame(170f, Hand.NONE), 23))
        assertEquals(RepCounter.Gate.NONE, r.gate)
    }

    // ------------------------------------------------------------------ shoulder and wrist: unchanged

    @Test
    fun `shoulder flexion still needs a visible hand with four fingers`() {
        fun counter() = RepCounter(RepCounter.ExerciseType.SHOULDER_FLEXION, RepCounter.ArmSide.LEFT).also {
            assertNull(it.setBaseline(baseline(15f)))
        }
        assertEquals(1, counter().cycle({ shoulderFrame(it, Hand.OPEN) }, 15f, 90f).repCount)

        val none = counter().cycle({ shoulderFrame(it, Hand.NONE) }, 15f, 90f)
        assertEquals(0, none.repCount)
        assertEquals(RepCounter.Gate.HAND_MISSING, none.gate)
        assertEquals(false, none.isCorrectForm)
        assertEquals(emptyList<String>(), none.advisoryGates)

        val fist = counter().cycle({ shoulderFrame(it, Hand.FIST) }, 15f, 90f)
        assertEquals(0, fist.repCount)
        assertEquals(RepCounter.Gate.FINGERS, fist.gate)
        assertEquals(emptyList<String>(), fist.advisoryGates)
    }

    @Test
    fun `wrist exercise still needs a visible hand with four fingers`() {
        fun counter() = RepCounter(RepCounter.ExerciseType.WRIST_BEND, RepCounter.ArmSide.LEFT).also {
            assertNull(it.setBaseline(baseline(165f)))
        }
        assertEquals(1, counter().cycle({ wristFrame(it, Hand.OPEN) }, 165f, 50f).repCount)

        // With no hand the wrist angle cannot even be measured.
        val none = counter().cycle({ wristFrame(it, Hand.NONE) }, 165f, 50f)
        assertEquals(0, none.repCount)
        assertEquals(RepCounter.Gate.NO_ANGLE, none.gate)

        val fist = counter().cycle({ wristFrame(it, Hand.FIST) }, 165f, 50f)
        assertEquals(0, fist.repCount)
        assertEquals(RepCounter.Gate.FINGERS, fist.gate)
        assertEquals(emptyList<String>(), fist.advisoryGates)
    }
}
