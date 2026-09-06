package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.acos
import kotlin.math.pow
import kotlin.math.sqrt

object JointAngleCalculator {

    data class Point2D(val x: Float, val y: Float)

    fun calculateAngle(a: Point2D, b: Point2D, c: Point2D): Double {
        val baX = (a.x - b.x).toDouble()
        val baY = (a.y - b.y).toDouble()
        val bcX = (c.x - b.x).toDouble()
        val bcY = (c.y - b.y).toDouble()

        val dot = (baX * bcX) + (baY * bcY)
        val magBA = sqrt(baX.pow(2) + baY.pow(2))
        val magBC = sqrt(bcX.pow(2) + bcY.pow(2))
        if (magBA == 0.0 || magBC == 0.0) return 0.0

        val cosine = (dot / (magBA * magBC)).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosine))
    }

    fun calculateAngle(
        a: NormalizedLandmark,
        b: NormalizedLandmark,
        c: NormalizedLandmark
    ): Double {
        return calculateAngle(
            Point2D(a.x(), a.y()),
            Point2D(b.x(), b.y()),
            Point2D(c.x(), c.y())
        )
    }
}
