package com.tech.stream.debug

import com.tech.stream.ml.BaselineCalibrator
import com.tech.stream.ml.RepCounter
import java.util.Arrays
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

/*
 * Pure (Android-free) logic behind the STREAM_CAL debug instrumentation. It lives in the debug source
 * set, so none of it -- including the log format strings -- is compiled into a release build.
 *
 * The per-frame methods only touch counters and fixed-size ring buffers. Strings are built by
 * [CalFormat] and only called from the 1 s capture tick, the 2 s perf tick, and events.
 */

/** The four arm landmarks the calibration gate looks at, in a fixed slot order. */
object Slots {
    const val SHOULDER = 0
    const val ELBOW = 1
    const val WRIST = 2
    const val HIP = 3
    const val COUNT = 4

    val NAMES = arrayOf("sh", "el", "wr", "hip")

    // Duplicated from RepCounter.extractArmPose (RepCounter.kt:497-498): shoulder, elbow, wrist, hip.
    val LEFT_INDICES = intArrayOf(11, 13, 15, 23)
    val RIGHT_INDICES = intArrayOf(12, 14, 16, 24)

    // Duplicated from RepCounter.observeForCalibration's `required` list (RepCounter.kt:152-155):
    // wrist exercises gate on elbow + wrist only, every other type on all four.
    fun isRequired(type: RepCounter.ExerciseType, slot: Int): Boolean = when (type) {
        RepCounter.ExerciseType.WRIST_BEND -> slot == ELBOW || slot == WRIST
        RepCounter.ExerciseType.ELBOW_FLEXION,
        RepCounter.ExerciseType.SHOULDER_FLEXION -> true
    }
}

object HandGate {
    // Duplicated from RepCounter: elbow needs >=3 extended fingers (RepCounter.kt:290), shoulder >=4
    // (RepCounter.kt:324) and wrist >=4 (RepCounter.kt:353). The `when` is exhaustive on purpose so a
    // new exercise type fails to compile here instead of silently inheriting a number.
    fun fingersRequired(type: RepCounter.ExerciseType): Int = when (type) {
        RepCounter.ExerciseType.ELBOW_FLEXION -> 3
        RepCounter.ExerciseType.SHOULDER_FLEXION -> 4
        RepCounter.ExerciseType.WRIST_BEND -> 4
    }
}

/** Fixed-capacity ring of samples. [add] never allocates; [summary] sorts a scratch copy (tick only). */
class SampleRing(private val capacity: Int = 256) {
    data class Summary(val n: Int, val mean: Long, val p50: Long, val p95: Long, val max: Long) {
        companion object {
            val EMPTY = Summary(0, 0, 0, 0, 0)
        }
    }

    private val values = LongArray(capacity)
    private val scratch = LongArray(capacity)

    /** Samples added since the last [reset]; may exceed [capacity], in which case the oldest are overwritten. */
    var total = 0
        private set

    fun add(value: Long) {
        values[total % capacity] = value
        if (total < Int.MAX_VALUE - 1) total++
    }

    fun reset() {
        total = 0
    }

    fun summary(): Summary {
        val n = minOf(total, capacity)
        if (n == 0) return Summary.EMPTY
        System.arraycopy(values, 0, scratch, 0, n)
        Arrays.sort(scratch, 0, n)
        var sum = 0L
        for (i in 0 until n) sum += scratch[i]
        return Summary(n, sum / n, scratch[rank(n, 0.50)], scratch[rank(n, 0.95)], scratch[n - 1])
    }

    private fun rank(n: Int, p: Double): Int = (ceil(p * n).toInt() - 1).coerceIn(0, n - 1)
}

data class PerfWindow(
    val windowMs: Long,
    val sub: Int,
    val poseCb: Int,
    val handCb: Int,
    val nop: Int,
    val latencyAnomalies: Int,
    val poseLat: SampleRing.Summary,
    val handLat: SampleRing.Summary,
    val skewAbs: SampleRing.Summary,
    val skewSignedMean: Long,
    val skewN: Int,
    val convertUs: SampleRing.Summary,
    val rotateUs: SampleRing.Summary
) {
    val poseFps: Float get() = framesPerSecond(poseCb, windowMs)
    val handFps: Float get() = framesPerSecond(handCb, windowMs)
}

private fun framesPerSecond(frames: Int, elapsedMs: Long): Float =
    if (elapsedMs > 0L) frames * 1_000f / elapsedMs else 0f

data class PoseSessionPerf(
    val elapsedMs: Long,
    val callbacks: Int,
    val withLandmarks: Int,
    val latencySamples: Int,
    val latency: SampleRing.Summary
)

/** Counters + rings for the 2 s `perf` line. */
class PerfAggregator(sessionSampleCapacity: Int = 4_096) {
    private var sub = 0
    private var poseCb = 0
    private var handCb = 0
    private var nop = 0
    private var anomalies = 0
    private val poseLat = SampleRing()
    private val handLat = SampleRing()
    private val skewAbs = SampleRing()
    private val convertUs = SampleRing()
    private val rotateUs = SampleRing()
    private var skewSignedSum = 0L
    private var skewN = 0
    private var lastHandTs = -1L
    private val sessionPoseLat = SampleRing(sessionSampleCapacity)
    private var firstSubmitMs: Long? = null
    private var lastPoseCallbackMs: Long? = null
    private var sessionPoseCallbacks = 0
    private var sessionPoseWithLandmarks = 0

    /** One per frame handed to both models (counted in toProcessedLiveFrame). */
    fun onSubmit(nowMs: Long) {
        sub++
        if (firstSubmitMs == null) firstSubmitMs = nowMs
    }

    /** [nowMs] and [resultTs] are both `SystemClock.uptimeMillis()`-based (the submit stamp). */
    fun onPoseResult(nowMs: Long, resultTs: Long, hasPerson: Boolean) {
        poseCb++
        if (!hasPerson) nop++
        val latencyMs = nowMs - resultTs
        val validLatency = recordLatency(poseLat, latencyMs)
        if (firstSubmitMs != null) {
            lastPoseCallbackMs = nowMs
            sessionPoseCallbacks++
            if (hasPerson) sessionPoseWithLandmarks++
            if (validLatency) sessionPoseLat.add(latencyMs)
        }
        if (lastHandTs >= 0L) {
            val skew = resultTs - lastHandTs
            skewSignedSum += skew
            skewN++
            skewAbs.add(abs(skew))
        }
    }

    fun onHandResult(nowMs: Long, resultTs: Long) {
        handCb++
        recordLatency(handLat, nowMs - resultTs)
        lastHandTs = resultTs
    }

    fun onPrep(convertNs: Long, rotateNs: Long) {
        convertUs.add(convertNs / 1_000L)
        rotateUs.add(rotateNs / 1_000L)
    }

    /** Count invalid timestamps without including them in percentiles. */
    private fun recordLatency(samples: SampleRing, latencyMs: Long): Boolean {
        if (latencyMs < 0L || latencyMs > MAX_PLAUSIBLE_LATENCY_MS) {
            anomalies++
            return false
        }
        samples.add(latencyMs)
        return true
    }

    fun takeWindow(windowMs: Long): PerfWindow {
        val window = PerfWindow(
            windowMs = windowMs,
            sub = sub,
            poseCb = poseCb,
            handCb = handCb,
            nop = nop,
            latencyAnomalies = anomalies,
            poseLat = poseLat.summary(),
            handLat = handLat.summary(),
            skewAbs = skewAbs.summary(),
            skewSignedMean = if (skewN == 0) 0L else skewSignedSum / skewN,
            skewN = skewN,
            convertUs = convertUs.summary(),
            rotateUs = rotateUs.summary()
        )
        sub = 0; poseCb = 0; handCb = 0; nop = 0; anomalies = 0
        poseLat.reset(); handLat.reset(); skewAbs.reset(); convertUs.reset(); rotateUs.reset()
        skewSignedSum = 0L; skewN = 0
        return window
    }

    /** First analyzer input to the last pose callback, including calibration. */
    fun poseSessionSummary(): PoseSessionPerf? {
        val start = firstSubmitMs ?: return null
        return PoseSessionPerf(
            elapsedMs = (lastPoseCallbackMs ?: start) - start,
            callbacks = sessionPoseCallbacks,
            withLandmarks = sessionPoseWithLandmarks,
            latencySamples = sessionPoseLat.total,
            latency = sessionPoseLat.summary()
        )
    }

    fun resetSession() {
        takeWindow(0L)
        lastHandTs = -1L
        firstSubmitMs = null
        lastPoseCallbackMs = null
        sessionPoseCallbacks = 0
        sessionPoseWithLandmarks = 0
        sessionPoseLat.reset()
    }

    private companion object {
        const val MAX_PLAUSIBLE_LATENCY_MS = 10_000L
    }
}

/** Per-landmark visibility / presence statistics. NaN stands for an empty `Optional`. */
class VisStats {
    val n = IntArray(Slots.COUNT)
    private val sum = DoubleArray(Slots.COUNT)
    val min = FloatArray(Slots.COUNT) { Float.POSITIVE_INFINITY }

    /** Gating counters: only landmarks the exercise actually requires are counted here. */
    val low = IntArray(Slots.COUNT)
    val empty = IntArray(Slots.COUNT)

    val presN = IntArray(Slots.COUNT)
    private val presSum = DoubleArray(Slots.COUNT)
    val presMin = FloatArray(Slots.COUNT) { Float.POSITIVE_INFINITY }
    val presEmpty = IntArray(Slots.COUNT)

    fun record(slot: Int, vis: Float, pres: Float, threshold: Float, required: Boolean) {
        if (vis.isNaN()) {
            if (required) empty[slot]++
        } else {
            n[slot]++
            sum[slot] += vis.toDouble()
            if (vis < min[slot]) min[slot] = vis
            if (required && vis < threshold) low[slot]++
        }
        if (pres.isNaN()) {
            presEmpty[slot]++
        } else {
            presN[slot]++
            presSum[slot] += pres.toDouble()
            if (pres < presMin[slot]) presMin[slot] = pres
        }
    }

    fun mean(slot: Int): Float = if (n[slot] == 0) Float.NaN else (sum[slot] / n[slot]).toFloat()
    fun presMean(slot: Int): Float = if (presN[slot] == 0) Float.NaN else (presSum[slot] / presN[slot]).toFloat()
    fun minOrNaN(slot: Int): Float = if (n[slot] == 0) Float.NaN else min[slot]
    fun presMinOrNaN(slot: Int): Float = if (presN[slot] == 0) Float.NaN else presMin[slot]
    fun presEmptyTotal(): Int = presEmpty.sum()

    fun reset() {
        for (i in 0 until Slots.COUNT) {
            n[i] = 0; sum[i] = 0.0; min[i] = Float.POSITIVE_INFINITY
            low[i] = 0; empty[i] = 0
            presN[i] = 0; presSum[i] = 0.0; presMin[i] = Float.POSITIVE_INFINITY; presEmpty[i] = 0
        }
    }

    fun absorb(other: VisStats) {
        for (i in 0 until Slots.COUNT) {
            n[i] += other.n[i]; sum[i] += other.sum[i]; if (other.min[i] < min[i]) min[i] = other.min[i]
            low[i] += other.low[i]; empty[i] += other.empty[i]
            presN[i] += other.presN[i]; presSum[i] += other.presSum[i]
            if (other.presMin[i] < presMin[i]) presMin[i] = other.presMin[i]
            presEmpty[i] += other.presEmpty[i]
        }
    }
}

/**
 * Everything counted about calibration frames (frames in which MediaPipe returned a person and the
 * ViewModel handed them to the calibrator). "No person" frames never reach here; they are counted by
 * the pose-callback hook as [nop].
 */
class CaptureCounters {
    var frames = 0
    var valid = 0
    var invalid = 0
    var nop = 0

    // One reason per invalid frame. Precedence mirrors RepCounter: landmark missing, then visibility
    // (empty Optional before low value), then hand, then a degenerate angle.
    var invLmMissing = 0
    var invVisEmpty = 0
    var invVisLow = 0
    var invHandMissing = 0
    var invDegenerate = 0

    /** Frames where the hip was the only required landmark below the gate. */
    var onlyHip = 0

    /** Self-check: our visibility verdict disagreed with RepCounter's (should stay 0). */
    var mismatch = 0

    var handPresent = 0
    var handOpenOk = 0
    var validHandMissing = 0
    var validOpenFail = 0
    val fingersHist = IntArray(6)

    val vis = VisStats()

    /**
     * @param visValues / presValues one entry per [Slots] slot, NaN where the Optional was empty.
     * @param fingers extended-finger count of the tracked hand, ignored when [handPresent] is false.
     */
    fun recordFrame(
        type: RepCounter.ExerciseType,
        visValues: FloatArray,
        presValues: FloatArray,
        landmarkMissing: Boolean,
        observationValid: Boolean,
        observationIsHandReason: Boolean,
        handPresent: Boolean,
        fingers: Int,
        threshold: Float
    ) {
        frames++
        var failMask = 0
        var emptyAny = false
        var lowAny = false
        for (slot in 0 until Slots.COUNT) {
            val required = Slots.isRequired(type, slot)
            val v = visValues[slot]
            vis.record(slot, v, presValues[slot], threshold, required && !landmarkMissing)
            if (required && !landmarkMissing) {
                if (v.isNaN()) {
                    emptyAny = true
                    failMask = failMask or (1 shl slot)
                } else if (v < threshold) {
                    lowAny = true
                    failMask = failMask or (1 shl slot)
                }
            }
        }
        if (failMask == (1 shl Slots.HIP)) onlyHip++

        val needFingers = HandGate.fingersRequired(type)
        val handBlocks = !handPresent || fingers < needFingers
        if (handPresent) {
            this.handPresent++
            fingersHist[fingers.coerceIn(0, 5)]++
            if (fingers >= needFingers) handOpenOk++
        }

        if (observationValid) {
            valid++
            if (!handPresent) validHandMissing++ else if (handBlocks) validOpenFail++
            if (failMask != 0 || landmarkMissing) mismatch++
        } else {
            invalid++
            when {
                landmarkMissing -> invLmMissing++
                emptyAny -> invVisEmpty++
                lowAny -> invVisLow++
                observationIsHandReason -> invHandMissing++
                else -> invDegenerate++
            }
        }
    }

    fun reset() {
        frames = 0; valid = 0; invalid = 0; nop = 0
        invLmMissing = 0; invVisEmpty = 0; invVisLow = 0; invHandMissing = 0; invDegenerate = 0
        onlyHip = 0; mismatch = 0
        handPresent = 0; handOpenOk = 0; validHandMissing = 0; validOpenFail = 0
        Arrays.fill(fingersHist, 0)
        vis.reset()
    }

    fun absorb(other: CaptureCounters) {
        frames += other.frames; valid += other.valid; invalid += other.invalid; nop += other.nop
        invLmMissing += other.invLmMissing; invVisEmpty += other.invVisEmpty; invVisLow += other.invVisLow
        invHandMissing += other.invHandMissing; invDegenerate += other.invDegenerate
        onlyHip += other.onlyHip; mismatch += other.mismatch
        handPresent += other.handPresent; handOpenOk += other.handOpenOk
        validHandMissing += other.validHandMissing; validOpenFail += other.validOpenFail
        for (i in fingersHist.indices) fingersHist[i] += other.fingersHist[i]
        vis.absorb(other.vis)
    }
}

/** What currently stops [BaselineCalibrator] from succeeding, derived from a [BaselineCalibrator.DebugSnapshot]. */
object Blockers {
    const val COUNT = 1
    const val SPAN = 2
    const val RATIO = 4
    const val STDEV = 8

    /**
     * Mirrors the four conditions in BaselineCalibrator.evaluate (count, span, ratio, stdev) but reports
     * all failing ones instead of the first. An empty mask means the next valid frame will succeed.
     */
    fun of(s: BaselineCalibrator.DebugSnapshot): Int {
        var mask = 0
        if (s.validCount < s.minValidSamples) mask = mask or COUNT
        if (s.spanMs < s.minSpanMs) mask = mask or SPAN
        if (s.validRatio < s.minValidRatio) mask = mask or RATIO
        if (s.stdev > s.maxStdevDegrees) mask = mask or STDEV
        return mask
    }

    fun names(mask: Int): String {
        if (mask == 0) return "[]"
        val sb = StringBuilder("[")
        fun add(bit: Int, name: String) {
            if (mask and bit != 0) {
                if (sb.length > 1) sb.append(',')
                sb.append(name)
            }
        }
        add(COUNT, "COUNT"); add(SPAN, "SPAN"); add(RATIO, "RATIO"); add(STDEV, "STDEV")
        return sb.append(']').toString()
    }

    enum class TimeoutPath { NO_FRAMES, INVALID_RATIO, STABLE_NOT_STABLE }

    /** Mirrors BaselineCalibrator.diagnose (BaselineCalibrator.kt:134-141) from a snapshot. */
    fun timeoutPath(s: BaselineCalibrator.DebugSnapshot): TimeoutPath {
        if (s.framesSeen == 0) return TimeoutPath.NO_FRAMES
        val invalidTotal = s.invalidCounts.values.sum()
        return if (invalidTotal.toFloat() / s.framesSeen >= 1f - s.minValidRatio) {
            TimeoutPath.INVALID_RATIO
        } else {
            TimeoutPath.STABLE_NOT_STABLE
        }
    }

    fun timeoutReason(s: BaselineCalibrator.DebugSnapshot): BaselineCalibrator.FailureReason =
        when (timeoutPath(s)) {
            TimeoutPath.NO_FRAMES -> BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE
            TimeoutPath.INVALID_RATIO ->
                s.invalidCounts.maxByOrNull { it.value }?.key ?: BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE
            TimeoutPath.STABLE_NOT_STABLE -> BaselineCalibrator.FailureReason.NOT_STABLE
        }
}

data class AttemptReport(
    val exercise: String,
    val arm: String,
    val attempt: Int,
    val outcome: String,
    val reason: String,
    val baseline: Float?,
    val elbowAngle: Float?,
    val stdev: Float?,
    val windowSamples: Int?,
    val peakDelta: Float?,
    val resetDelta: Float?,
    val captureMs: Long,
    val romMin: Double?,
    val outlierResets: Int,
    val counters: CaptureCounters
)

/** State the on-screen readout draws. Updated at most 4 Hz and only while the overlay is on. */
data class LiveReadout(
    val capturing: Boolean = false,
    val validInWindow: Int = 0,
    val windowSize: Int = 0,
    val spanMs: Long = 0L,
    val blockers: Int = 0,
    val resets: Int = 0,
    val poseFps: Float = 0f,
    val handFps: Float = 0f,
    val poseLatP50: Long = 0L,
    val handLatP50: Long = 0L,
    val vis0: Float = Float.NaN,
    val vis1: Float = Float.NaN,
    val vis2: Float = Float.NaN,
    val vis3: Float = Float.NaN,
    val handPresent: Boolean = false,
    val fingers: Int = 0,
    val thermal: String = "?"
)

/** Every STREAM_CAL line is built here, so the formats can be golden-tested. */
/** What the rep counter saw during one stretch of rep frames (about a second). */
data class RepWindow(
    val frames: Int,
    val reps: Int,
    val angleLast: Float,
    val angleMin: Float,
    val angleMax: Float,
    val excursionLast: Float,
    val excursionMax: Float,
    val zoneLast: String?,
    val gates: Map<String, Int>
) {
    /**
     * The gate that stopped the most frames in the window, or null when every frame passed. Advisory gates
     * are counted in [gates] but never stop a frame, so they are not candidates.
     */
    val blockingGate: String?
        get() = gates.filterKeys { it != "PASS" && !RepCounter.Gate.isAdvisory(it) }.maxByOrNull { it.value }?.key
}

/** Collects rep frames between two log lines. Not thread-safe: the caller holds its lock. */
class RepAggregator {
    private var frames = 0
    private var reps = 0
    private var angleLast = 0f
    private var angleMin = Float.MAX_VALUE
    private var angleMax = -Float.MAX_VALUE
    private var excursionLast = 0f
    private var excursionMax = 0f
    private var zoneLast: String? = null
    private val gates = LinkedHashMap<String, Int>()

    fun add(angle: Float, excursion: Float, zone: String?, gate: String, repCount: Int, advisoryGates: List<String> = emptyList()) {
        frames++
        reps = repCount
        angleLast = angle
        if (angle < angleMin) angleMin = angle
        if (angle > angleMax) angleMax = angle
        excursionLast = excursion
        if (excursion > excursionMax) excursionMax = excursion
        if (zone != null) zoneLast = zone
        gates[gate] = (gates[gate] ?: 0) + 1
        for (advisory in advisoryGates) gates[advisory] = (gates[advisory] ?: 0) + 1
    }

    /** Drops what was collected (a new session starts clean). */
    fun clear() {
        take()
    }

    /** The window so far, and a fresh start; null when no frame arrived. */
    fun take(): RepWindow? {
        if (frames == 0) return null
        val window = RepWindow(frames, reps, angleLast, angleMin, angleMax, excursionLast, excursionMax, zoneLast, LinkedHashMap(gates))
        frames = 0
        angleMin = Float.MAX_VALUE
        angleMax = -Float.MAX_VALUE
        excursionMax = 0f
        zoneLast = null
        gates.clear()
        return window
    }
}

object CalFormat {

    private fun f1(x: Float): String = String.format(Locale.ROOT, "%.1f", x)
    private fun f2(x: Float): String = String.format(Locale.ROOT, "%.2f", x)
    private fun ms1FromUs(us: Long): String = String.format(Locale.ROOT, "%.1f", us / 1000f)
    private fun opt1(x: Float?): String = if (x == null || x.isNaN()) "n/a" else f1(x)
    private fun optMs(x: Long?): String = x?.toString() ?: "n/a"
    private fun signed(x: Long): String = if (x >= 0) "+$x" else x.toString()
    private fun ratio(n: Int, d: Int): String = if (d == 0) "n/a" else f2(n.toFloat() / d)

    /** A visibility value, "EMPTY" for an empty Optional. */
    fun visOrEmpty(x: Float): String = if (x.isNaN()) "EMPTY" else f2(x)

    private fun summaryMs(s: SampleRing.Summary): String =
        if (s.n == 0) "p50=n/a p95=n/a max=n/a" else "p50=${s.p50} p95=${s.p95} max=${s.max}"

    fun perf(w: PerfWindow, thermal: String): String {
        val sb = StringBuilder(320)
        sb.append("perf win_ms=").append(w.windowMs)
            .append(" sub=").append(w.sub)
            .append(" pose_cb=").append(w.poseCb)
            .append(" hand_cb=").append(w.handCb)
            .append(" nop=").append(w.nop)
            .append(" drop_pose=").append(maxOf(0, w.sub - w.poseCb))
            .append(" drop_hand=").append(maxOf(0, w.sub - w.handCb))
            .append(" fps_pose=").append(f1(w.poseFps))
            .append(" fps_pose_landmarks=").append(f1(framesPerSecond(w.poseCb - w.nop, w.windowMs)))
            .append(" fps_hand=").append(f1(w.handFps))
            .append(" lat_pose_ms{").append(summaryMs(w.poseLat)).append('}')
            .append(" lat_hand_ms{").append(summaryMs(w.handLat)).append('}')
            .append(" skew_ms{abs_p50=").append(w.skewAbs.p50)
            .append(" abs_max=").append(w.skewAbs.max)
            .append(" signed_mean=").append(signed(w.skewSignedMean))
            .append(" n=").append(w.skewN).append('}')
            .append(" prep_ms{convert_p50=").append(ms1FromUs(w.convertUs.p50))
            .append(" convert_max=").append(ms1FromUs(w.convertUs.max))
            .append(" rotate_p50=").append(ms1FromUs(w.rotateUs.p50))
            .append(" rotate_max=").append(ms1FromUs(w.rotateUs.max)).append('}')
        if (w.latencyAnomalies > 0) sb.append(" lat_anomalies=").append(w.latencyAnomalies)
        sb.append(" thermal=").append(thermal)
        return sb.toString()
    }

    fun poseSessionPerf(s: PoseSessionPerf): String =
        "pose_perf_summary elapsed_ms=${s.elapsedMs} pose_cb=${s.callbacks} pose_landmarks=${s.withLandmarks} " +
            "fps_pose=${f1(framesPerSecond(s.callbacks, s.elapsedMs))} " +
            "fps_pose_landmarks=${f1(framesPerSecond(s.withLandmarks, s.elapsedMs))} " +
            "lat_pose_ms{${summaryMs(s.latency)}} lat_used=${s.latency.n} lat_samples=${s.latencySamples} " +
            "lat_anomalies=${s.callbacks - s.latencySamples}"

    fun repComplete(repCount: Int, frameMs: Long?, uiStateMs: Long): String {
        val delayMs = frameMs?.let { uiStateMs - it }?.takeIf { it >= 0L }
        return "rep_complete rep=$repCount frame_ms=${optMs(frameMs)} ui_state_ms=$uiStateMs frame_to_ui_state_ms=${optMs(delayMs)}"
    }

    private fun perLandmark(values: IntArray): String {
        val sb = StringBuilder()
        for (slot in 0 until Slots.COUNT) {
            if (slot > 0) sb.append(' ')
            sb.append(Slots.NAMES[slot]).append('=').append(values[slot])
        }
        return sb.toString()
    }

    private fun minMean(min: Float, mean: Float): String =
        if (min.isNaN() || mean.isNaN()) "n/a" else f2(min) + "/" + f2(mean)

    private fun visMinMean(v: VisStats): String {
        val sb = StringBuilder()
        for (slot in 0 until Slots.COUNT) {
            if (slot > 0) sb.append(' ')
            sb.append(Slots.NAMES[slot]).append('=').append(minMean(v.minOrNaN(slot), v.mean(slot)))
        }
        return sb.toString()
    }

    private fun presMinMean(v: VisStats): String {
        val sb = StringBuilder()
        for (slot in 0 until Slots.COUNT) {
            if (slot > 0) sb.append(' ')
            sb.append(Slots.NAMES[slot]).append('=').append(minMean(v.presMinOrNaN(slot), v.presMean(slot)))
        }
        return sb.toString()
    }

    private fun invBreakdown(c: CaptureCounters): String =
        "inv{lm_missing=${c.invLmMissing} vis_low=${c.invVisLow} vis_empty=${c.invVisEmpty} " +
            "hand_missing=${c.invHandMissing} degenerate=${c.invDegenerate}}"

    private fun fingersHist(c: CaptureCounters): String = c.fingersHist.joinToString("/")

    /** The once-per-second capture line. [second] is whole seconds since capture began. */
    fun sec(second: Int, c: CaptureCounters): String =
        "sec t=$second rx=${c.frames} nop=${c.nop} valid=${c.valid} invalid=${c.invalid} " +
            invBreakdown(c) +
            " vis_low_by{${perLandmark(c.vis.low)}} vis_empty_by{${perLandmark(c.vis.empty)}}" +
            " only_hip=${c.onlyHip} pres_empty=${c.vis.presEmptyTotal()}" +
            " hand{present=${c.handPresent}/${c.frames} open_ok=${c.handOpenOk}/${c.frames}" +
            " would_block=${c.validHandMissing + c.validOpenFail}/${c.valid} fingers=${fingersHist(c)}}"

    fun win(s: BaselineCalibrator.DebugSnapshot): String =
        "win valid=${s.validCount} win_size=${s.windowSize} span_ms=${s.spanMs} ratio=${f2(s.validRatio)} " +
            "stdev=${f1(s.stdev)} blocking=${Blockers.names(Blockers.of(s))} frames=${s.framesSeen} " +
            "inv_total=${s.invalidCounts.values.sum()} resets=${s.outlierResets}"

    fun outlier(attempt: Int, angle: Float, median: Float, droppedEntries: Int): String =
        "outlier_reset attempt=$attempt angle=${f1(angle)} median=${f1(median)} " +
            "delta=${f1(abs(angle - median))} dropped_entries=$droppedEntries"

    fun timeout(attempt: Int, s: BaselineCalibrator.DebugSnapshot, reason: BaselineCalibrator.FailureReason): String {
        val invalidTotal = s.invalidCounts.values.sum()
        val top = s.invalidCounts.maxByOrNull { it.value }
        val ratio = if (s.framesSeen == 0) 0f else invalidTotal.toFloat() / s.framesSeen
        return "timeout attempt=$attempt reason=${reason.name} path=${Blockers.timeoutPath(s).name} " +
            "frames=${s.framesSeen} inv_total=$invalidTotal inv_ratio=${f2(ratio)} " +
            "top=${top?.let { it.key.name + "(" + it.value + ")" } ?: "none"}"
    }

    fun begin(attempt: Int, exercise: String, arm: String): String =
        "cal_begin attempt=$attempt ex=$exercise arm=$arm"

    fun attempt(a: AttemptReport): String {
        val c = a.counters
        val sb = StringBuilder(640)
        sb.append("cal_attempt ex=").append(a.exercise)
            .append(" arm=").append(a.arm)
            .append(" attempt=").append(a.attempt)
            .append(" outcome=").append(a.outcome)
            .append(" reason=").append(a.reason)
            .append(" fallback=false")
            .append(" baseline=").append(opt1(a.baseline))
            .append(" elbow_angle=").append(opt1(a.elbowAngle))
            .append(" stdev=").append(opt1(a.stdev))
            .append(" win_samples=").append(a.windowSamples?.toString() ?: "n/a")
            .append(" peak_delta=").append(opt1(a.peakDelta))
            .append(" reset_delta=").append(opt1(a.resetDelta))
            .append(" valid=").append(c.valid)
            .append(" total=").append(c.frames)
            .append(" nop=").append(c.nop)
            .append(" t_capture_ms=").append(a.captureMs)
            .append(" vis{").append(visMinMean(c.vis)).append('}')
            .append(" pres{").append(presMinMean(c.vis)).append('}')
            .append(" vis_low_by{").append(perLandmark(c.vis.low)).append('}')
            .append(" vis_empty_by{").append(perLandmark(c.vis.empty)).append('}')
            .append(" only_hip=").append(c.onlyHip)
            .append(" pres_empty=").append(c.vis.presEmptyTotal())
            .append(" hand_present=").append(ratio(c.handPresent, c.frames))
            .append(" open_ok=").append(ratio(c.handOpenOk, c.frames))
            .append(" hand_would_block=").append(ratio(c.validHandMissing + c.validOpenFail, c.valid))
            .append(" hand_missing_on_valid=").append(ratio(c.validHandMissing, c.valid))
            .append(" hand_open_fail_on_valid=").append(ratio(c.validOpenFail, c.valid))
            .append(' ').append(invBreakdown(c))
            .append(" outlier_resets=").append(a.outlierResets)
            .append(" cls_mismatch=").append(c.mismatch)
            .append(" rom_min=").append(a.romMin?.let { f1(it.toFloat()) } ?: "n/a")
        return sb.toString()
    }

    /**
     * One line per second of rep frames: where the arm is against the calibrated thresholds, which zone it
     * was in, and which gate stopped frames (a gate that fails means the frame did not move the counter).
     */
    fun rep(w: RepWindow, exercise: String, arm: String, baseline: Float?, peak: Float?, reset: Float?): String {
        val sb = StringBuilder(200)
        sb.append("rep ex=").append(exercise).append(" arm=").append(arm)
            .append(" reps=").append(w.reps)
            .append(" frames=").append(w.frames)
            .append(" angle=").append(f1(w.angleLast)).append(" [").append(f1(w.angleMin)).append("..").append(f1(w.angleMax)).append(']')
            .append(" excursion=").append(f1(w.excursionLast)).append(" max=").append(f1(w.excursionMax))
            .append(" base=").append(opt1(baseline)).append(" peak_delta=").append(opt1(peak)).append(" reset_delta=").append(opt1(reset))
            .append(" zone=").append(w.zoneLast ?: "n/a")
            .append(" gate=").append(w.blockingGate ?: "none")
            .append(" gates{")
        var first = true
        for ((name, count) in w.gates) {
            if (!first) sb.append(' ')
            first = false
            sb.append(name).append('=').append(count)
        }
        return sb.append('}').toString()
    }

    fun fallback(exercise: String, arm: String, attemptsFailed: Int): String =
        "cal_fallback outcome=FALLBACK_STANDARD attempts_failed=$attemptsFailed fallback=true ex=$exercise arm=$arm"

    fun session(
        exercise: String,
        arm: String,
        romMin: Double?,
        device: String,
        api: Int,
        lens: String,
        resolution: String,
        poseModel: String,
        handModel: String,
        activeDelegate: String,
        fallbackReason: String,
        build: String,
        thermal: String
    ): String =
        "session ex=$exercise arm=$arm rom_min=${romMin?.let { f1(it.toFloat()) } ?: "n/a"} " +
            "device=${device.replace(' ', '_')} api=$api lens=$lens res=$resolution " +
            "pose_model=$poseModel hand_model=$handModel active_delegate=$activeDelegate " +
            "fallback_reason=$fallbackReason build=$build thermal=$thermal"

    /** One-off dump of the visibility/presence of the gated landmarks. NaN prints as EMPTY. */
    fun probe(indices: IntArray, vis: FloatArray, pres: FloatArray): String {
        val sb = StringBuilder("probe")
        for (i in indices.indices) {
            sb.append(" lm").append(indices[i]).append("{vis=").append(visOrEmpty(vis[i]))
                .append(" pres=").append(visOrEmpty(pres[i])).append('}')
        }
        return sb.toString()
    }

    fun overlay(r: LiveReadout): String {
        val sb = StringBuilder(160)
        if (r.capturing) {
            sb.append("CAL win ").append(r.validInWindow).append('/').append(r.windowSize)
                .append(" span ").append(r.spanMs).append("ms blk=").append(Blockers.names(r.blockers))
                .append(" resets ").append(r.resets).append('\n')
        }
        sb.append("pose ").append(f1(r.poseFps)).append("fps ").append(r.poseLatP50).append("ms | hand ")
            .append(f1(r.handFps)).append("fps ").append(r.handLatP50).append("ms | ").append(r.thermal).append('\n')
        sb.append("vis ")
        val vis = floatArrayOf(r.vis0, r.vis1, r.vis2, r.vis3)
        for (slot in 0 until Slots.COUNT) {
            if (slot > 0) sb.append(' ')
            sb.append(Slots.NAMES[slot]).append(' ').append(if (vis[slot].isNaN()) "EMPTY" else f2(vis[slot]))
        }
        sb.append("\nhand ").append(if (r.handPresent) "yes f=" + r.fingers else "no")
        return sb.toString()
    }

    fun thermalName(status: Int): String = when (status) {
        0 -> "NONE"
        1 -> "LIGHT"
        2 -> "MODERATE"
        3 -> "SEVERE"
        4 -> "CRITICAL"
        5 -> "EMERGENCY"
        6 -> "SHUTDOWN"
        else -> "UNKNOWN"
    }
}
