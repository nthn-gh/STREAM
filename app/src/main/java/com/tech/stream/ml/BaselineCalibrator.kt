package com.tech.stream.ml

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Collects a short "hold still" window of joint-angle samples and turns it into a
 * baseline. Pure Kotlin (no Android dependencies) so it can be unit-tested directly.
 *
 * Callers feed it one observation per camera frame ([onValid] / [onInvalid]) plus a
 * periodic [onTick] so the timeout still fires when no frames arrive at all. All
 * timestamps are caller-supplied milliseconds on a single monotonic clock.
 */
class BaselineCalibrator(private val config: Config = Config()) {

    data class Config(
        val windowMs: Long = 2_500L,
        val minSpanMs: Long = 2_000L,
        val minValidSamples: Int = 12,
        val minValidRatio: Float = 0.8f,
        val maxStdevDegrees: Float = 5f,
        val outlierDegrees: Float = 10f,
        val timeoutMs: Long = 15_000L
    )

    /**
     * Why frames or the attempt failed. [HIP_NOT_VISIBLE] is a **label** for "the hip was the only required
     * landmark that was not visible": a frame with it is invalid exactly like [ARM_NOT_VISIBLE] (same window,
     * same counts, same timeout); only the sentence the patient reads differs.
     */
    enum class FailureReason { ARM_NOT_VISIBLE, HIP_NOT_VISIBLE, HAND_NOT_VISIBLE, NOT_STABLE }

    data class Sample(
        val timestampMs: Long,
        val angle: Float,
        val elbowAngle: Float,
        val elbowHipOffset: Float,
        val torsoLength: Float
    )

    data class Measurement(
        val angle: Float,
        val elbowAngle: Float,
        val elbowHipOffset: Float,
        val torsoLength: Float,
        val angleStdev: Float,
        val sampleCount: Int
    )

    sealed interface Status {
        data object Collecting : Status
        data class Done(val measurement: Measurement) : Status
        data class TimedOut(val reason: FailureReason) : Status
    }

    /** Read-only view of the sliding window, for the debug instrumentation. */
    data class DebugSnapshot(
        val validCount: Int,
        val windowSize: Int,
        val spanMs: Long,
        val validRatio: Float,
        val stdev: Float,
        val framesSeen: Int,
        val invalidCounts: Map<FailureReason, Int>,
        val outlierResets: Int,
        val minValidSamples: Int,
        val minSpanMs: Long,
        val minValidRatio: Float,
        val maxStdevDegrees: Float
    )

    /** Debug-only observer. Null (and therefore inert) unless a debug build attaches one. */
    interface DebugListener {
        fun onOutlierReset(angle: Float, median: Float, droppedEntries: Int)
        fun onTimeout(snapshot: DebugSnapshot, reason: FailureReason)
    }

    private class Entry(val timestampMs: Long, val sample: Sample?)

    private val window = ArrayList<Entry>()
    private var startedAtMs: Long? = null
    private var lastTimestampMs: Long = 0L
    private var framesSeen = 0
    private val invalidCounts = HashMap<FailureReason, Int>()
    private var finished: Status? = null
    private var outlierResets = 0

    @Volatile
    var debugListener: DebugListener? = null

    @Synchronized
    fun begin(nowMs: Long) {
        window.clear()
        invalidCounts.clear()
        framesSeen = 0
        outlierResets = 0
        startedAtMs = nowMs
        lastTimestampMs = nowMs
        finished = null
    }

    @Synchronized
    fun onValid(sample: Sample): Status {
        finished?.let { return it }
        val start = startedAtMs ?: return Status.Collecting
        lastTimestampMs = sample.timestampMs
        framesSeen++

        val validAngles = window.mapNotNull { it.sample?.angle }
        if (validAngles.size >= MIN_SAMPLES_FOR_OUTLIER_CHECK &&
            abs(sample.angle - median(validAngles)) > config.outlierDegrees
        ) {
            debugListener?.onOutlierReset(sample.angle, median(validAngles), window.size)
            outlierResets++
            window.clear()
        }
        window.add(Entry(sample.timestampMs, sample))
        evict(sample.timestampMs)

        evaluate()?.let { return finish(Status.Done(it)) }
        return checkTimeout(start, sample.timestampMs)
    }

    @Synchronized
    fun onInvalid(timestampMs: Long, reason: FailureReason): Status {
        finished?.let { return it }
        val start = startedAtMs ?: return Status.Collecting
        lastTimestampMs = timestampMs
        framesSeen++
        invalidCounts[reason] = (invalidCounts[reason] ?: 0) + 1
        window.add(Entry(timestampMs, null))
        evict(timestampMs)
        return checkTimeout(start, timestampMs)
    }

    @Synchronized
    fun onTick(nowMs: Long): Status {
        finished?.let { return it }
        val start = startedAtMs ?: return Status.Collecting
        lastTimestampMs = nowMs
        evict(nowMs)
        return checkTimeout(start, nowMs)
    }

    /** 0..1 progress toward the minimum hold span, for a progress ring. */
    @Synchronized
    fun progress(): Float {
        val valid = window.filter { it.sample != null }
        if (valid.isEmpty()) return 0f
        val span = valid.last().timestampMs - valid.first().timestampMs
        return (span.toFloat() / config.minSpanMs).coerceIn(0f, 1f)
    }

    /** Window internals as the success check sees them; read-only, for the debug instrumentation. */
    @Synchronized
    fun debugSnapshot(): DebugSnapshot {
        val valid = window.mapNotNull { it.sample }
        return DebugSnapshot(
            validCount = valid.size,
            windowSize = window.size,
            spanMs = if (window.isEmpty()) 0L else window.last().timestampMs - window.first().timestampMs,
            validRatio = if (window.isEmpty()) 0f else valid.size.toFloat() / window.size,
            stdev = stdev(valid.map { it.angle }),
            framesSeen = framesSeen,
            invalidCounts = HashMap(invalidCounts),
            outlierResets = outlierResets,
            minValidSamples = config.minValidSamples,
            minSpanMs = config.minSpanMs,
            minValidRatio = config.minValidRatio,
            maxStdevDegrees = config.maxStdevDegrees
        )
    }

    private fun evict(nowMs: Long) {
        window.removeAll { nowMs - it.timestampMs > config.windowMs }
    }

    private fun finish(status: Status): Status {
        finished = status
        return status
    }

    private fun checkTimeout(startMs: Long, nowMs: Long): Status {
        if (nowMs - startMs < config.timeoutMs) return Status.Collecting
        val reason = diagnose()
        debugListener?.onTimeout(debugSnapshot(), reason)
        return finish(Status.TimedOut(reason))
    }

    private fun diagnose(): FailureReason {
        if (framesSeen == 0) return FailureReason.ARM_NOT_VISIBLE
        val invalidTotal = invalidCounts.values.sum()
        if (invalidTotal.toFloat() / framesSeen >= 1f - config.minValidRatio) {
            return invalidCounts.maxByOrNull { it.value }?.key ?: FailureReason.ARM_NOT_VISIBLE
        }
        return FailureReason.NOT_STABLE
    }

    private fun evaluate(): Measurement? {
        val valid = window.mapNotNull { it.sample }
        if (valid.size < config.minValidSamples) return null
        if (window.last().timestampMs - window.first().timestampMs < config.minSpanMs) return null
        if (valid.size.toFloat() / window.size < config.minValidRatio) return null

        val angles = valid.map { it.angle }
        val stdev = stdev(angles)
        if (stdev > config.maxStdevDegrees) return null

        return Measurement(
            angle = median(angles),
            elbowAngle = median(valid.map { it.elbowAngle }),
            elbowHipOffset = median(valid.map { it.elbowHipOffset }),
            torsoLength = median(valid.map { it.torsoLength }),
            angleStdev = stdev,
            sampleCount = valid.size
        )
    }

    companion object {
        private const val MIN_SAMPLES_FOR_OUTLIER_CHECK = 3

        internal fun median(values: List<Float>): Float {
            val sorted = values.sorted()
            val mid = sorted.size / 2
            return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2f
        }

        internal fun stdev(values: List<Float>): Float {
            if (values.size < 2) return 0f
            val mean = values.sum() / values.size
            val variance = values.sumOf { ((it - mean) * (it - mean)).toDouble() } / values.size
            return sqrt(variance).toFloat()
        }
    }
}
