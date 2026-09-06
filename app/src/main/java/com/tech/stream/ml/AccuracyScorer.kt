package com.tech.stream.ml

class AccuracyScorer {

    data class ScoreResult(
        val score: Double,
        val cue: String,
        val meetsTarget: Boolean
    )

    fun score(
        observedDegrees: Double,
        romMinDegrees: Double?,
        romMaxDegrees: Double?
    ): ScoreResult {
        if (observedDegrees <= 0.0) {
            return ScoreResult(
                score = 0.0,
                cue = "Move into position",
                meetsTarget = false
            )
        }

        val minTarget = romMinDegrees ?: 0.0
        val maxTarget = romMaxDegrees ?: 0.0

        if (minTarget <= 0.0 && maxTarget <= 0.0) {
            return ScoreResult(
                score = 100.0,
                cue = "Good control",
                meetsTarget = true
            )
        }

        if (observedDegrees < minTarget) {
            val ratio = if (minTarget == 0.0) 0.0 else observedDegrees / minTarget
            val score = (ratio * 100.0).coerceIn(0.0, 99.0)
            return ScoreResult(
                score = score,
                cue = "Reach a little farther",
                meetsTarget = false
            )
        }

        if (maxTarget > 0.0 && observedDegrees > maxTarget) {
            val overshoot = observedDegrees - maxTarget
            val tolerance = maxTarget.coerceAtLeast(10.0)
            val penalty = (overshoot / tolerance) * 20.0
            val score = (100.0 - penalty).coerceIn(60.0, 100.0)
            return ScoreResult(
                score = score,
                cue = "Good range. Control the top of the movement",
                meetsTarget = true
            )
        }

        val window = if (maxTarget > minTarget) maxTarget - minTarget else minTarget.coerceAtLeast(1.0)
        val centeredScore = if (maxTarget > minTarget) {
            val progress = (observedDegrees - minTarget) / window
            (90.0 + (progress.coerceIn(0.0, 1.0) * 10.0)).coerceIn(90.0, 100.0)
        } else {
            100.0
        }

        return ScoreResult(
            score = centeredScore,
            cue = "Excellent range",
            meetsTarget = true
        )
    }
}
