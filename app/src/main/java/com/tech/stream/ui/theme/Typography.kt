package com.tech.stream.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tech.stream.R

// ════════════════════════════════════════════════════════════════════════════════════════════════
// Type scale. DM Sans, set in sp so the system font size setting scales everything.
//
// Rules (checked by TypographyTest and NoSmallTextInSourceTest):
//  - Reading text is never below 16sp: bodyLarge 18, bodyMedium 16, bodySmall 16, titles 18 and up,
//    labelLarge 16 and labelMedium 16. Use these for anything a patient has to read.
//  - labelSmall (12sp) is the *caption*, for text that is not needed to use the app: timestamps and
//    chart axes. Every use of it in a screen carries a "// caption" comment.
//  - Body, label and smaller title styles have a line height of 1.5 x the size. Headings keep the
//    locked spec ratios (1.2 to 1.4).
//
// Spec (design/stream-patient-app.html): Body 16/24, Body Large 18/27, Title Large 22/31,
// H3 24/34, Caption 12/17 (12/18 here, to keep 1.5).
// ════════════════════════════════════════════════════════════════════════════════════════════════

/**
 * DM Sans is one variable font file (weight 100-1000, optical size 9-40). Optical size makes small
 * text a little wider and looser and large text tighter, so each style asks for the size it is set in.
 */
@OptIn(ExperimentalTextApi::class)
private fun dmSans(opticalSize: Int): FontFamily {
    fun font(weight: FontWeight) = Font(
        resId = R.font.dm_sans,
        weight = weight,
        style = FontStyle.Normal,
        // Settings(weight, style, ...) already sets the weight axis (and the italic axis); adding
        // FontVariation.weight() as well would be a duplicate "wght" and throw at start-up.
        variationSettings = FontVariation.Settings(
            weight,
            FontStyle.Normal,
            FontVariation.opticalSizing(opticalSize.coerceIn(9, 40).sp)
        )
    )
    return FontFamily(
        font(FontWeight.Normal),
        font(FontWeight.Medium),
        font(FontWeight.SemiBold),
        font(FontWeight.Bold)
    )
}

/** The family a style at [sizeSp] uses (one family per optical size, shared by styles of that size). */
private val families = mutableMapOf<Int, FontFamily>()
internal fun dmSansFor(sizeSp: Int): FontFamily = families.getOrPut(sizeSp.coerceIn(9, 40)) { dmSans(sizeSp) }

private fun style(
    sizeSp: Int,
    lineHeightSp: Int,
    weight: FontWeight,
    letterSpacingSp: Float = 0f
) = TextStyle(
    fontFamily = dmSansFor(sizeSp),
    fontWeight = weight,
    fontSize = sizeSp.sp,
    lineHeight = lineHeightSp.sp,
    letterSpacing = letterSpacingSp.sp
)

val StreamTypography = Typography(

    // Display: splash / brand and large numbers
    displayLarge = style(48, 58, FontWeight.Bold, -0.02f),
    displayMedium = style(40, 48, FontWeight.Bold),
    displaySmall = style(32, 40, FontWeight.Bold),

    // Headings (spec ratios)
    headlineLarge = style(36, 47, FontWeight.Bold, -0.01f),   // H1
    headlineMedium = style(30, 42, FontWeight.Bold, -0.01f),  // H2
    headlineSmall = style(24, 34, FontWeight.SemiBold),       // H3

    // Titles
    titleLarge = style(22, 31, FontWeight.Bold),              // spec: Title Large 22/31
    titleMedium = style(20, 30, FontWeight.SemiBold),
    titleSmall = style(18, 27, FontWeight.SemiBold),

    // Body: 1.5 x line height, never below 16sp
    bodyLarge = style(18, 27, FontWeight.Normal),
    bodyMedium = style(16, 24, FontWeight.Normal),
    bodySmall = style(16, 24, FontWeight.Normal),

    // Labels: buttons, form labels, chips, tab and navigation labels (16sp)
    labelLarge = style(16, 24, FontWeight.Medium),
    labelMedium = style(16, 24, FontWeight.Medium),

    // Caption: not needed to use the app (timestamps, chart axes). Mark each use "// caption".
    labelSmall = style(12, 18, FontWeight.Normal)
)
