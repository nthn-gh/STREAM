package com.tech.stream.ui.screens.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tech.stream.ui.theme.*

data class ExerciseDetail(
    val id: String,
    val name: String,
    val category: String,
    val difficulty: String,
    val durationMinutes: Int,
    val targetSets: Int,
    val targetReps: Int,
    val description: String,
    val instructions: List<String>,
    val tips: List<String>
)

@Composable
fun ExerciseDetailScreen(
    exerciseName: String = "Elbow Flexion",
    exerciseCategory: String = "upper_body",
    exerciseDifficulty: String = "easy",
    targetReps: Int = 10,
    targetSets: Int = 3,
    durationMinutes: Int = 10,
    exerciseId: String = "",
    onNavigateBack: () -> Unit,
    onStartSession: (exerciseName: String, exerciseId: String) -> Unit
) {
    val difficultyColor = when (exerciseDifficulty) {
        "easy" -> SuccessGreen
        "medium" -> WarningOrange
        "hard" -> ErrorRed
        else -> Slate400
    }
    val difficultyBg = when (exerciseDifficulty) {
        "easy" -> SuccessGreenLight
        "medium" -> WarningOrangeLight
        "hard" -> ErrorRedLight
        else -> Slate100
    }
    val categoryLabel = exerciseCategory.replace("_", " ")
        .replaceFirstChar { it.uppercase() }

    // Static instructions based on exercise name
    val instructions = when {
        exerciseName.contains("Elbow", ignoreCase = true) -> listOf(
            "Stand or sit with your arm at your side",
            "Keep your upper arm still and close to your body",
            "Slowly curl your forearm upward toward your shoulder",
            "Hold at the top for 1 second",
            "Slowly lower back to the starting position",
            "That counts as one rep — repeat for all sets"
        )
        exerciseName.contains("Shoulder", ignoreCase = true) -> listOf(
            "Stand with your arm straight at your side",
            "Keep your elbow straight throughout the movement",
            "Slowly raise your arm forward and upward",
            "Raise until your arm is parallel to the floor or higher",
            "Hold for 1 second at the top",
            "Slowly lower back to the starting position"
        )
        exerciseName.contains("Wrist", ignoreCase = true) -> listOf(
            "Hold your arm out with your elbow slightly bent",
            "Keep your forearm steady throughout",
            "Slowly rotate your wrist in a circular motion",
            "Complete a full rotation clockwise",
            "Reverse the direction for the next rep",
            "Maintain a smooth, controlled motion throughout"
        )
        else -> listOf(
            "Position yourself comfortably in front of the camera",
            "Ensure your full upper body is visible",
            "Follow the on-screen prompts during the session",
            "Move slowly and with control",
            "Stop if you feel pain or discomfort"
        )
    }

    val tips = listOf(
        "Move slowly — control matters more than speed",
        "Stop immediately if you feel sharp pain",
        "Breathe steadily throughout each rep",
        "Keep your full body visible to the camera"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        // ── Hero Header ────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryBlue, Color(0xFF0284C7))
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f))
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = White
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Column {
                        Text(
                            text = exerciseName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = White.copy(alpha = 0.8f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = difficultyBg)
                    ) {
                        Text(
                            text = exerciseDifficulty.replaceFirstChar { it.uppercase() },
                            color = difficultyColor,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = White.copy(alpha = 0.2f)
                        )
                    ) {
                        Text(
                            text = "$durationMinutes min",
                            color = White,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Target Stats ───────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExerciseStatBox(
                modifier = Modifier.weight(1f),
                value = "$targetSets",
                label = "Sets",
                icon = Icons.Default.Layers,
                color = PrimaryBlue,
                bg = Blue50
            )
            ExerciseStatBox(
                modifier = Modifier.weight(1f),
                value = "$targetReps",
                label = "Reps",
                icon = Icons.Default.Repeat,
                color = SuccessGreen,
                bg = SuccessGreenLight
            )
            ExerciseStatBox(
                modifier = Modifier.weight(1f),
                value = "${durationMinutes}m",
                label = "Duration",
                icon = Icons.Default.Timer,
                color = WarningOrange,
                bg = WarningOrangeLight
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Instructions ───────────────────────────────────────
        DetailCard(title = "How to Perform") {
            instructions.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(PrimaryBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            color = White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate700,
                        modifier = Modifier.weight(1f),
                        lineHeight = 22.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Tips ───────────────────────────────────────────────
        DetailCard(title = "Tips for Best Results") {
            tips.forEach { tip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = WarningOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate600,
                        modifier = Modifier.weight(1f),
                        lineHeight = 22.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Start Button ───────────────────────────────────────
        Button(
            onClick = { onStartSession(exerciseName, exerciseId) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = null,
                tint = White,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Start Session",
                color = White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// ── Detail Card ───────────────────────────────────────────────────────
@Composable
fun DetailCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Slate400,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                content()
            }
        }
    }
}

// ── Exercise Stat Box ─────────────────────────────────────────────────
@Composable
fun ExerciseStatBox(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    icon: ImageVector,
    color: Color,
    bg: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Text(value, style = MaterialTheme.typography.titleMedium,
                color = Slate900, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400)
        }
    }
}