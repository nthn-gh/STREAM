package com.tech.stream.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val StreamColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = White,
    secondary = Teal500,
    onSecondary = White,
    background = Slate50,
    onBackground = Slate900,
    surface = White,
    onSurface = Slate900,
    error = ErrorRed,
    onError = White
)

@Composable
fun StreamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StreamColorScheme,
        typography = StreamTypography,
        content = content
    )
}