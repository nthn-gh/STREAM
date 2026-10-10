package com.tech.stream.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Debug readout of the live calibration/pipeline numbers. Off by default so the real calibration
 * overlays can be judged unobstructed; long-press the bottom status card ([calDebugToggle]) to show it.
 */
@Composable
fun CalDebugOverlay(modifier: Modifier = Modifier) {
    val enabled by StreamCal.overlayEnabled.collectAsState()
    if (!enabled) return
    val readout by StreamCal.live.collectAsState()
    Text(
        text = CalFormat.overlay(readout),
        color = Color.White,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

fun Modifier.calDebugToggle(): Modifier = pointerInput(Unit) {
    detectTapGestures(onLongPress = { StreamCal.toggleOverlay() })
}
