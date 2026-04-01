package com.tech.stream.ui.screens.onboarding

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tech.stream.ui.theme.*
import kotlinx.coroutines.launch

data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val description: String,
    val icon: ImageVector,
    val gradientColors: List<Color>
)

private val onboardingPages = listOf(
    OnboardingPage(
        title = "AI-Powered\nRehabilitation",
        subtitle = "Smart exercise tracking",
        description = "STREAM uses your camera and MediaPipe AI to track your movements in real-time — no wearables needed.",
        icon = Icons.Default.Psychology,
        gradientColors = listOf(Color(0xFF2563EB), Color(0xFF0284C7))
    ),
    OnboardingPage(
        title = "Track Every\nRep Accurately",
        subtitle = "Automatic rep counting",
        description = "Our AI counts your reps, measures your joint angles, and gives you instant feedback on your form.",
        icon = Icons.Default.FitnessCenter,
        gradientColors = listOf(Color(0xFF059669), Color(0xFF0D9488))
    ),
    OnboardingPage(
        title = "Stay Connected\nWith Your Team",
        subtitle = "Therapist oversight",
        description = "Your therapist sees every session in real time. Your progress, rep counts, and ROM scores are shared automatically.",
        icon = Icons.Default.People,
        gradientColors = listOf(Color(0xFF7C3AED), Color(0xFF4F46E5))
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            OnboardingPageView(page = onboardingPages[page])
        }

        // ── Bottom Controls ────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Page dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingPages.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) White else White.copy(alpha = 0.4f)
                            )
                            .size(if (isSelected) 10.dp else 6.dp)
                    )
                }
            }

            // Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pagerState.currentPage < onboardingPages.size - 1) {
                    OutlinedButton(
                        onClick = onFinished,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = White
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, White.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            "Skip",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < onboardingPages.size - 1) {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onFinished()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = White
                    )
                ) {
                    Text(
                        text = if (pagerState.currentPage < onboardingPages.size - 1)
                            "Next" else "Get Started",
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

// ── Single Page View ──────────────────────────────────────────────────
@Composable
fun OnboardingPageView(page: OnboardingPage) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = page.gradientColors))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .padding(top = 120.dp, bottom = 160.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    page.icon,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(64.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = page.subtitle.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = White.copy(alpha = 0.7f),
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = page.title,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = White,
                textAlign = TextAlign.Center,
                lineHeight = 38.sp
            )

            Text(
                text = page.description,
                style = MaterialTheme.typography.bodyLarge,
                color = White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                lineHeight = 26.sp
            )
        }
    }
}