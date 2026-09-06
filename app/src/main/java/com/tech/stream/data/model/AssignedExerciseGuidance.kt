package com.tech.stream.data.model

enum class AssignedExerciseSide {
    LEFT,
    RIGHT;

    val displayLabel: String
        get() = if (this == LEFT) "Left arm" else "Right arm"
}

fun AssignedExercise.assignedExerciseSide(): AssignedExerciseSide? {
    val normalizedText = buildList {
        add(exerciseName)
        description?.let(::add)
        instructions?.let(::add)
        specialInstructions?.let(::add)
        if (targetJoints.isNotEmpty()) {
            add(targetJoints.joinToString(" "))
        }
    }.joinToString(" ").lowercase()

    if (normalizedText.isBlank()) return null

    val mentionsLeft = Regex("\\bleft\\b").containsMatchIn(normalizedText)
    val mentionsRight = Regex("\\bright\\b").containsMatchIn(normalizedText)
    val mentionsBoth = Regex("\\b(both|bilateral|either|alternate)\\b").containsMatchIn(normalizedText)

    return when {
        mentionsBoth || (mentionsLeft && mentionsRight) -> null
        mentionsLeft -> AssignedExerciseSide.LEFT
        mentionsRight -> AssignedExerciseSide.RIGHT
        else -> null
    }
}

fun AssignedExercise.assignedSideLabel(): String? = assignedExerciseSide()?.displayLabel
