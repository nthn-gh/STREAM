package com.tech.stream.ml

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccuracyScorerTest {

    private val scorer = AccuracyScorer()

    @Test
    fun `score is below target when observed rom misses minimum`() {
        val result = scorer.score(
            excursionDegrees = 40.0,
            romMinDegrees = 60.0,
            romMaxDegrees = 90.0
        )

        assertFalse(result.meetsTarget)
        assertTrue(result.score < 100.0)
    }

    @Test
    fun `score meets target inside rom window`() {
        val result = scorer.score(
            excursionDegrees = 75.0,
            romMinDegrees = 60.0,
            romMaxDegrees = 90.0
        )

        assertTrue(result.meetsTarget)
        assertTrue(result.score >= 90.0)
    }

    @Test
    fun `score remains passing for slight overshoot`() {
        val result = scorer.score(
            excursionDegrees = 95.0,
            romMinDegrees = 60.0,
            romMaxDegrees = 90.0
        )

        assertTrue(result.meetsTarget)
        assertTrue(result.score in 60.0..100.0)
    }
}
