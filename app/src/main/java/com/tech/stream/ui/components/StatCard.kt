package com.tech.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White

/** One figure on a stat card: "80%" / "Adherence", with its icon. */
data class StatItem(
    val value: String,
    val label: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBackground: Color,
    /** What a screen reader says for the value when the text on screen is a symbol (a dash for no set time). */
    val spokenValue: String = value
)

/**
 * Two to four stat cards across the screen. Side by side while every word of every label and value
 * fits in its card; if one does not (large text, or a long Filipino label) the cards become full-width
 * rows (icon, label over value). Words are never cut: the check measures the longest word, not a font
 * scale, so it holds for any language and any phone width.
 */
@Composable
fun StatCardRow(items: List<StatItem>, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium
    val valueStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val sideBySide = with(density) {
            val gap = Spacing.md.roundToPx()
            val sidePadding = CARD_SIDE_PADDING.roundToPx()
            val inner = (constraints.maxWidth - gap * (items.size - 1)) / items.size - 2 * sidePadding
            items.all { item ->
                longestWordWidth(item.label, labelStyle, measurer) <= inner &&
                    longestWordWidth(item.value, valueStyle, measurer) <= inner
            }
        }
        if (sideBySide) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                items.forEach { StatCardVertical(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                items.forEach { StatCardHorizontal(it, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/** Four dp at the sides: three cards share a 360dp row and a 16sp "Adherence" needs the room. */
private val CARD_SIDE_PADDING = Spacing.xs

private fun longestWordWidth(
    text: String,
    style: TextStyle,
    measurer: TextMeasurer
): Int = text.split(' ').filter { it.isNotEmpty() }.maxOfOrNull { word ->
    measurer.measure(AnnotatedString(word), style).size.width
} ?: 0

@Composable
private fun StatIcon(item: StatItem) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(item.iconBackground),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            item.icon,
            contentDescription = null,
            tint = item.iconTint,
            modifier = Modifier.size(Spacing.xl)
        )
    }
}

@Composable
private fun StatCardVertical(item: StatItem, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.clearAndSetSemantics { contentDescription = "${item.label}: ${item.spokenValue}" },
        shape = StreamShapes.Medium,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CARD_SIDE_PADDING, vertical = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            StatIcon(item)
            Text(
                text = item.value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatCardHorizontal(item: StatItem, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.clearAndSetSemantics { contentDescription = "${item.label}: ${item.spokenValue}" },
        shape = StreamShapes.Medium,
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            StatIcon(item)
            // Label over value (not side by side): a long word then gets the whole width of the card.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = item.value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }
    }
}
