package com.tech.stream.ui.screens.patient

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tech.stream.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.Message

data class FaqItem(
    val question: String,
    val answer: String
)

@Composable
fun HelpScreen(
    onNavigateBack: () -> Unit,
    onMessageTherapist: () -> Unit = {}
) {
    val faqs = listOf(
        FaqItem(
            "How does rep counting work?",
            "STREAM uses your phone's camera with MediaPipe AI to track your joint positions in real time. It detects the angle of your joints during each movement and counts a rep when you complete a full range of motion."
        ),
        FaqItem(
            "Do I need any special equipment?",
            "No. STREAM only requires your smartphone's front camera. No wearables, sensors, or additional hardware are needed."
        ),
        FaqItem(
            "Why isn't the camera detecting my movement?",
            "Ensure your full upper body is visible in frame, the area is well-lit, and you are not wearing clothes that blend into the background. Stand or sit about 1–2 metres from the camera."
        ),
        FaqItem(
            "Can my therapist see my sessions?",
            "Yes. Your therapist can view your session history, rep counts, ROM scores, and form quality through their dashboard in real time."
        ),
        FaqItem(
            "What do the session scores mean?",
            "Excellent (≥90%), Good (≥70%), Fair (≥50%), and Keep Trying (<50%). Scores are based on how many target reps you completed in each session."
        ),
        FaqItem(
            "How do I reset my password?",
            "On the login screen, tap 'Forgot your password?' and enter your email address. You'll receive a reset link from Supabase Auth within a few minutes."
        ),
        FaqItem(
            "Is my video stored or shared?",
            "No. Video is processed entirely on your device in real time. Only numerical data (rep counts, angles, scores) is saved to the database — no video is ever stored or transmitted."
        ),
        FaqItem(
            "What should I do if I feel pain during an exercise?",
            "Stop immediately and do not continue. Rest and contact your therapist through the Messages screen. Never push through sharp or sudden pain."
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        // ── Header ─────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryBlue, PrimaryBlueDark)
                    )
                )
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back", tint = White)
                }
                Column {
                    Text(
                        text = "Help & Support",
                        style = MaterialTheme.typography.titleLarge,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Frequently asked questions",
                        style = MaterialTheme.typography.bodySmall,
                        color = White.copy(alpha = 0.8f)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Quick Help Cards ───────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickHelpCard(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Filled.Message,
                label = "Message\nTherapist",
                color = PrimaryBlue,
                bg = Blue50,
                onClick = onMessageTherapist
            )
            QuickHelpCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Email,
                label = "Email\nSupport",
                color = SuccessGreen,
                bg = SuccessGreenLight,
                enabled = false,
                subtitle = "Coming soon"
            )
            QuickHelpCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.VideoLibrary,
                label = "Tutorial\nVideos",
                color = WarningOrange,
                bg = WarningOrangeLight,
                enabled = false,
                subtitle = "Coming soon"
            )
        }

        Spacer(Modifier.height(16.dp))

        // ── FAQ Section ────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Frequently Asked Questions",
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
                Column(modifier = Modifier.padding(8.dp)) {
                    faqs.forEachIndexed { index, faq ->
                        FaqRow(faq = faq)
                        if (index < faqs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = Slate100
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Emergency Notice ───────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ErrorRedLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Default.LocalHospital,
                    contentDescription = null,
                    tint = ErrorRedText,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "STREAM is a rehabilitation support tool and is not a substitute for " +
                            "in-person medical care. If you are experiencing a medical emergency, call " +
                            "your local emergency number immediately. For urgent concerns about pain or " +
                            "your condition, contact your therapist or doctor directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRedText,
                        lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                    )
                    Text(
                        text = "Ang STREAM ay isang tool na sumusuporta sa rehabilitasyon at hindi " +
                            "kapalit ng personal na pangangalagang medikal. Kung ikaw ay nakakaranas ng " +
                            "medical emergency, tawagan agad ang iyong lokal na emergency number. Para sa " +
                            "mga agarang alalahanin tungkol sa sakit o kondisyon mo, direktang makipag-ugnayan " +
                            "sa iyong therapist o doktor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRedText,
                        lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                    )
                }
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}

// ── FAQ Row ───────────────────────────────────────────────────────────
@Composable
fun FaqRow(faq: FaqItem) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = faq.question,
                style = MaterialTheme.typography.bodyMedium,
                color = Slate900,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = Slate400,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(200)),
            exit = shrinkVertically(animationSpec = tween(200))
        ) {
            Text(
                text = faq.answer,
                style = MaterialTheme.typography.bodySmall,
                color = Slate600,
                modifier = Modifier.padding(top = 8.dp),
                lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
            )
        }
    }
}

// ── Quick Help Card ───────────────────────────────────────────────────
@Composable
fun QuickHelpCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    color: Color,
    bg: Color,
    enabled: Boolean = true,
    subtitle: String? = null,
    onClick: () -> Unit = {}
) {
    val contentAlpha = if (enabled) 1f else 0.45f
    Card(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null,
                    tint = color, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate700,
                fontWeight = FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    fontSize = 10.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}