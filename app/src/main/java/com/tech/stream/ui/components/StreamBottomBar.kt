package com.tech.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White

/** One destination in the bottom bar. */
data class BottomBarItem(val label: String, val icon: ImageVector)

/**
 * The bottom navigation bar. Same look as Material's NavigationBar (white, icon in a pill when
 * selected, 16sp label) but the items share the width by what their labels need, not equally:
 * "Exercises" and "Progress" get more room than "Home" when the text is larger. While the labels
 * fit in one row (up to about 1.4x text) no label is ever cut.
 *
 * When the labels cannot all fit whole in one row (about 1.4x text and up) the bar becomes two
 * rows of two, and one item per row if even that is too narrow. Nothing is hidden or cut.
 */
@Composable
fun StreamBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = White,
        tonalElevation = Spacing.sm
    ) {
        ContentWidthRow(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .selectableGroup()
                .defaultMinSize(minHeight = BAR_MIN_HEIGHT)
        ) {
            items.forEachIndexed { index, item ->
                BottomBarItemContent(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) }
                )
            }
        }
    }
}

internal val BAR_MIN_HEIGHT = 80.dp

/** One item: icon in an indicator pill above its label. The whole cell is the tap target. */
@Composable
internal fun BottomBarItemContent(
    item: BottomBarItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) PrimaryBlueText else TextSecondary
    Box(
        modifier = modifier
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 32.dp)
                    .clip(StreamShapes.Pill)
                    .background(if (selected) Blue50 else White),
                contentAlignment = Alignment.Center
            ) {
                Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.xs)
            )
        }
    }
}

/**
 * The bar's layout, decided by measuring. While every label fits whole in one row the items sit in
 * one row (equal widths if every label fits its share, otherwise the wide ones take what they need).
 * When they cannot all fit in one row they go two to a row, and if even that is too narrow for the
 * longest label, one to a row. The decision follows the labels and the phone width, not a font scale,
 * so it holds for any language.
 */
@Composable
internal fun ContentWidthRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val total = constraints.maxWidth
        val count = measurables.size
        if (count == 0) return@Layout layout(total, 0) {}

        val natural = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val columns = barColumns(total, natural)
        val widths = if (columns == count) distribute(total, natural) else IntArray(count) { total / columns }

        val rows = measurables.indices.chunked(columns)
        val rowHeights = rows.mapIndexed { rowIndex, indices ->
            val h = indices.maxOf { measurables[it].minIntrinsicHeight(widths[it]) }
            // the minimum height is for the bar as a whole, so it is shared out between the rows
            maxOf(h, constraints.minHeight / rows.size)
        }
        val placeables: List<Placeable> = measurables.mapIndexed { index, measurable ->
            val row = index / columns
            measurable.measure(Constraints.fixed(widths[index], rowHeights[row]))
        }
        layout(total, rowHeights.sum()) {
            var y = 0
            rows.forEachIndexed { row, indices ->
                var x = 0
                indices.forEach { index ->
                    placeables[index].placeRelative(x, y)
                    x += placeables[index].width
                }
                y += rowHeights[row]
            }
        }
    }
}

/** How many items go in each row: all of them while they fit whole, else 2, else 1. */
internal fun barColumns(total: Int, natural: List<Int>): Int {
    val count = natural.size
    if (natural.sum() <= total) return count
    if (count > 2 && natural.all { it <= total / 2 }) return 2
    return 1
}

/** Widths for [natural] content widths in [total] pixels (see [ContentWidthRow]); they always add up to [total]. */
internal fun distribute(total: Int, natural: List<Int>): IntArray {
    val count = natural.size
    val equal = total / count
    val widths = IntArray(count) { equal }
    val fitsInOneRow = natural.sum() <= total
    if (fitsInOneRow && natural.any { it > equal }) {
        // The wide items take what they need and the others split the rest (repeat: a split can leave
        // another item short).
        val fixed = BooleanArray(count) { natural[it] > equal }
        while (true) {
            val fixedTotal = natural.indices.filter { fixed[it] }.sumOf { natural[it] }
            val flexible = fixed.count { !it }
            if (flexible == 0) break
            val share = (total - fixedTotal) / flexible
            val newlyFixed = natural.indices.filter { !fixed[it] && natural[it] > share }
            if (newlyFixed.isEmpty()) break
            newlyFixed.forEach { fixed[it] = true }
        }
        val fixedTotal = natural.indices.filter { fixed[it] }.sumOf { natural[it] }
        val flexible = fixed.count { !it }
        val flexShare = if (flexible > 0) (total - fixedTotal) / flexible else 0
        natural.indices.forEach { widths[it] = if (fixed[it]) natural[it] else flexShare }
    }
    // hand the rounding remainder to the last item so the row fills the width
    widths[count - 1] += total - widths.sum()
    return widths
}
