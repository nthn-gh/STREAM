package com.tech.stream.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Synthetic landmark timing only; this does not measure Pose Heavy callback rate or clinical form. */
class ElbowCadenceTest {
    private val fixtures = RepCounterTest()
    private val scorer = AccuracyScorer()

    private fun counter() = RepCounter(
        RepCounter.ExerciseType.ELBOW_FLEXION,
        RepCounter.ArmSide.LEFT,
        romMinDegrees = 100.0
    ).also {
        assertEquals(null, it.setBaseline(RepCounter.Baseline(170f, 175f, 0f, 0.4f, RepCounter.ArmSide.LEFT)))
    }

    private fun angleAt(elapsedMs: Long, periodMs: Long): Float {
        val phase = elapsedMs.toDouble() / periodMs
        val travel = 1.0 - abs(2.0 * phase - 1.0)
        return (170.0 - 130.0 * travel).toFloat()
    }

    private fun feed(counter: RepCounter, angle: Float, timestampMs: Long): RepCounter.RepResult {
        val frame = fixtures.elbowFrame(angle)
        return counter.processLandmarks(frame.pose, frame.hand, timestampMs)
    }

    @Test
    fun tenSlowNormalAndFastCyclesCountAtCameraAndSparseSampling() {
        for (periodMs in listOf(4_000L, 2_000L, 1_000L)) {
            for (stepMs in listOf(33L, 100L, 150L)) {
                val counter = counter()
                val scores = mutableListOf<Double>()
                val expectedScores = mutableListOf<Double>()

                for (cycle in 0 until 10) {
                    val start = cycle * periodMs
                    var expectedPeak = 0.0
                    var completions = 0
                    var completed: RepCounter.RepResult? = null
                    var elapsed = 0L
                    while (elapsed < periodMs) {
                        val angle = angleAt(elapsed, periodMs)
                        expectedPeak = maxOf(expectedPeak, 170.0 - angle)
                        val result = feed(counter, angle, start + elapsed)
                        if (result.repCompleted) {
                            completions++
                            completed = result
                        }
                        elapsed += stepMs
                    }
                    val reset = feed(counter, 170f, start + periodMs)
                    if (reset.repCompleted) {
                        completions++
                        completed = reset
                    }

                    assertEquals("period=$periodMs step=$stepMs cycle=$cycle", 1, completions)
                    val rep = requireNotNull(completed)
                    assertEquals(cycle + 1, rep.repCount)
                    assertEquals(true, rep.completedRepRuleForm)
                    assertEquals(expectedPeak, rep.completedRepPeakExcursion.toDouble(), 1.0)

                    val score = scorer.score(rep.completedRepPeakExcursion.toDouble(), 100.0, 135.0).score
                    val expectedScore = 90.0 + (expectedPeak - 100.0) / 35.0 * 10.0
                    assertEquals(expectedScore, score, 0.3)
                    scores += score
                    expectedScores += expectedScore
                }
                assertEquals("aggregate score period=$periodMs step=$stepMs", expectedScores.average(), scores.average(), 0.3)
            }
        }
    }

    @Test
    fun guardRejects249MsAndAllows250And251MsWithoutChangingCounts() {
        for (gapMs in listOf(249L, 250L, 251L)) {
            val counter = counter()
            feed(counter, 170f, 0L)
            feed(counter, 40f, 500L)
            assertTrue(feed(counter, 170f, 1_000L).repCompleted)
            feed(counter, 40f, 1_100L)
            val second = feed(counter, 170f, 1_000L + gapMs)
            assertEquals("gap=$gapMs", gapMs >= 250L, second.repCompleted)
            assertEquals("gap=$gapMs", if (gapMs >= 250L) 2 else 1, second.repCount)
            if (gapMs < 250L) {
                assertFalse(second.repCompleted)
                assertEquals(null, second.completedRepRuleForm)
            }
        }
    }
}
