package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.handlandmarker.TestHandResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Optional
import kotlin.math.cos
import kotlin.math.sin

/**
 * The rep counter now reports which zone a frame fell in and which gate stopped it (for the debug telemetry
 * line only). These tests pin the reporting; that nothing it decides changed is pinned by
 * MlOutputsGoldenTest (byte for byte).
 */
class RepCounterGateReportTest {

    private fun lm(x: Float, y: Float) = NormalizedLandmark.create(x, y, 0f, Optional.of(1f), Optional.of(1f))

    /** An elbow exercise frame: shoulder above, hip below, the wrist at [degrees] from the elbow. */
    private fun pose(degrees: Float, elbowX: Float = 0.5f): List<NormalizedLandmark> {
        val list = MutableList(33) { lm(0f, 0f) }
        val rad = Math.toRadians(degrees.toDouble())
        list[11] = lm(0.5f, 0.3f)
        list[13] = lm(elbowX, 0.5f)
        list[15] = lm(elbowX + (0.2f * sin(rad)).toFloat(), 0.5f - (0.2f * cos(rad)).toFloat())
        list[23] = lm(0.5f, 0.7f)
        return list
    }

    private fun openHand(near: NormalizedLandmark): HandLandmarkerResult =
        TestHandResults.fromPoints(List(21) { i -> near.x() to (near.y() - 0.01f * i) })

    /** All five fingertips folded back onto their base joint: no finger counts as extended. */
    private fun closedHand(near: NormalizedLandmark): HandLandmarkerResult {
        val points = MutableList(21) { i -> near.x() to (near.y() - 0.01f * i) }
        listOf(4, 8, 12, 16, 20).forEach { tip -> points[tip] = points[tip - 3] }
        return TestHandResults.fromPoints(points)
    }

    private fun calibrated() = RepCounter(RepCounter.ExerciseType.ELBOW_FLEXION, RepCounter.ArmSide.LEFT, null).also {
        val rejection = it.setBaseline(RepCounter.Baseline(170f, 175f, 0f, 0.4f, RepCounter.ArmSide.LEFT))
        assertNull(rejection)
    }

    @Test
    fun noHandIsReportedAsTheAdvisoryHandGateAndDoesNotStopTheFrame() {
        val result = calibrated().processLandmarks(pose(170f), null, timestampMs = 0L)
        assertEquals(RepCounter.Gate.NONE, result.gate)
        assertEquals(listOf(RepCounter.Gate.HAND_MISSING_ADVISORY), result.advisoryGates)
        assertEquals("RESET", result.zone)
    }

    @Test
    fun aClosedHandIsReportedAsTheAdvisoryFingersGateAndDoesNotStopTheFrame() {
        val p = pose(170f)
        val result = calibrated().processLandmarks(p, closedHand(p[15]), timestampMs = 0L)
        assertEquals(RepCounter.Gate.NONE, result.gate)
        assertEquals(listOf(RepCounter.Gate.FINGERS_ADVISORY), result.advisoryGates)
        assertEquals("RESET", result.zone)
    }

    @Test
    fun anElbowAwayFromTheBodyIsReportedAsTheElbowGate() {
        val p = pose(170f, elbowX = 0.85f)
        val result = calibrated().processLandmarks(p, openHand(p[15]), timestampMs = 0L)
        assertEquals(RepCounter.Gate.ELBOW_FAR, result.gate)
    }

    @Test
    fun whenEveryGatePassesTheZoneIsReported() {
        val counter = calibrated()
        fun zoneAt(degrees: Float, timestampMs: Long): Pair<String, String?> {
            val p = pose(degrees)
            val r = counter.processLandmarks(p, openHand(p[15]), timestampMs)
            return r.gate to r.zone
        }
        assertEquals(RepCounter.Gate.NONE to "RESET", zoneAt(170f, 0L))
        assertEquals(RepCounter.Gate.NONE to "MID", zoneAt(130f, 33L))
        assertEquals(RepCounter.Gate.NONE to "PEAK", zoneAt(60f, 66L)) // 110 degrees from the start, past the 93.5 peak
    }

    @Test
    fun noArmIsReported() {
        val result = calibrated().processLandmarks(emptyList(), null, timestampMs = 0L)
        assertEquals(RepCounter.Gate.NO_ARM, result.gate)
    }

    // ------------------------------------------------------------------ release keeps the empty stub

    @Test
    fun theReleaseTelemetryStubStaysEmpty() {
        val file = listOf("src/release", "app/src/release").map(::File).first { it.isDirectory }
            .resolve("java/com/tech/stream/debug/StreamCal.kt")
        val text = file.readText()
        assertTrue(text.contains("fun onRepFrame(result: RepCounter.RepResult, counter: RepCounter) = Unit"))
        assertTrue("no logging in release", !text.contains("Log.") && !text.contains("emit("))
    }
}
