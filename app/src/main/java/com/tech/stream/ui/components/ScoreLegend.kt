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
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.TextSecondary
import androidx.compose.ui.res.stringResource
import com.tech.stream.data.model.ScoreBand

/**
 * The colour key: one dot and name per [ScoreBand], in the colours and words the chips and the bars
 * use (and the Help answer describes). Entries sit in a row and wrap to the next line whole, so a name
 * is never cut into letters however large the text is.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreLegend(
    modifier: Modifier = Modifier,
    bands: List<ScoreBand> = ScoreBand.entries
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        bands.forEach { LegendItem(it.solidColor, stringResource(it.labelRes)) }
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(Spacing.md)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
    }
}
