package com.tech.stream.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Every Material colour role is mapped, so no Material default (the purple-ish M3 baseline) can show
 * through on a component we did not style by hand. The pairs are checked by ColorContrastTest.
 *
 * `primary` is the *solid* blue: Material uses it for filled buttons (white text on it), text buttons
 * and links (text on White), focus rings and progress indicators, all of which need 4.5:1 or 3:1.
 * The brand blue #0EA5E9 stays for decoration only.
 */
internal val StreamColorScheme = lightColorScheme(
    primary = PrimaryBlueSolid,
    onPrimary = White,
    primaryContainer = InfoBackground,
    onPrimaryContainer = InfoText,
    inversePrimary = PrimaryBlueLight,

    secondary = TealText,
    onSecondary = White,
    secondaryContainer = Teal100,
    onSecondaryContainer = TealOnContainer,

    tertiary = PurpleText,
    onTertiary = White,
    tertiaryContainer = Purple100,
    onTertiaryContainer = PurpleText,

    error = ErrorRedSolid,
    onError = White,
    errorContainer = ErrorRedLight,
    onErrorContainer = ErrorRedText,

    background = Slate50,
    onBackground = TextPrimary,
    surface = White,
    onSurface = TextPrimary,
    surfaceVariant = Slate100,
    onSurfaceVariant = TextSecondary,
    // Material blends this colour into a surface that is "elevated" (the bottom bar was turning light
    // blue with the default). White over our white surfaces changes nothing. Do not use
    // Color.Transparent here: it is black with zero alpha, and Material blends it in as grey.
    surfaceTint = White,

    inverseSurface = Slate800,
    inverseOnSurface = Slate50,

    outline = Slate500,          // text-field and outlined-button borders: 4.76:1 on White (needs 3:1)
    outlineVariant = Slate200,   // dividers only (decorative)
    scrim = Black,

    surfaceBright = White,
    surfaceDim = Slate100,
    surfaceContainerLowest = White,
    surfaceContainerLow = Slate50,
    surfaceContainer = Slate100,
    surfaceContainerHigh = Slate100,
    surfaceContainerHighest = Slate200
)

@Composable
fun StreamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StreamColorScheme,
        typography = StreamTypography,
        shapes = StreamMaterialShapes,
        content = content
    )
}
