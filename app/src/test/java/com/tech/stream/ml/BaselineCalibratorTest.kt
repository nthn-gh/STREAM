package com.tech.stream.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BaselineCalibratorTest {

    private fun sample(ts: Long, angle: Float = 170f) = BaselineCalibrator.Sample(
        timestampMs = ts,
        angle = angle,
        elbowAngle = 172f,
        elbowHipOffset = 0.02f,
        torsoLength = 0.4f
    )

    private fun BaselineCalibrator.feedSteady(
        fromMs: Long,
        toMs: Long,
        stepMs: Long = 100L,
        angle: (Long) -> Float = { 170f }
    ): BaselineCalibrator.Status {
        var status: BaselineCalibrator.Status = BaselineCalibrator.Status.Collecting
        var t = fromMs
        while (t <= toMs) {
            status = onValid(sample(t, angle(t)))
            if (status !is BaselineCalibrator.Status.Collecting) return status
            t += stepMs
        }
        return status
    }

    @Test
    fun `steady hold succeeds after the minimum window with the median baseline`() {
        val calibrator = BaselineCalibrator().apply { begin(0L) }
        val jitter = floatArrayOf(-2f, 0f, 2f, 1f, -1f)

        val status = calibrator.feedSteady(0L, 3_000L) { t -> 170f + jitter[(t / 100 % 5).toInt()] }

        assertTrue("expected Done but was $status", status is BaselineCalibrator.Status.Done)
        val measurement = (status as BaselineCalibrator.Status.Done).measurement
        assertEquals(170f, measurement.angle, 1.5f)
        assertTrue(measurement.sampleCount >= 12)
        assertTrue(measurement.angleStdev <= 5f)
    }

    @Test
    fun `does not succeed before 2 seconds even with many samples`() {
        val calibrator = BaselineCalibrator().apply { begin(0L) }

        val status = calibrator.feedSteady(0L, 1_800L, stepMs = 50L)

        assertTrue(status is BaselineCalibrator.Status.Collecting)
    }

    @Test
    fun `too few valid samples never succeeds`() {
        val calibrator = BaselineCalibrator().apply { begin(0L) }

        // 2.4 s span but only 6 samples (one every 400 ms).
        val status = calibrator.feedSteady(0L, 2_400L, stepMs = 400L)

        assertTrue(status is BaselineCalibrator.Status.Collecting)
    }

    @Test
    fun `an outlier more than 10 degrees from the median restarts the window`() {
        val calibrator = BaselineCalibrator().apply { begin(0L) }
        calibrator.feedSteady(0L, 1_500L)

        calibrator.onValid(sample(1_600L, angle = 140f)) // outlier: restarts the window

        // 1.9 s of steady data since the restart is still short of the 2.0 s minimum span.
        val early = calibrator.feedSteady(1_700L, 3_400L)
        assertTrue("window should have restarted, but was $early", early is BaselineCalibrator.Status.Collecting)
    }

    @Test
    fun `unstable arm times out as NOT_STABLE`() {
        val calibrator = BaselineCalibrator().apply { begin(0L) }
        var status: BaselineCalibrator.Status = BaselineCalibrator.Status.Collecting
        var t = 0L
        while (t <= 15_000L && status is BaselineCalibrator.Status.Collecting) {
            // Swings 30 degrees every frame: always an outlier, never stable.
            status = calibrator.onValid(sample(t, angle = if ((t / 100) % 2 == 0L) 150f else 180f))
            t += 100L
        }

        assertEquals(
            BaselineCalibrator.Status.TimedOut(BaselineCalibrator.FailureReason.NOT_STABLE),
            status
        )
    }

    @Test
    fun `mostly invalid frames time out with the dominant reason`() {
        val calibrator = BaselineCalibrator().apply { begin(0L) }
        var status: BaselineCalibrator.Status = BaselineCalibrator.Status.Collecting
        var t = 0L
        while (t <= 15_000L && status is BaselineCalibrator.Status.Collecting) {
            status = calibrator.onInvalid(t, BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE)
            t += 100L
        }

        assertEquals(
            BaselineCalibrator.Status.TimedOut(BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE),
            status
        )
    }

    @Test
    fun `no frames at all times out via tick as ARM_NOT_VISIBLE`() {
        val calibrator = BaselineCalibrator().apply { begin(1_000L) }

        assertTrue(calibrator.onTick(10_000L) is BaselineCalibrator.Status.Collecting)
        assertEquals(
            BaselineCalibrator.Status.TimedOut(BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE),
            calibrator.onTick(16_000L)
        )
    }

    @Test
    fun `validity ratio below 80 percent blocks success`() {
        val calibrator = BaselineCalibrator().apply { begin(0L) }
        var status: BaselineCalibrator.Status = BaselineCalibrator.Status.Collecting
        var t = 0L
        var i = 0
        while (t <= 3_000L) {
            // Every 3rd frame is invalid -> 67% valid.
            status = if (i % 3 == 2) {
                calibrator.onInvalid(t, BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE)
            } else {
                calibrator.onValid(sample(t))
            }
            t += 100L
            i++
        }

        assertTrue(status is BaselineCalibrator.Status.Collecting)
    }
}
