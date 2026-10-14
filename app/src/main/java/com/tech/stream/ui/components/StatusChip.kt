package com.tech.stream.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.ErrorRedText
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.WarningOrangeText
import com.tech.stream.ui.theme.Slate100
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.Purple100
import com.tech.stream.ui.theme.PurpleText
import com.tech.stream.ui.theme.Teal100
import com.tech.stream.ui.theme.TealOnContainer

/** Container and label colour of a chip. Every pair is in ColorPairs (4.5:1 or better). */
data class ChipColors(val container: Color, val content: Color) {
    companion object {
        val Success = ChipColors(SuccessGreenLight, SuccessGreenText)
        val Info = ChipColors(Blue50, PrimaryBlueText)
        val Warning = ChipColors(WarningOrangeLight, WarningOrangeText)
        val Error = ChipColors(ErrorRedLight, ErrorRedText)
        val Neutral = ChipColors(Slate100, TextSecondary)
        val Violet = ChipColors(Purple100, PurpleText)
        val Teal = ChipColors(Teal100, TealOnContainer)
    }
}

/**
 * A short status label: "Done", "Excellent", "Assigned". The meaning is in the words, never in the
 * colour alone; an optional icon repeats it. The label wraps at word boundaries instead of cutting.
 */
@Composable
fun StatusChip(
    text: String,
    colors: ChipColors,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = StreamShapes.Chip,
        color = colors.container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(Spacing.lg))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.content
            )
        }
    }
}

/** The one mapping from a score band ("Excellent", "Good", "Fair", anything else) to chip colours. */
fun scoreChipColors(score: String): ChipColors = when (score) {
    "Excellent" -> ChipColors.Success
    "Good" -> ChipColors.Info
    "Fair" -> ChipColors.Warning
    else -> ChipColors.Error
}
