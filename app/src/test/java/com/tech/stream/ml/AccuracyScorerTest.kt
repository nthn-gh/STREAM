package com.tech.stream.ml

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tech.stream.viewmodel.SessionValidation
import com.tech.stream.viewmodel.sessionValidation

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

    @Test
    fun `session validation uses explicit prerequisite and rule priority`() {
        fun decide(
            tracked: Boolean = true,
            reps: Int = 1,
            target: Boolean = true,
            calibrated: Boolean = true,
            failed: Int = 0,
            unobserved: Int = 0
        ) = sessionValidation(tracked, reps, target, calibrated, failed, unobserved)

        assertEquals(SessionValidation("unavailable", "not_tracked"), decide(false, 0, false, false, 1, 1))
        assertEquals(SessionValidation("unavailable", "no_reps"), decide(reps = 0, target = false, calibrated = false))
        assertEquals(SessionValidation("unavailable", "no_rom_target"), decide(target = false, calibrated = false, failed = 1))
        assertEquals(SessionValidation("limited", "uncalibrated"), decide(calibrated = false, failed = 1))
        assertEquals(SessionValidation("limited", "form_failed"), decide(failed = 1, unobserved = 1))
        assertEquals(SessionValidation("limited", "form_not_observed"), decide(unobserved = 1))
        assertEquals(SessionValidation("supported", "ok"), decide())
    }
}
