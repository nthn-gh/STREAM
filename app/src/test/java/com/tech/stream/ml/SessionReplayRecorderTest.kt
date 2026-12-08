package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Optional

class SessionReplayRecorderTest {
    private fun pose(x: Float = 0.1234f, y: Float = 0.7654f, visibility: Float = 0.2f) =
        List(33) { NormalizedLandmark.create(x, y, 0.8f, Optional.of(visibility), Optional.of(visibility)) }

    @Test
    fun encodingUsesOnlyEightQuantizedJointsAndRoundTripsJsonShape() {
        val recorder = SessionReplayRecorder()
        recorder.optIn("2026-12-08T10:00:00+08:00")
        assertTrue(recorder.record(pose(), 10_000))
        assertTrue(recorder.record(pose(), 10_200))
        val recording = recorder.snapshot()!!
        assertEquals(2, recording.frameCount)
        assertEquals(200, recording.durationMs)
        assertEquals(0, recording.payload.frames[0][0])
        assertEquals(123, recording.payload.frames[0][1])
        assertEquals(765, recording.payload.frames[0][2])
        assertEquals(51, recording.payload.frames[0][3])
        assertEquals(25, recording.payload.frames[0].size)
        assertEquals(listOf(11, 12, 13, 14, 15, 16, 23, 24), SessionReplayRecorder.JOINTS.toList())
        val json = Json.encodeToString(recording.payload)
        assertEquals(setOf("frames"), Json.parseToJsonElement(json).jsonObject.keys)
        assertEquals(2, Json.parseToJsonElement(json).jsonObject.getValue("frames").jsonArray.size)
        assertEquals(recording.payload, Json.decodeFromString<ReplayPayload>(json))
        assertTrue(recording.payload.isWithinLimits(recording.durationMs))
        assertTrue(kotlin.math.abs(recording.payload.frames[0][1] / 1000f - 0.1234f) <= 0.0005f)
        assertTrue(kotlin.math.abs(recording.payload.frames[0][3] / 255f - 0.2f) <= 1f / 255f)
    }

    @Test
    fun clampsCoordinatesAndRetainsLowVisibilityRatherThanDroppingTheJoint() {
        val recorder = SessionReplayRecorder()
        recorder.optIn()
        assertTrue(recorder.record(pose(-1f, 2f, 0f), 1_000))
        assertEquals(listOf(0, 0, 1000, 0), recorder.snapshot()!!.payload.frames.single().take(4))
    }

    @Test
    fun samplingTimeDurationAndFrameCapAreStrict() {
        val recorder = SessionReplayRecorder()
        recorder.optIn()
        assertTrue(recorder.record(pose(), 1_000))
        assertFalse(recorder.record(pose(), 1_000))
        assertFalse(recorder.record(pose(), 1_199))
        for (i in 1 until 300) assertTrue("frame $i", recorder.record(pose(), 1_000L + i * 200L))
        assertFalse(recorder.record(pose(), 61_000))
        assertEquals(300, recorder.snapshot()!!.frameCount)
        assertEquals(59_800, recorder.snapshot()!!.durationMs)
        val malformedTime = ReplayPayload(listOf(listOf(0) + List(24) { 0 }, listOf(0) + List(24) { 0 }))
        assertFalse(malformedTime.isWithinLimits(1))
        assertFalse(ReplayPayload(listOf(listOf(1) + List(24) { 0 })).isWithinLimits(1))
        assertFalse(ReplayPayload(listOf(listOf(0) + List(24) { 0 })).isWithinLimits(60_001))
    }

    @Test
    fun payloadRejectsMoreThan64KiBEvenWith300Frames() {
        val oversized = ReplayPayload((0 until 300).map { i -> listOf(i * 200) + List(24) { Int.MAX_VALUE } })
        assertTrue(Json.encodeToString(oversized).toByteArray(Charsets.UTF_8).size > 65_536)
        assertFalse(oversized.isWithinLimits(60_000))
    }

    @Test
    fun noCaptureWhenDeclinedPausedOrDisposedAndDeclineErasesSamples() {
        val recorder = SessionReplayRecorder()
        assertFalse(recorder.record(pose(), 1_000))
        recorder.optIn()
        recorder.pause()
        assertFalse(recorder.record(pose(), 1_000))
        recorder.resume()
        assertTrue(recorder.record(pose(), 1_000))
        recorder.decline()
        assertNull(recorder.snapshot())
        assertFalse(recorder.record(pose(), 1_200))
        recorder.optIn()
        recorder.dispose()
        assertFalse(recorder.record(pose(), 1_400))
        recorder.optIn()
        assertFalse(recorder.record(pose(), 1_600))
        assertNull(recorder.snapshot())
    }
}
