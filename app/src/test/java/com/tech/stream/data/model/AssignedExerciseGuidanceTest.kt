package com.tech.stream.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AssignedExerciseGuidanceTest {

    @Test
    fun detectsLeftSideFromTherapistInstructions() {
        val exercise = sampleExercise(
            specialInstructions = "Use the left arm only and keep the left hand open."
        )

        assertEquals(AssignedExerciseSide.LEFT, exercise.assignedExerciseSide())
    }

    @Test
    fun detectsRightSideFromExerciseCopy() {
        val exercise = sampleExercise(
            exerciseName = "Right shoulder flexion"
        )

        assertEquals(AssignedExerciseSide.RIGHT, exercise.assignedExerciseSide())
    }

    @Test
    fun avoidsLockingWhenBothSidesAreMentioned() {
        val exercise = sampleExercise(
            instructions = "Alternate left and right sides slowly."
        )

        assertNull(exercise.assignedExerciseSide())
    }

    private fun sampleExercise(
        exerciseName: String = "Shoulder flexion",
        instructions: String? = null,
        specialInstructions: String? = null
    ): AssignedExercise {
        return AssignedExercise(
            planId = "plan-1",
            planExerciseId = "plan-ex-1",
            exerciseId = "exercise-1",
            exerciseName = exerciseName,
            category = "mobility",
            difficulty = "easy",
            instructions = instructions,
            sets = 3,
            reps = 10,
            durationSeconds = 300,
            specialInstructions = specialInstructions
        )
    }
}
