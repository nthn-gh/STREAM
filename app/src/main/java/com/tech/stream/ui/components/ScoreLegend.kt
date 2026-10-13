package com.tech.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.tech.stream.ui.theme.ErrorRedSolid
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.SuccessGreenSolid
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.WarningOrangeSolid

/** One entry of a colour key: a dot and the word it stands for. */
data class LegendEntry(val color: Color, val label: String)

/** The four score bands, in the colours used for the score chips and bars. */
val ScoreLegendEntries = listOf(
    LegendEntry(SuccessGreenSolid, "Excellent"),
    LegendEntry(PrimaryBlueSolid, "Good"),
    LegendEntry(WarningOrangeSolid, "Fair"),
    LegendEntry(ErrorRedSolid, "Try Again")
)

/**
 * A colour key. Entries sit in a row and wrap to the next line whole (the dot and its words stay
 * together), so "Try Again" is never cut into letters however large the text is.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreLegend(
    modifier: Modifier = Modifier,
    entries: List<LegendEntry> = ScoreLegendEntries
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        entries.forEach { LegendItem(it) }
    }
}

@Composable
fun LegendItem(entry: LegendEntry) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(Spacing.md)
                .clip(CircleShape)
                .background(entry.color)
        )
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
    }
}
