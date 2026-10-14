package com.tech.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.DisabledContainer
import com.tech.stream.ui.theme.DisabledContent
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.Slate500
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.SuccessGreenSolid
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer

// Rows and sections for settings-style screens (Profile, Settings, Help, Caregiver). Colours come from
// the role tokens (ChipColors pairs), words from the caller, and every row is a single touch target of
// at least 56dp that screen readers read as one item.

/** Every row is at least this tall (a thumb-sized target). */
internal val ROW_MIN_HEIGHT = 56.dp

/** A small grey heading above a card: "Notifications", "About". A heading for screen readers. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .padding(start = Spacing.xs, bottom = Spacing.sm)
            .semantics { heading() }
    )
}

/** A [SectionLabel] and a white card holding the rows under it. */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg)
    ) {
        SectionLabel(title)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = StreamShapes.Large,
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.sm), content = content)
        }
    }
}

/** A round icon on a tint, the same size everywhere. */
@Composable
fun IconBadge(icon: ImageVector, colors: ChipColors, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(colors.container),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(Spacing.xl))
    }
}

@Composable
private fun RowText(label: String, subtitle: String?, enabled: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) TextPrimary else DisabledContent,
            fontWeight = FontWeight.Medium
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) TextSecondary else DisabledContent
            )
        }
    }
}

/**
 * A setting that is on or off. The **whole row** is the switch (tap anywhere on it); screen readers
 * hear "label, subtitle, switch, on". When [enabled] is false (the value is not known yet) the row
 * reads as unavailable in a legible grey, not a faded copy.
 */
@Composable
fun ToggleRow(
    icon: ImageVector,
    iconColors: ChipColors,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ROW_MIN_HEIGHT)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        // The icon is decoration: at large text its space goes to the words.
        if (!isLargeText()) IconBadge(icon, if (enabled) iconColors else ChipColors(DisabledContainer, DisabledContent))
        RowText(label, subtitle, enabled, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = White,
                checkedTrackColor = PrimaryBlueSolid,
                uncheckedThumbColor = White,
                uncheckedTrackColor = Slate500,
                uncheckedBorderColor = Slate500,
                // unavailable: a pale track and a grey thumb, plainly not a live switch
                disabledCheckedThumbColor = DisabledContent,
                disabledCheckedTrackColor = DisabledContainer,
                disabledCheckedBorderColor = DisabledContent,
                disabledUncheckedThumbColor = DisabledContent,
                disabledUncheckedTrackColor = DisabledContainer,
                disabledUncheckedBorderColor = DisabledContent
            )
        )
    }
}

/** Like [ToggleRow] but a checkbox: a checklist item. The whole row is the checkbox. */
@Composable
fun CheckRow(
    icon: ImageVector,
    iconColors: ChipColors,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ROW_MIN_HEIGHT)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        if (!isLargeText()) IconBadge(icon, iconColors)
        RowText(label, subtitle, enabled = true, modifier = Modifier.weight(1f))
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = SuccessGreenSolid, uncheckedColor = Slate500)
        )
    }
}

/**
 * A fact: label and value, side by side while both fit on one line each in the width they have;
 * otherwise the value goes under the label (an email address cannot be broken, a long status can wrap).
 * Decided by measuring, so it holds for any language or text size.
 */
@Composable
fun InfoRow(
    icon: ImageVector,
    iconColors: ChipColors,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.bodyMedium
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val sideBySide = with(density) {
            val taken = (36.dp + Spacing.md * 2).roundToPx() // badge and two gaps
            val room = constraints.maxWidth - taken
            val labelWidth = measurer.measure(AnnotatedString(label), style).size.width
            val valueWidth = measurer.measure(AnnotatedString(value), style.copy(fontWeight = FontWeight.Medium)).size.width
            labelWidth + valueWidth <= room
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = ROW_MIN_HEIGHT)
                .padding(vertical = Spacing.sm)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            IconBadge(icon, iconColors)
            if (sideBySide) {
                Text(label, style = style, color = TextSecondary, modifier = Modifier.weight(1f))
                Text(value, style = style, color = TextPrimary, fontWeight = FontWeight.Medium)
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = style, color = TextSecondary)
                    Text(value, style = style, color = TextPrimary, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/** A row that opens another screen. */
@Composable
fun NavRow(
    icon: ImageVector,
    iconColors: ChipColors,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ROW_MIN_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        IconBadge(icon, iconColors)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(Spacing.xl))
    }
}
