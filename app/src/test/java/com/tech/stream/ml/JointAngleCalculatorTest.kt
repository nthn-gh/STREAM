package com.tech.stream.ml

import org.junit.Assert.assertEquals
import org.junit.Test

class JointAngleCalculatorTest {

    @Test
    fun `returns ninety degrees for right angle`() {
        val angle = JointAngleCalculator.calculateAngle(
            JointAngleCalculator.Point2D(1f, 0f),
            JointAngleCalculator.Point2D(0f, 0f),
            JointAngleCalculator.Point2D(0f, 1f)
        )

        assertEquals(90.0, angle, 0.001)
    }

    @Test
    fun `returns one hundred eighty degrees for straight line`() {
        val angle = JointAngleCalculator.calculateAngle(
            JointAngleCalculator.Point2D(-1f, 0f),
            JointAngleCalculator.Point2D(0f, 0f),
            JointAngleCalculator.Point2D(1f, 0f)
        )

        assertEquals(180.0, angle, 0.001)
    }
}
