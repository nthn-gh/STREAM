package com.tech.stream.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import androidx.compose.ui.unit.Dp

enum class MessageKind(val colors: ChipColors, val icon: ImageVector) {
    Error(ChipColors.Error, Icons.Default.Warning),
    Warning(ChipColors.Warning, Icons.Default.Warning),
    Info(ChipColors.Info, Icons.Default.Info),
    Success(ChipColors.Success, Icons.Default.CheckCircle)
}

/**
 * A short message in a tinted card, with an icon, for something that happened on this screen (an
 * error, a note). It is a polite live region so a screen reader reads it when it appears.
 */
@Composable
fun InlineMessage(
    message: String,
    modifier: Modifier = Modifier,
    kind: MessageKind = MessageKind.Error,
    icon: ImageVector = kind.icon,
    /** Space at the left and right; 0 inside a list that already has its own side padding. */
    horizontalPadding: Dp = Spacing.lg
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = kind.colors.container),
        shape = StreamShapes.Small
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = kind.colors.content,
                modifier = Modifier.size(Spacing.lg)
            )
            Text(
                text = message,
                color = kind.colors.content,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
