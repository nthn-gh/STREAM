package com.tech.stream.ui.preview

import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.SessionHistoryItem

/** Preview-only exercises and sessions (debug source set; never reachable from a shipped screen). */
object ExerciseFixtures {

    /** Everything set: ROM window, joints, side, instructions, demo video. */
    val shoulder = AssignedExercise(
        planId = "plan-1",
        planExerciseId = "pe-1",
        exerciseId = "ex-1",
        exerciseName = "Left shoulder flexion",
        description = "Raise your arm slowly in front of you, then lower it.",
        instructions = "Keep your elbow straight and your shoulders relaxed.",
        category = "shoulder",
        difficulty = "Beginner",
        targetJoints = listOf("Shoulder", "Elbow"),
        videoUrl = "https://example.com/demo/shoulder.mp4",
        sets = 3,
        reps = 10,
        durationSeconds = 300,
        romMinDegrees = 30.0,
        romMaxDegrees = 90.0,
        specialInstructions = "Rest for one minute between sets.",
        orderIndex = 0
    )

    /** Only the required fields: no description, instructions, ROM, joints, side, video; no set time. */
    val wristSparse = AssignedExercise(
        planId = "plan-1",
        planExerciseId = "pe-2",
        exerciseId = "ex-2",
        exerciseName = "Wrist rotation",
        category = "wrist",
        difficulty = "",
        sets = 1,
        reps = 12,
        durationSeconds = 0,
        orderIndex = 1
    )

    val recent = listOf(
        SessionHistoryItem(exerciseName = "Shoulder flexion", repsCompleted = 10, targetReps = 10, durationSeconds = 185),
        SessionHistoryItem(exerciseName = "Wrist rotation", repsCompleted = 6, targetReps = 12, durationSeconds = 120)
    )

    /** Seven sessions, newest first, one in each score band and a few in between. */
    val history = listOf(
        SessionHistoryItem(exerciseName = "Shoulder flexion", repsCompleted = 10, targetReps = 10, durationSeconds = 185),
        SessionHistoryItem(exerciseName = "Elbow extension", repsCompleted = 8, targetReps = 10, durationSeconds = 150),
        SessionHistoryItem(exerciseName = "Wrist rotation", repsCompleted = 6, targetReps = 12, durationSeconds = 120),
        SessionHistoryItem(exerciseName = "Grip and release", repsCompleted = 2, targetReps = 10, durationSeconds = 45),
        SessionHistoryItem(exerciseName = "Shoulder flexion", repsCompleted = 9, targetReps = 10, durationSeconds = 170),
        SessionHistoryItem(exerciseName = "Elbow extension", repsCompleted = 7, targetReps = 10, durationSeconds = 140),
        SessionHistoryItem(exerciseName = "Wrist rotation", repsCompleted = 5, targetReps = 10, durationSeconds = 100)
    )
}
