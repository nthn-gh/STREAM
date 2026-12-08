package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.OffsetDateTime
import kotlin.math.roundToInt

/** A bounded display trace. It cannot recreate camera video or the clinical measurements. */
@Serializable
data class ReplayPayload(val frames: List<List<Int>>) {
    fun isWithinLimits(durationMs: Int): Boolean {
        if (frames.size !in 1..SessionReplayRecorder.MAX_FRAMES || durationMs !in 1..SessionReplayRecorder.MAX_DURATION_MS) return false
        var previous = -1
        for (frame in frames) {
            if (frame.size != 25 || frame[0] <= previous || frame[0] > durationMs) return false
            if (previous == -1 && frame[0] != 0) return false
            for (index in 1..24) {
                if (frame[index] !in 0..(if (index % 3 == 0) 255 else 1000)) return false
            }
            previous = frame[0]
        }
        return Json.encodeToString(this).toByteArray(Charsets.UTF_8).size <= SessionReplayRecorder.MAX_BYTES
    }
}

data class SessionReplayRecording(
    val consentedAt: String,
    val durationMs: Int,
    val payload: ReplayPayload
) {
    val frameCount: Int get() = payload.frames.size
}

/** Keeps only eight quantized pose joints in memory after an explicit per-session opt-in. */
class SessionReplayRecorder {
    private val frames = ArrayList<List<Int>>(MAX_FRAMES)
    private var consentedAt: String? = null
    private var firstTimestampMs: Long? = null
    private var lastTimestampMs: Long? = null
    private var paused = false
    private var disposed = false

    @Synchronized
    fun optIn(consentTime: String = OffsetDateTime.now().toString()) {
        if (disposed) return
        frames.clear()
        firstTimestampMs = null
        lastTimestampMs = null
        consentedAt = consentTime
        paused = false
    }

    @Synchronized
    fun decline() {
        consentedAt = null
        frames.clear()
        firstTimestampMs = null
        lastTimestampMs = null
    }

    @Synchronized
    fun pause() { paused = true }

    @Synchronized
    fun resume() { if (!disposed) paused = false }

    @Synchronized
    fun dispose() {
        decline()
        disposed = true
    }

    @Synchronized
    fun reset() {
        decline()
        disposed = false
        paused = false
    }

    @Synchronized
    fun record(landmarks: List<NormalizedLandmark>, timestampMs: Long): Boolean {
        if (disposed || paused || consentedAt == null || landmarks.size <= JOINTS.last() || frames.size >= MAX_FRAMES) return false
        val first = firstTimestampMs ?: timestampMs
        val relativeMs = timestampMs - first
        if (relativeMs < 0 || relativeMs > MAX_DURATION_MS ||
            (lastTimestampMs != null && timestampMs - lastTimestampMs!! < SAMPLE_INTERVAL_MS)) return false
        val frame = ArrayList<Int>(25)
        frame.add(relativeMs.toInt())
        for (index in JOINTS) {
            val joint = landmarks[index]
            frame.add(quantize(joint.x(), 1000))
            frame.add(quantize(joint.y(), 1000))
            frame.add(quantize(joint.visibility().orElse(0f), 255))
        }
        frames.add(frame)
        firstTimestampMs = first
        lastTimestampMs = timestampMs
        return true
    }

    @Synchronized
    fun snapshot(): SessionReplayRecording? {
        val consentTime = consentedAt ?: return null
        if (frames.isEmpty()) return null
        val durationMs = maxOf(1, frames.last()[0])
        val payload = ReplayPayload(frames.toList())
        if (!payload.isWithinLimits(durationMs)) return null
        return SessionReplayRecording(consentTime, durationMs, payload)
    }

    companion object {
        const val MAX_FRAMES = 300
        const val MAX_DURATION_MS = 60_000
        const val MAX_BYTES = 65_536
        const val SAMPLE_INTERVAL_MS = 200L
        val JOINTS = intArrayOf(11, 12, 13, 14, 15, 16, 23, 24)

        fun quantize(value: Float, scale: Int): Int =
            ((if (value.isFinite()) value else 0f).coerceIn(0f, 1f) * scale).roundToInt()
    }
}
