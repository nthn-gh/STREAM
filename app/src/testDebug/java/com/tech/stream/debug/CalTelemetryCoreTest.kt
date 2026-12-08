package com.tech.stream.debug

import com.tech.stream.ml.BaselineCalibrator
import com.tech.stream.ml.RepCounter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalTelemetryCoreTest {

    // ------------------------------------------------------------------ SampleRing

    @Test
    fun `ring summarises nearest-rank percentiles`() {
        val ring = SampleRing(16)
        for (v in 1L..10L) ring.add(v)
        val s = ring.summary()
        assertEquals(10, s.n)
        assertEquals(5L, s.mean) // 55 / 10, integer
        assertEquals(5L, s.p50)
        assertEquals(10L, s.p95)
        assertEquals(10L, s.max)
    }

    @Test
    fun `ring overwrites the oldest and resets`() {
        val ring = SampleRing(4)
        for (v in 1L..6L) ring.add(v)
        val s = ring.summary()
        assertEquals(4, s.n)
        assertEquals(4L, s.p50) // window now holds 3,4,5,6
        assertEquals(6L, s.max)
        assertEquals(6, ring.total)
        ring.reset()
        assertEquals(SampleRing.Summary.EMPTY, ring.summary())
    }

    // ------------------------------------------------------------------ PerfAggregator

    @Test
    fun `perf window counts callbacks latency skew and resets`() {
        val perf = PerfAggregator()
        repeat(3) { perf.onSubmit(1_000L + it) }
        perf.onHandResult(nowMs = 1_060L, resultTs = 1_000L) // 60 ms hand latency
        perf.onPoseResult(nowMs = 1_090L, resultTs = 1_040L, hasPerson = true) // 50 ms, skew +40
        perf.onPoseResult(nowMs = 1_150L, resultTs = 1_100L, hasPerson = false) // no person, skew +100
        perf.onPrep(convertNs = 11_000_000L, rotateNs = 4_000_000L)

        val w = perf.takeWindow(2_000L)
        assertEquals(3, w.sub)
        assertEquals(2, w.poseCb)
        assertEquals(1, w.handCb)
        assertEquals(1, w.nop)
        assertEquals(50L, w.poseLat.max)
        assertEquals(60L, w.handLat.max)
        assertEquals(2, w.skewN)
        assertEquals(70L, w.skewSignedMean)
        assertEquals(100L, w.skewAbs.max)
        assertEquals(11_000L, w.convertUs.max)
        assertEquals(4_000L, w.rotateUs.max)

        val next = perf.takeWindow(2_000L)
        assertEquals(0, next.poseCb)
        assertEquals(0, next.skewN)
    }

    @Test
    fun `an implausible latency is counted not averaged`() {
        val perf = PerfAggregator()
        perf.onPoseResult(nowMs = 100L, resultTs = 500L, hasPerson = true) // result "from the future"
        perf.onPoseResult(nowMs = 100_000L, resultTs = 0L, hasPerson = true)
        val w = perf.takeWindow(2_000L)
        assertEquals(2, w.latencyAnomalies)
        assertEquals(SampleRing.Summary.EMPTY, w.poseLat)
    }

    @Test
    fun `session summary pools bounded latency samples across real perf windows`() {
        val perf = PerfAggregator(sessionSampleCapacity = 4)
        perf.onSubmit(1_000L)
        for (i in 1L..6L) {
            perf.onPoseResult(nowMs = 1_000L + 250L * i, resultTs = 1_000L + 240L * i, hasPerson = i != 6L)
            if (i == 2L) perf.takeWindow(500L)
        }
        perf.onPoseResult(nowMs = 3_000L, resultTs = 3_001L, hasPerson = true)
        assertEquals(
            "pose_perf_summary elapsed_ms=2000 pose_cb=7 pose_landmarks=6 fps_pose=3.5 fps_pose_landmarks=3.0 " +
                "lat_pose_ms{p50=40 p95=60 max=60} lat_used=4 lat_samples=6 lat_anomalies=1",
            CalFormat.poseSessionPerf(perf.poseSessionSummary()!!)
        )
        perf.resetSession()
        assertEquals(null, perf.poseSessionSummary())
        perf.onSubmit(4_000L)
        assertEquals(
            "pose_perf_summary elapsed_ms=0 pose_cb=0 pose_landmarks=0 fps_pose=0.0 fps_pose_landmarks=0.0 " +
                "lat_pose_ms{p50=n/a p95=n/a max=n/a} lat_used=0 lat_samples=0 lat_anomalies=0",
            CalFormat.poseSessionPerf(perf.poseSessionSummary()!!)
        )
    }

    // ------------------------------------------------------------------ CaptureCounters

    private val goodVis = floatArrayOf(0.9f, 0.9f, 0.9f, 0.9f)
    private val goodPres = floatArrayOf(1f, 1f, 1f, 1f)

    private fun CaptureCounters.frame(
        type: RepCounter.ExerciseType = RepCounter.ExerciseType.ELBOW_FLEXION,
        vis: FloatArray = goodVis,
        pres: FloatArray = goodPres,
        missing: Boolean = false,
        valid: Boolean = true,
        handReason: Boolean = false,
        hand: Boolean = true,
        fingers: Int = 5
    ) = recordFrame(type, vis, pres, missing, valid, handReason, hand, fingers, RepCounter.MIN_LANDMARK_VISIBILITY)

    @Test
    fun `a low hip alone is attributed to the hip`() {
        val c = CaptureCounters()
        c.frame(vis = floatArrayOf(0.9f, 0.9f, 0.9f, 0.1f), valid = false)
        assertEquals(1, c.invVisLow)
        assertEquals(1, c.vis.low[Slots.HIP])
        assertEquals(0, c.vis.low[Slots.WRIST])
        assertEquals(1, c.onlyHip)
        assertEquals(0, c.mismatch)
    }

    @Test
    fun `an empty Optional is counted apart from a low value and wins the attribution`() {
        val c = CaptureCounters()
        c.frame(vis = floatArrayOf(Float.NaN, 0.1f, 0.9f, 0.9f), valid = false)
        assertEquals(1, c.invVisEmpty)
        assertEquals(0, c.invVisLow)
        assertEquals(1, c.vis.empty[Slots.SHOULDER])
        assertEquals(0, c.vis.low[Slots.SHOULDER])
        assertEquals(1, c.vis.low[Slots.ELBOW])
        assertEquals(0, c.onlyHip)
    }

    @Test
    fun `presence is tracked but never gates`() {
        val c = CaptureCounters()
        c.frame(pres = floatArrayOf(Float.NaN, 0.2f, 1f, 1f))
        assertEquals(1, c.vis.presEmptyTotal())
        assertEquals(0.2f, c.vis.presMinOrNaN(Slots.ELBOW), 0f)
        assertEquals(1, c.valid)
    }

    @Test
    fun `wrist exercises only gate on elbow and wrist`() {
        val c = CaptureCounters()
        c.frame(
            type = RepCounter.ExerciseType.WRIST_BEND,
            vis = floatArrayOf(Float.NaN, 0.9f, 0.9f, 0.0f),
            valid = true
        )
        assertEquals(0, c.vis.empty[Slots.SHOULDER])
        assertEquals(0, c.vis.low[Slots.HIP])
        assertEquals(0, c.mismatch)
        assertEquals(1, c.valid)
    }

    @Test
    fun `invalid reasons follow RepCounter precedence`() {
        val c = CaptureCounters()
        c.frame(valid = false, missing = true, vis = floatArrayOf(Float.NaN, Float.NaN, Float.NaN, Float.NaN))
        c.frame(valid = false, handReason = true, hand = false)
        c.frame(valid = false) // everything visible but the angle was degenerate
        assertEquals(1, c.invLmMissing)
        assertEquals(1, c.invHandMissing)
        assertEquals(1, c.invDegenerate)
        assertEquals(3, c.invalid)
        assertEquals(0, c.vis.empty.sum())
    }

    @Test
    fun `disagreeing with RepCounter on a valid frame is flagged`() {
        val c = CaptureCounters()
        c.frame(valid = true, vis = floatArrayOf(0.9f, 0.9f, 0.9f, 0.1f))
        assertEquals(1, c.mismatch)
    }

    @Test
    fun `hand gate impact is counted on valid frames per exercise type`() {
        val c = CaptureCounters()
        c.frame(hand = false) // valid frame, no hand: would block
        c.frame(fingers = 2) // elbow needs 3: would block
        c.frame(fingers = 3) // passes for elbow
        assertEquals(3, c.valid)
        assertEquals(1, c.validHandMissing)
        assertEquals(1, c.validOpenFail)
        assertEquals(2, c.handPresent)
        assertEquals(1, c.handOpenOk)

        val shoulder = CaptureCounters()
        shoulder.frame(type = RepCounter.ExerciseType.SHOULDER_FLEXION, fingers = 3) // shoulder needs 4
        assertEquals(1, shoulder.validOpenFail)
        assertEquals(0, shoulder.handOpenOk)
    }

    @Test
    fun `every exercise type has a finger requirement and a required-slot answer`() {
        for (type in RepCounter.ExerciseType.values()) {
            assertTrue(HandGate.fingersRequired(type) in 3..5)
            assertTrue((0 until Slots.COUNT).any { Slots.isRequired(type, it) })
        }
    }

    @Test
    fun `absorb merges counters and vis stats`() {
        val a = CaptureCounters()
        val b = CaptureCounters()
        a.frame(vis = floatArrayOf(0.9f, 0.9f, 0.9f, 0.2f), valid = false)
        b.frame(vis = floatArrayOf(0.7f, 0.9f, 0.9f, 0.9f))
        a.absorb(b)
        assertEquals(2, a.frames)
        assertEquals(1, a.valid)
        assertEquals(0.7f, a.vis.minOrNaN(Slots.SHOULDER), 0f)
        assertEquals(0.8f, a.vis.mean(Slots.SHOULDER), 0.0001f)
        assertEquals(1, a.vis.low[Slots.HIP])
    }

    // ------------------------------------------------------------------ Blockers vs the real calibrator

    private fun sample(ts: Long, angle: Float) = BaselineCalibrator.Sample(
        timestampMs = ts, angle = angle, elbowAngle = 172f, elbowHipOffset = 0.02f, torsoLength = 0.4f
    )

    private class Recorder : BaselineCalibrator.DebugListener {
        val outliers = mutableListOf<Triple<Float, Float, Int>>()
        val timeouts = mutableListOf<Pair<BaselineCalibrator.DebugSnapshot, BaselineCalibrator.FailureReason>>()
        override fun onOutlierReset(angle: Float, median: Float, droppedEntries: Int) {
            outliers += Triple(angle, median, droppedEntries)
        }

        override fun onTimeout(snapshot: BaselineCalibrator.DebugSnapshot, reason: BaselineCalibrator.FailureReason) {
            timeouts += snapshot to reason
        }
    }

    @Test
    fun `no blockers exactly when the calibrator succeeds on a valid frame`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        var t = 0L
        var done = false
        var sawBlocked = false
        while (t <= 4_000L && !done) {
            val status = cal.onValid(sample(t, 170f))
            val mask = Blockers.of(cal.debugSnapshot())
            done = status is BaselineCalibrator.Status.Done
            assertEquals("t=$t mask=$mask", done, mask == 0)
            if (mask != 0) sawBlocked = true
            t += 100L
        }
        assertTrue(done)
        assertTrue(sawBlocked)
    }

    @Test
    fun `too few samples reports count and span`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        cal.onValid(sample(0L, 170f))
        cal.onValid(sample(500L, 170f))
        val mask = Blockers.of(cal.debugSnapshot())
        assertEquals(Blockers.COUNT or Blockers.SPAN, mask)
        assertEquals("[COUNT,SPAN]", Blockers.names(mask))
    }

    @Test
    fun `a drifting angle is blocked by stdev alone without any outlier reset`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        val recorder = Recorder().also { cal.debugListener = it }
        var status: BaselineCalibrator.Status = BaselineCalibrator.Status.Collecting
        // 0.9 deg/frame: at the 2 s mark the window is 18 degrees wide (stdev ~5.6) yet the newest
        // sample is under 10 degrees from the median, so only the stdev condition stands in the way.
        for (i in 0..20) {
            status = cal.onValid(sample(i * 100L, 140f + 0.9f * i))
        }
        assertTrue(status is BaselineCalibrator.Status.Collecting)
        assertEquals(Blockers.STDEV, Blockers.of(cal.debugSnapshot()))
        assertTrue(recorder.outliers.isEmpty())
    }

    @Test
    fun `alternating valid and invalid frames are blocked by ratio`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        for (i in 0..30) {
            val t = i * 100L
            if (i % 2 == 0) cal.onValid(sample(t, 170f)) else cal.onInvalid(t, BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE)
        }
        val mask = Blockers.of(cal.debugSnapshot())
        assertTrue(mask and Blockers.RATIO != 0)
    }

    @Test
    fun `an outlier reset reports the offending angle the median and the dropped entries`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        val recorder = Recorder().also { cal.debugListener = it }
        for (i in 0..10) cal.onValid(sample(i * 100L, 170f))
        cal.onValid(sample(1_100L, 140f))
        assertEquals(1, recorder.outliers.size)
        assertEquals(140f, recorder.outliers[0].first, 0f)
        assertEquals(170f, recorder.outliers[0].second, 0f)
        assertEquals(11, recorder.outliers[0].third)
        assertEquals(1, cal.debugSnapshot().outlierResets)
        assertEquals(1, cal.debugSnapshot().windowSize) // cleared, then the spike itself was added
    }

    @Test
    fun `begin clears the reset counter`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        for (i in 0..10) cal.onValid(sample(i * 100L, 170f))
        cal.onValid(sample(1_100L, 140f))
        cal.begin(5_000L)
        assertEquals(0, cal.debugSnapshot().outlierResets)
    }

    // ------------------------------------------------------------------ timeout path vs diagnose()

    @Test
    fun `timeout with no frames at all`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        val recorder = Recorder().also { cal.debugListener = it }
        val status = cal.onTick(15_000L) as BaselineCalibrator.Status.TimedOut
        val (snapshot, reason) = recorder.timeouts.single()
        assertEquals(status.reason, reason)
        assertEquals(Blockers.TimeoutPath.NO_FRAMES, Blockers.timeoutPath(snapshot))
        assertEquals(reason, Blockers.timeoutReason(snapshot))
    }

    @Test
    fun `timeout dominated by invalid frames`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        val recorder = Recorder().also { cal.debugListener = it }
        var t = 0L
        while (cal.onInvalid(t, BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE) is BaselineCalibrator.Status.Collecting) t += 100L
        val (snapshot, reason) = recorder.timeouts.single()
        assertEquals(BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE, reason)
        assertEquals(Blockers.TimeoutPath.INVALID_RATIO, Blockers.timeoutPath(snapshot))
        assertEquals(reason, Blockers.timeoutReason(snapshot))
    }

    @Test
    fun `timeout with plenty of valid frames that never settle`() {
        val cal = BaselineCalibrator().apply { begin(0L) }
        val recorder = Recorder().also { cal.debugListener = it }
        var t = 0L
        var i = 0
        // Three evenly spread levels 9 degrees apart: stdev ~7, never more than 10 from the median.
        while (cal.onValid(sample(t, 150f + 9f * (i % 3))) is BaselineCalibrator.Status.Collecting) {
            t += 100L
            i++
        }
        val (snapshot, reason) = recorder.timeouts.single()
        assertEquals(BaselineCalibrator.FailureReason.NOT_STABLE, reason)
        assertEquals(Blockers.TimeoutPath.STABLE_NOT_STABLE, Blockers.timeoutPath(snapshot))
        assertEquals(reason, Blockers.timeoutReason(snapshot))
        assertEquals(0, snapshot.outlierResets)
    }

    // ------------------------------------------------------------------ formats (golden)

    private fun snapshot(
        valid: Int = 9,
        size: Int = 12,
        span: Long = 1_480L,
        ratio: Float = 0.75f,
        stdev: Float = 3.1f,
        frames: Int = 34,
        invalid: Map<BaselineCalibrator.FailureReason, Int> = mapOf(BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE to 7),
        resets: Int = 0
    ) = BaselineCalibrator.DebugSnapshot(
        validCount = valid, windowSize = size, spanMs = span, validRatio = ratio, stdev = stdev,
        framesSeen = frames, invalidCounts = invalid, outlierResets = resets,
        minValidSamples = 12, minSpanMs = 2_000L, minValidRatio = 0.8f, maxStdevDegrees = 5f
    )

    @Test
    fun `win line`() {
        assertEquals(
            "win valid=9 win_size=12 span_ms=1480 ratio=0.75 stdev=3.1 blocking=[COUNT,SPAN,RATIO] frames=34 inv_total=7 resets=0",
            CalFormat.win(snapshot())
        )
    }

    @Test
    fun `win line with nothing blocking`() {
        val line = CalFormat.win(snapshot(valid = 20, size = 22, span = 2_100L, ratio = 0.91f, stdev = 1.2f, invalid = emptyMap()))
        assertTrue(line, line.contains("blocking=[]"))
    }

    @Test
    fun `outlier line`() {
        assertEquals(
            "outlier_reset attempt=1 angle=151.2 median=171.8 delta=20.6 dropped_entries=11",
            CalFormat.outlier(1, 151.2f, 171.8f, 11)
        )
    }

    @Test
    fun `timeout line`() {
        val s = snapshot(frames = 190, invalid = mapOf(BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE to 171))
        assertEquals(
            "timeout attempt=1 reason=ARM_NOT_VISIBLE path=INVALID_RATIO frames=190 inv_total=171 inv_ratio=0.90 top=ARM_NOT_VISIBLE(171)",
            CalFormat.timeout(1, s, BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE)
        )
    }

    @Test
    fun `timeout line with no frames`() {
        val s = snapshot(frames = 0, invalid = emptyMap())
        assertEquals(
            "timeout attempt=2 reason=ARM_NOT_VISIBLE path=NO_FRAMES frames=0 inv_total=0 inv_ratio=0.00 top=none",
            CalFormat.timeout(2, s, BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE)
        )
    }

    @Test
    fun `perf line`() {
        fun s(n: Int, mean: Long, p50: Long, p95: Long, max: Long) = SampleRing.Summary(n, mean, p50, p95, max)
        val w = PerfWindow(
            windowMs = 2_500L, sub = 31, poseCb = 24, handCb = 19, nop = 2, latencyAnomalies = 0,
            poseLat = s(24, 50, 48, 92, 110), handLat = s(19, 60, 61, 130, 150),
            skewAbs = s(10, 15, 14, 40, 61), skewSignedMean = 9, skewN = 10,
            convertUs = s(24, 11_000, 11_000, 15_000, 19_000), rotateUs = s(24, 4_000, 4_000, 6_000, 9_000)
        )
        assertEquals(
            "perf win_ms=2500 sub=31 pose_cb=24 hand_cb=19 nop=2 drop_pose=7 drop_hand=12 " +
                "fps_pose=9.6 fps_pose_landmarks=8.8 fps_hand=7.6 " +
                "lat_pose_ms{p50=48 p95=92 max=110} lat_hand_ms{p50=61 p95=130 max=150} " +
                "skew_ms{abs_p50=14 abs_max=61 signed_mean=+9 n=10} " +
                "prep_ms{convert_p50=11.0 convert_max=19.0 rotate_p50=4.0 rotate_max=9.0} thermal=NONE",
            CalFormat.perf(w, "NONE")
        )
        val anomalous = CalFormat.perf(w.copy(latencyAnomalies = 3), "LIGHT")
        assertTrue(anomalous, anomalous.contains(" lat_anomalies=3 thermal=LIGHT"))
    }

    @Test
    fun `rep complete reports the delay from the pose frame to UI state publish`() {
        assertEquals(
            "rep_complete rep=4 frame_ms=1020 ui_state_ms=1088 frame_to_ui_state_ms=68",
            CalFormat.repComplete(repCount = 4, frameMs = 1_020L, uiStateMs = 1_088L)
        )
        assertEquals(
            "rep_complete rep=5 frame_ms=n/a ui_state_ms=1200 frame_to_ui_state_ms=n/a",
            CalFormat.repComplete(repCount = 5, frameMs = null, uiStateMs = 1_200L)
        )
        assertEquals(
            "rep_complete rep=6 frame_ms=1301 ui_state_ms=1300 frame_to_ui_state_ms=n/a",
            CalFormat.repComplete(repCount = 6, frameMs = 1_301L, uiStateMs = 1_300L)
        )
    }

    @Test
    fun `sec line`() {
        val c = CaptureCounters()
        c.frames = 12; c.valid = 8; c.invalid = 4
        c.invVisLow = 3; c.invHandMissing = 1
        c.vis.low[Slots.WRIST] = 1; c.vis.low[Slots.HIP] = 3
        c.onlyHip = 2
        c.handPresent = 11; c.handOpenOk = 9; c.validHandMissing = 1; c.validOpenFail = 2
        c.fingersHist[3] = 1; c.fingersHist[4] = 2; c.fingersHist[5] = 8
        assertEquals(
            "sec t=3 rx=12 nop=0 valid=8 invalid=4 inv{lm_missing=0 vis_low=3 vis_empty=0 hand_missing=1 degenerate=0} " +
                "vis_low_by{sh=0 el=0 wr=1 hip=3} vis_empty_by{sh=0 el=0 wr=0 hip=0} only_hip=2 pres_empty=0 " +
                "hand{present=11/12 open_ok=9/12 would_block=3/8 fingers=0/0/0/1/2/8}",
            CalFormat.sec(3, c)
        )
    }

    @Test
    fun `attempt line`() {
        val c = CaptureCounters()
        c.frames = 20; c.valid = 17; c.invalid = 3; c.nop = 1; c.invDegenerate = 3
        for (slot in 0 until Slots.COUNT) {
            c.vis.record(slot, 0.9f, 1f, 0.5f, true)
            c.vis.record(slot, 1.0f, 1f, 0.5f, true)
        }
        c.handPresent = 18; c.handOpenOk = 17; c.validHandMissing = 1; c.validOpenFail = 1
        val line = CalFormat.attempt(
            AttemptReport(
                exercise = "ELBOW_FLEXION", arm = "LEFT", attempt = 2, outcome = "DONE", reason = "OK",
                baseline = 168.4f, elbowAngle = 170f, stdev = 2.7f, windowSamples = 17,
                peakDelta = 93.5f, resetDelta = 13.5f, captureMs = 2_410L, romMin = 110.0,
                outlierResets = 1, counters = c
            )
        )
        assertEquals(
            "cal_attempt ex=ELBOW_FLEXION arm=LEFT attempt=2 outcome=DONE reason=OK fallback=false baseline=168.4 " +
                "elbow_angle=170.0 stdev=2.7 win_samples=17 peak_delta=93.5 reset_delta=13.5 valid=17 total=20 nop=1 " +
                "t_capture_ms=2410 vis{sh=0.90/0.95 el=0.90/0.95 wr=0.90/0.95 hip=0.90/0.95} " +
                "pres{sh=1.00/1.00 el=1.00/1.00 wr=1.00/1.00 hip=1.00/1.00} " +
                "vis_low_by{sh=0 el=0 wr=0 hip=0} vis_empty_by{sh=0 el=0 wr=0 hip=0} only_hip=0 pres_empty=0 " +
                "hand_present=0.90 open_ok=0.85 hand_would_block=0.12 hand_missing_on_valid=0.06 " +
                "hand_open_fail_on_valid=0.06 inv{lm_missing=0 vis_low=0 vis_empty=0 hand_missing=0 degenerate=3} " +
                "outlier_resets=1 cls_mismatch=0 rom_min=110.0",
            line
        )
    }

    @Test
    fun `failed attempt line with no samples uses n-a`() {
        val line = CalFormat.attempt(
            AttemptReport(
                exercise = "SHOULDER_FLEXION", arm = "RIGHT", attempt = 1, outcome = "FAILED",
                reason = "TIMEOUT_ARM_NOT_VISIBLE", baseline = null, elbowAngle = null, stdev = null,
                windowSamples = null, peakDelta = null, resetDelta = null, captureMs = 15_003L, romMin = null,
                outlierResets = 0, counters = CaptureCounters()
            )
        )
        assertTrue(line, line.contains("outcome=FAILED reason=TIMEOUT_ARM_NOT_VISIBLE fallback=false baseline=n/a"))
        assertTrue(line, line.contains("vis{sh=n/a el=n/a wr=n/a hip=n/a}"))
        assertTrue(line, line.contains("hand_present=n/a open_ok=n/a hand_would_block=n/a"))
        assertTrue(line, line.endsWith("rom_min=n/a"))
    }

    @Test
    fun `begin fallback session and probe lines`() {
        assertEquals("cal_begin attempt=1 ex=ELBOW_FLEXION arm=LEFT", CalFormat.begin(1, "ELBOW_FLEXION", "LEFT"))
        assertEquals(
            "cal_fallback outcome=FALLBACK_STANDARD attempts_failed=2 fallback=true ex=ELBOW_FLEXION arm=LEFT",
            CalFormat.fallback("ELBOW_FLEXION", "LEFT", 2)
        )
        assertEquals(
            "session ex=ELBOW_FLEXION arm=LEFT rom_min=90.0 device=Pixel_7 api=34 lens=front res=640x480 rot=270 " +
                "pose_model=pose_landmarker_heavy.task hand_model=hand_landmarker.task " +
                "active_delegate=GPU fallback_reason=none " +
                "build=debug thermal=NONE",
            CalFormat.session(
                "ELBOW_FLEXION", "LEFT", 90.0, "Pixel 7", 34, "front", "640x480 rot=270",
                "pose_landmarker_heavy.task", "hand_landmarker.task", "GPU", "none", "debug", "NONE"
            )
        )
        assertEquals(
            "probe lm11{vis=0.99 pres=1.00} lm12{vis=EMPTY pres=EMPTY}",
            CalFormat.probe(intArrayOf(11, 12), floatArrayOf(0.99f, Float.NaN), floatArrayOf(1f, Float.NaN))
        )
    }

    @Test
    fun `session line reports CPU fallback and GPU init reason`() {
        val line = CalFormat.session(
            "ELBOW_FLEXION", "LEFT", 90.0, "Pixel 7", 34, "front", "640x480 rot=270",
            "pose_landmarker_heavy.task", "hand_landmarker.task", "CPU",
            "GPU_INIT_MediaPipeException_CAUSED_BY_IllegalStateException", "debug", "NONE"
        )
        assertTrue(line, line.contains("active_delegate=CPU fallback_reason=GPU_INIT_MediaPipeException_CAUSED_BY_IllegalStateException"))
    }

    @Test
    fun `overlay text flags empty visibility and shows the blockers`() {
        val text = CalFormat.overlay(
            LiveReadout(
                capturing = true, validInWindow = 9, windowSize = 12, spanMs = 1_480L,
                blockers = Blockers.COUNT or Blockers.SPAN, poseFps = 12f, handFps = 9.5f,
                poseLatP50 = 48L, handLatP50 = 61L, vis0 = 0.97f, vis1 = Float.NaN, vis2 = 0.9f, vis3 = 0.12f,
                handPresent = true, fingers = 4, thermal = "NONE"
            )
        )
        assertTrue(text, text.contains("CAL win 9/12 span 1480ms blk=[COUNT,SPAN]"))
        assertTrue(text, text.contains("el EMPTY"))
        assertTrue(text, text.contains("hip 0.12"))
        assertTrue(text, text.contains("hand yes f=4"))
    }

    @Test
    fun `thermal names`() {
        assertEquals("NONE", CalFormat.thermalName(0))
        assertEquals("SEVERE", CalFormat.thermalName(3))
        assertEquals("UNKNOWN", CalFormat.thermalName(99))
    }

    // ------------------------------------------------------------------ rep line (B follow-up)

    @Test
    fun `rep window collects angle range, excursion, zone and the gates of a second of frames`() {
        val agg = RepAggregator()
        agg.add(170f, 0f, "RESET", "PASS", 0)
        agg.add(150f, 20f, "MID", "PASS", 0)
        agg.add(120f, 50f, null, "HAND_MISSING", 0)
        agg.add(121f, 49f, null, "HAND_MISSING", 0)
        agg.add(122f, 48f, null, "FINGERS", 1)
        val w = agg.take()!!
        assertEquals(5, w.frames)
        assertEquals(1, w.reps)
        assertEquals(120f, w.angleMin)
        assertEquals(170f, w.angleMax)
        assertEquals(122f, w.angleLast)
        assertEquals(50f, w.excursionMax)
        assertEquals(48f, w.excursionLast)
        assertEquals("MID", w.zoneLast)
        assertEquals(mapOf("PASS" to 2, "HAND_MISSING" to 2, "FINGERS" to 1), w.gates)
        assertEquals("the most frequent failing gate", "HAND_MISSING", w.blockingGate)
    }

    @Test
    fun `advisory gates are counted in the window but never reported as the blocking gate`() {
        val agg = RepAggregator()
        agg.add(170f, 0f, "RESET", "PASS", 0, listOf("HAND_MISSING_ADV"))
        agg.add(150f, 20f, "MID", "PASS", 0, listOf("HAND_MISSING_ADV"))
        agg.add(120f, 50f, "PEAK", "PASS", 0, listOf("FINGERS_ADV"))
        agg.add(121f, 49f, null, "ELBOW_FAR", 0, listOf("FINGERS_ADV"))
        val w = agg.take()!!
        assertEquals(mapOf("PASS" to 3, "HAND_MISSING_ADV" to 2, "FINGERS_ADV" to 2, "ELBOW_FAR" to 1), w.gates)
        assertEquals("the one gate that actually stopped a frame", "ELBOW_FAR", w.blockingGate)

        agg.add(170f, 0f, "RESET", "PASS", 0, listOf("HAND_MISSING_ADV"))
        assertEquals("only advisory gates: nothing blocked", null, agg.take()!!.blockingGate)
    }

    @Test
    fun `rep window starts fresh after it is taken and is null when no frame came`() {
        val agg = RepAggregator()
        assertEquals(null, agg.take())
        agg.add(100f, 10f, "MID", "PASS", 0)
        agg.take()
        assertEquals(null, agg.take())
        agg.add(90f, 5f, "RESET", "PASS", 0)
        val w = agg.take()!!
        assertEquals(1, w.frames)
        assertEquals(90f, w.angleMin)
        assertEquals(5f, w.excursionMax)
        assertEquals(null, w.blockingGate)
    }

    @Test
    fun `rep line shows what is needed to tell which gate blocks`() {
        val agg = RepAggregator()
        agg.add(120f, 50f, null, "HAND_MISSING", 2)
        agg.add(125f, 45f, null, "ELBOW_FAR", 2)
        agg.add(126f, 44f, null, "HAND_MISSING", 2)
        val line = CalFormat.rep(agg.take()!!, "ELBOW_FLEXION", "LEFT", baseline = 170.2f, peak = 93.5f, reset = 16.5f)
        assertEquals(
            "rep ex=ELBOW_FLEXION arm=LEFT reps=2 frames=3 angle=126.0 [120.0..126.0] excursion=44.0 max=50.0 " +
                "base=170.2 peak_delta=93.5 reset_delta=16.5 zone=n/a gate=HAND_MISSING gates{HAND_MISSING=2 ELBOW_FAR=1}",
            line
        )
    }

    @Test
    fun `rep line copes with an uncalibrated counter`() {
        val agg = RepAggregator()
        agg.add(100f, 70f, "MID", "PASS", 0)
        val line = CalFormat.rep(agg.take()!!, "ELBOW_FLEXION", "unassigned", baseline = null, peak = null, reset = null)
        assertTrue(line, line.contains("base=n/a") && line.contains("peak_delta=n/a") && line.contains("gate=none"))
    }

    @Test
    fun `a new session clears the previous session's last rep window`() {
        val agg = RepAggregator()
        agg.add(120f, 50f, null, "HAND_MISSING", 1)
        agg.clear()
        assertEquals("nothing left to print in the new session", null, agg.take())
    }
}
