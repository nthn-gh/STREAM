package com.tech.stream.debug

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.tech.stream.BuildConfig
import com.tech.stream.ml.BaselineCalibrator
import com.tech.stream.ml.RepCounter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/**
 * Debug-only calibration / pipeline telemetry (logcat tag `STREAM_CAL`). The release source set has an
 * empty twin of this object, so none of this ships. Every entry point is also gated on
 * [BuildConfig.DEBUG].
 *
 * Per-frame entry points only bump counters and ring buffers under [lock]; every string is built on a
 * tick or an event. Lock order: this object's [lock] may be taken while the calibrator's monitor is held
 * (via [CalibratorListener]), so nothing here calls into the calibrator while holding [lock].
 */
object StreamCal {

    private const val TAG = "STREAM_CAL"
    private const val TICK_MS = 250L
    private const val TICKS_PER_SEC = 4
    private const val TICKS_PER_PERF = 8
    private const val IDLE_TICKS_BEFORE_STOP = 120 // 30 s without a single hook call

    private val PROBE_INDICES = intArrayOf(11, 12, 13, 14, 15, 16, 23, 24)

    private val lock = Any()
    private val handler = Handler(Looper.getMainLooper())

    private val perf = PerfAggregator()
    private val sec = CaptureCounters()
    private val att = CaptureCounters()
    private val repAgg = RepAggregator()
    // The pose listener calls onPoseResult, then processes that frame on the same thread.
    private class PoseFrameStamp(var submittedMs: Long = -1L)
    private val poseFrame = ThreadLocal.withInitial { PoseFrameStamp() }
    private var repBaseline: Float? = null
    private var repPeak: Float? = null
    private var repReset: Float? = null

    private val _overlayEnabled = MutableStateFlow(false)
    val overlayEnabled: StateFlow<Boolean> = _overlayEnabled.asStateFlow()
    private val _live = MutableStateFlow(LiveReadout())
    val live: StateFlow<LiveReadout> = _live.asStateFlow()

    // ---- session state (all guarded by lock) ----
    private var appContext: Context? = null
    private var exType: RepCounter.ExerciseType? = null
    private var armName = "unassigned"
    private var romMin: Double? = null
    private var sessionActive = false
    private var attempt = 0
    private var attemptId = 0
    private var sessionLineDone = false
    private var probeDone = false
    private var poseModel = "unknown"
    private var handModel = "unknown"
    private var activePoseDelegate = "unknown"
    private var poseFallbackReason = "none"
    private var poseInitMs: Long? = null
    private var poseInitFinishedMs: Long? = null
    private var firstPoseResultDone = false
    private var lens = "unknown"
    private var resolution = "unknown"
    @Volatile private var resolutionKnown = false

    // ---- capture state ----
    private var capturing = false
    private var captureStartMs = 0L
    private var calibratorRef: BaselineCalibrator? = null
    private var captureTick = 0
    private var secondsInCapture = 0

    // ---- tick state ----
    private var tickRunning = false
    private var tickCount = 0
    private var idleTicks = 0
    private var activitySinceTick = false
    private var perfWindowStartMs = 0L
    private var lastPoseFps = 0f
    private var lastHandFps = 0f
    private var lastPoseP50 = 0L
    private var lastHandP50 = 0L
    private var lastThermal = "?"

    // Latest per-frame values for the readout; written under lock, no allocation.
    private val liveVis = FloatArray(Slots.COUNT) { Float.NaN }
    private var liveHandPresent = false
    private var liveFingers = 0

    // Reusable scratch for the per-frame landmark read.
    private val scratchVis = FloatArray(Slots.COUNT)
    private val scratchPres = FloatArray(Slots.COUNT)
    private val probeVis = FloatArray(PROBE_INDICES.size)
    private val probePres = FloatArray(PROBE_INDICES.size)

    private val listener = CalibratorListener()

    private val tick = object : Runnable {
        override fun run() {
            onTick()
        }
    }

    private fun on(): Boolean = BuildConfig.DEBUG

    private fun emit(line: String) {
        Log.d(TAG, line)
    }

    // ---------------------------------------------------------------- session

    fun onSessionStart(
        context: Context,
        type: RepCounter.ExerciseType?,
        arm: RepCounter.ArmSide?,
        romMinDegrees: Double?
    ) {
        if (!on()) return
        synchronized(lock) {
            appContext = context.applicationContext
            repAgg.clear() // the last second of the previous session must not be printed in this one
            repBaseline = null
            repPeak = null
            repReset = null
            exType = type
            armName = arm?.name ?: "unassigned"
            romMin = romMinDegrees
            sessionActive = true
            attempt = 0
            sessionLineDone = false
            probeDone = false
            resolutionKnown = false
            activePoseDelegate = "unknown"
            poseFallbackReason = "none"
            poseInitMs = null
            poseInitFinishedMs = null
            firstPoseResultDone = false
            capturing = false
            calibratorRef = null
            perf.resetSession()
            perfWindowStartMs = SystemClock.uptimeMillis()
            tickCount = 0
            sec.reset()
            att.reset()
            activitySinceTick = true
            ensureTickLocked()
        }
    }

    fun onSessionEnd() {
        if (!on()) return
        synchronized(lock) {
            if (!sessionActive) return
            if (resolutionKnown) emitSessionLineLocked()
            perf.poseSessionSummary()?.let { emit(CalFormat.poseSessionPerf(it)) }
            sessionActive = false
            capturing = false
            calibratorRef = null
            handler.removeCallbacks(tick)
            tickRunning = false
        }
    }

    fun onModelInit(kind: String, modelAsset: String) {
        if (!on()) return
        synchronized(lock) {
            when (kind) {
                "pose" -> poseModel = modelAsset
                "hand" -> handModel = modelAsset
                "pose_delegate" -> activePoseDelegate = modelAsset
                "pose_fallback_reason" -> poseFallbackReason = modelAsset
                "pose_init_ms" -> poseInitMs = modelAsset.toLongOrNull()
                "pose_init_finished_ms" -> poseInitFinishedMs = modelAsset.toLongOrNull()
            }
        }
    }

    /**
     * Lens facing of the camera the given selector resolves to among the available cameras. The Screen passes
     * the same selector it binds with (CameraSelector.DEFAULT_FRONT_CAMERA).
     */
    fun onCameraSelector(selector: CameraSelector, availableCameras: List<CameraInfo>) {
        if (!on()) return
        val facing = try {
            selector.filter(availableCameras).firstOrNull()?.lensFacing ?: -1
        } catch (ignored: Exception) {
            -1
        }
        synchronized(lock) {
            lens = when (facing) {
                CameraSelector.LENS_FACING_FRONT -> "front"
                CameraSelector.LENS_FACING_BACK -> "back"
                CameraSelector.LENS_FACING_EXTERNAL -> "external"
                else -> "unknown"
            }
        }
    }

    /** First ImageProxy of a session records the real analysis resolution. */
    fun onFrameInfo(width: Int, height: Int, rotationDegrees: Int) {
        if (!on() || resolutionKnown) return
        synchronized(lock) {
            if (!sessionActive || resolutionKnown) return
            resolution = width.toString() + "x" + height + " rot=" + rotationDegrees
            resolutionKnown = true
        }
    }

    private fun emitSessionLineLocked() {
        if (sessionLineDone || !sessionActive) return
        sessionLineDone = true
        emit(
            CalFormat.session(
                exercise = exType?.name ?: "UNTRACKED",
                arm = armName,
                romMin = romMin,
                device = Build.MODEL ?: "unknown",
                api = Build.VERSION.SDK_INT,
                lens = lens,
                resolution = resolution,
                poseModel = poseModel,
                handModel = handModel,
                activeDelegate = activePoseDelegate,
                fallbackReason = poseFallbackReason,
                build = BuildConfig.BUILD_TYPE,
                thermal = thermalNameLocked()
            )
        )
    }

    private fun thermalNameLocked(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "n/a(api<29)"
        val power = appContext?.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return "unknown"
        return CalFormat.thermalName(power.currentThermalStatus)
    }

    // ---------------------------------------------------------------- per-frame pipeline counters

    fun nanoTime(): Long = if (on()) System.nanoTime() else 0L

    fun onPrep(convertNs: Long, rotateNs: Long) {
        if (!on()) return
        synchronized(lock) {
            if (!sessionActive) return
            perf.onPrep(convertNs, rotateNs)
            activitySinceTick = true
        }
    }

    fun onSubmit() {
        if (!on()) return
        synchronized(lock) {
            if (!sessionActive) return
            perf.onSubmit(SystemClock.uptimeMillis())
            activitySinceTick = true
            ensureTickLocked()
        }
    }

    fun onPoseResult(result: PoseLandmarkerResult) {
        if (!on()) return
        val now = SystemClock.uptimeMillis()
        val resultTimestampMs = result.timestampMs()
        poseFrame.get()?.submittedMs = resultTimestampMs
        val landmarks = result.landmarks()
        val person = landmarks.firstOrNull()?.isNotEmpty() == true
        synchronized(lock) {
            if (!sessionActive) return
            if (!sessionLineDone && resolutionKnown) {
                emitSessionLineLocked()
            }
            if (!firstPoseResultDone) {
                firstPoseResultDone = true
                val afterInitMs = poseInitFinishedMs?.let { now - it }?.takeIf { it >= 0L }
                emit("pose_first_result init_ms=${poseInitMs ?: "n/a"} after_init_ms=${afterInitMs ?: "n/a"} delegate=$activePoseDelegate fallback_reason=$poseFallbackReason")
            }
            perf.onPoseResult(now, resultTimestampMs, person)
            activitySinceTick = true
            if (!person) {
                if (capturing) sec.nop++
            } else if (!probeDone && sessionActive) {
                probeDone = true
                for (i in PROBE_INDICES.indices) {
                    val pose = landmarks[0]
                    if (PROBE_INDICES[i] >= pose.size) {
                        probeVis[i] = Float.NaN
                        probePres[i] = Float.NaN
                    } else {
                        val lm = pose[PROBE_INDICES[i]]
                        probeVis[i] = if (lm.visibility().isPresent) lm.visibility().get() else Float.NaN
                        probePres[i] = if (lm.presence().isPresent) lm.presence().get() else Float.NaN
                    }
                }
                emit(CalFormat.probe(PROBE_INDICES, probeVis, probePres))
            }
        }
    }

    fun onHandResult(result: HandLandmarkerResult) {
        if (!on()) return
        val now = SystemClock.uptimeMillis()
        synchronized(lock) {
            if (!sessionActive) return
            perf.onHandResult(now, result.timestampMs())
            activitySinceTick = true
        }
    }

    // ---------------------------------------------------------------- calibration

    fun onAttemptStart() {
        if (!on()) return
        synchronized(lock) {
            attempt++
            attemptId++
            capturing = false
            calibratorRef = null
            sec.reset()
            att.reset()
            activitySinceTick = true
            emit(CalFormat.begin(attempt, exType?.name ?: "UNTRACKED", armName))
        }
    }

    fun onCaptureBegin(calibrator: BaselineCalibrator, nowMs: Long) {
        if (!on()) return
        calibrator.debugListener = listener
        synchronized(lock) {
            capturing = true
            captureStartMs = nowMs
            calibratorRef = calibrator
            captureTick = 0
            secondsInCapture = 0
            sec.reset()
            att.reset()
            activitySinceTick = true
            ensureTickLocked()
        }
    }

    /**
     * Called once per calibration frame (a pose callback that found a person), right after
     * RepCounter.observeForCalibration. Reads visibility/presence of the four gated landmarks of the arm
     * RepCounter picked, plus the tracked hand, into counters. No allocation beyond RepCounter's own
     * finger-angle maths.
     */
    fun onCalibrationFrame(
        poseLandmarks: List<NormalizedLandmark>,
        handResult: HandLandmarkerResult?,
        observation: RepCounter.CalibrationObservation,
        counter: RepCounter
    ) {
        if (!on()) return
        synchronized(lock) {
            if (!capturing) return
            val type = exType ?: return
            val arm = counter.activeArm ?: return
            val indices = if (arm == RepCounter.ArmSide.LEFT) Slots.LEFT_INDICES else Slots.RIGHT_INDICES

            var missing = false
            for (slot in 0 until Slots.COUNT) {
                if (indices[slot] >= poseLandmarks.size) {
                    missing = true
                    scratchVis[slot] = Float.NaN
                    scratchPres[slot] = Float.NaN
                } else {
                    val lm = poseLandmarks[indices[slot]]
                    val vis = lm.visibility()
                    val pres = lm.presence()
                    scratchVis[slot] = if (vis.isPresent) vis.get() else Float.NaN
                    scratchPres[slot] = if (pres.isPresent) pres.get() else Float.NaN
                }
            }

            // Tracked hand = the one nearest the pose wrist. RepCounter.selectTrackedHand prefers a hand
            // within 0.25 and otherwise falls back to the nearest, which is the nearest overall either way.
            var handPresent = false
            var fingers = 0
            if (!missing && handResult != null) {
                val wrist = poseLandmarks[indices[Slots.WRIST]]
                val hands = handResult.landmarks()
                var best = -1
                var bestDistance = Float.MAX_VALUE
                var i = 0
                while (i < hands.size) {
                    val hand = hands[i]
                    if (hand.size >= 21) { // RepCounter.toHandPose drops hands with fewer than 21 landmarks
                        val dx = hand[0].x() - wrist.x()
                        val dy = hand[0].y() - wrist.y()
                        val d = sqrt(dx * dx + dy * dy)
                        if (d < bestDistance) {
                            bestDistance = d
                            best = i
                        }
                    }
                    i++
                }
                if (best >= 0) {
                    handPresent = true
                    fingers = counter.countExtendedFingers(hands[best])
                }
            }

            val invalid = observation as? RepCounter.CalibrationObservation.Invalid
            sec.recordFrame(
                type = type,
                visValues = scratchVis,
                presValues = scratchPres,
                landmarkMissing = missing,
                observationValid = observation is RepCounter.CalibrationObservation.Valid,
                observationIsHandReason = invalid?.reason == BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE,
                handPresent = handPresent,
                fingers = fingers,
                threshold = RepCounter.MIN_LANDMARK_VISIBILITY
            )
            for (slot in 0 until Slots.COUNT) liveVis[slot] = scratchVis[slot]
            liveHandPresent = handPresent
            liveFingers = fingers
            activitySinceTick = true
        }
    }

    /**
     * Called for every frame the rep counter processes (after calibration). Only adds to a counter; the
     * line is written once a second from the tick. Reads what the counter already decided, changes nothing.
     */
    fun onRepFrame(result: RepCounter.RepResult, counter: RepCounter) {
        if (!on()) return
        // The caller invokes this after the completed count is published in UI state.
        val uiStateMs = if (result.repCompleted) SystemClock.uptimeMillis() else null
        synchronized(lock) {
            if (!sessionActive) return
            if (uiStateMs != null) {
                val submittedMs = poseFrame.get()?.submittedMs?.takeIf { it >= 0L }
                emit(CalFormat.repComplete(result.repCount, submittedMs, uiStateMs))
            }
            repAgg.add(result.angle, result.excursion, result.zone, result.gate, result.repCount, result.advisoryGates)
            repBaseline = counter.baselineAngle
            repPeak = counter.currentThresholds()?.peakDelta
            repReset = counter.currentThresholds()?.resetDelta
            activitySinceTick = true
            ensureTickLocked()
        }
    }

    fun onAttemptDone(measurement: BaselineCalibrator.Measurement, thresholds: RepCounter.Thresholds?) {
        if (!on()) return
        finishAttempt(
            outcome = "DONE",
            reason = "OK",
            measurement = measurement,
            peak = thresholds?.peakDelta,
            reset = thresholds?.resetDelta
        )
    }

    fun onAttemptRejected(message: String, measurement: BaselineCalibrator.Measurement) {
        if (!on()) return
        finishAttempt(outcome = "FAILED", reason = "REJECTED:$message", measurement = measurement, peak = null, reset = null)
    }

    fun onAttemptTimedOut(reason: BaselineCalibrator.FailureReason) {
        if (!on()) return
        finishAttempt(outcome = "FAILED", reason = "TIMEOUT_" + reason.name, measurement = null, peak = null, reset = null)
    }

    private fun finishAttempt(
        outcome: String,
        reason: String,
        measurement: BaselineCalibrator.Measurement?,
        peak: Float?,
        reset: Float?
    ) {
        // Snapshot first, outside our lock: the calibrator's monitor is never taken while holding it.
        val calibrator = synchronized(lock) { calibratorRef }
        val snapshot = calibrator?.debugSnapshot()
        val now = SystemClock.uptimeMillis()
        synchronized(lock) {
            if (!capturing) return
            att.absorb(sec)
            sec.reset()
            emit(
                CalFormat.attempt(
                    AttemptReport(
                        exercise = exType?.name ?: "UNTRACKED",
                        arm = armName,
                        attempt = attempt,
                        outcome = outcome,
                        reason = reason,
                        baseline = measurement?.angle,
                        elbowAngle = measurement?.elbowAngle,
                        stdev = measurement?.angleStdev,
                        windowSamples = measurement?.sampleCount,
                        peakDelta = peak,
                        resetDelta = reset,
                        captureMs = now - captureStartMs,
                        romMin = romMin,
                        outlierResets = snapshot?.outlierResets ?: 0,
                        counters = att
                    )
                )
            )
            capturing = false
            calibratorRef = null
        }
        calibrator?.debugListener = null
    }

    fun onFallbackChosen(failedAttempts: Int) {
        if (!on()) return
        synchronized(lock) {
            emit(CalFormat.fallback(exType?.name ?: "UNTRACKED", armName, failedAttempts))
        }
    }

    fun toggleOverlay() {
        if (!on()) return
        val enabled = !_overlayEnabled.value
        _overlayEnabled.value = enabled
        emit("overlay enabled=$enabled")
    }

    // ---------------------------------------------------------------- calibrator events

    private class CalibratorListener : BaselineCalibrator.DebugListener {
        override fun onOutlierReset(angle: Float, median: Float, droppedEntries: Int) {
            synchronized(lock) {
                if (capturing) emit(CalFormat.outlier(attempt, angle, median, droppedEntries))
            }
        }

        override fun onTimeout(snapshot: BaselineCalibrator.DebugSnapshot, reason: BaselineCalibrator.FailureReason) {
            synchronized(lock) {
                if (capturing) emit(CalFormat.timeout(attempt, snapshot, reason))
            }
        }
    }

    // ---------------------------------------------------------------- ticks

    private fun ensureTickLocked() {
        if (tickRunning || !sessionActive) return
        tickRunning = true
        perfWindowStartMs = SystemClock.uptimeMillis()
        tickCount = 0
        idleTicks = 0
        handler.postDelayed(tick, TICK_MS)
    }

    private fun onTick() {
        var calibrator: BaselineCalibrator? = null
        var wantSnapshot = false
        var doSecond = false
        var doPerf = false
        var overlayOn = false
        var id = 0
        synchronized(lock) {
            if (!sessionActive) {
                tickRunning = false
                return
            }
            tickCount++
            if (activitySinceTick) idleTicks = 0 else idleTicks++
            activitySinceTick = false
            if (idleTicks >= IDLE_TICKS_BEFORE_STOP) {
                tickRunning = false
                return
            }
            overlayOn = _overlayEnabled.value
            if (capturing) {
                captureTick++
                doSecond = captureTick % TICKS_PER_SEC == 0
                calibrator = calibratorRef
                id = attemptId
                wantSnapshot = doSecond || overlayOn
            }
            doPerf = tickCount % TICKS_PER_PERF == 0
        }

        val snapshot = if (wantSnapshot) calibrator?.debugSnapshot() else null

        synchronized(lock) {
            if (!sessionActive) return
            if (doSecond && capturing && id == attemptId) {
                secondsInCapture++
                att.absorb(sec)
                emit(CalFormat.sec(secondsInCapture, sec))
                if (snapshot != null) emit(CalFormat.win(snapshot))
                sec.reset()
            }
            if (doPerf) {
                val now = SystemClock.uptimeMillis()
                val window = perf.takeWindow(now - perfWindowStartMs)
                perfWindowStartMs = now
                lastPoseFps = window.poseFps
                lastHandFps = window.handFps
                lastPoseP50 = window.poseLat.p50
                lastHandP50 = window.handLat.p50
                lastThermal = thermalNameLocked()
                emit(CalFormat.perf(window, lastThermal))
            }
            if (tickCount % TICKS_PER_SEC == 0) {
                repAgg.take()?.let { emit(CalFormat.rep(it, exType?.name ?: "unknown", armName, repBaseline, repPeak, repReset)) }
            }
            if (overlayOn) publishLiveLocked(snapshot)
            if (sessionActive) handler.postDelayed(tick, TICK_MS) else tickRunning = false
        }
    }

    private fun publishLiveLocked(snapshot: BaselineCalibrator.DebugSnapshot?) {
        _live.value = LiveReadout(
            capturing = capturing && snapshot != null,
            validInWindow = snapshot?.validCount ?: 0,
            windowSize = snapshot?.windowSize ?: 0,
            spanMs = snapshot?.spanMs ?: 0L,
            blockers = snapshot?.let { Blockers.of(it) } ?: 0,
            resets = snapshot?.outlierResets ?: 0,
            poseFps = lastPoseFps,
            handFps = lastHandFps,
            poseLatP50 = lastPoseP50,
            handLatP50 = lastHandP50,
            vis0 = liveVis[0],
            vis1 = liveVis[1],
            vis2 = liveVis[2],
            vis3 = liveVis[3],
            handPresent = liveHandPresent,
            fingers = liveFingers,
            thermal = lastThermal
        )
    }
}
