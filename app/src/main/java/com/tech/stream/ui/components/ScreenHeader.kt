package com.tech.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.tech.stream.R
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.White
import androidx.compose.foundation.layout.statusBarsPadding

/**
 * The coloured band at the top of a screen. One solid fill (no gradient) and opaque white text, so
 * every line on it reaches 4.5:1 (white on [PrimaryBlueSolid] is 4.83:1). The translucent white the
 * old headers used for subtitles measured about 2.1:1.
 */
@Composable
fun HeaderSurface(
    modifier: Modifier = Modifier,
    containerColor: Color = PrimaryBlueSolid,
    padding: Dp = Spacing.xxl,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    applyStatusBarInsets: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .then(if (applyStatusBarInsets) Modifier.statusBarsPadding() else Modifier)
            .padding(padding),
        horizontalAlignment = horizontalAlignment,
        content = content
    )
}

/** The round back button used in every header. */
@Composable
fun HeaderBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .clip(CircleShape)
            .background(White.copy(alpha = 0.2f))
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            tint = White
        )
    }
}

/**
 * Back button, title, optional subtitle and an optional action (such as "Mark all read").
 *
 * Plain headers keep the back button and the title on one row. With an action, or at large text
 * ([STACK_AT_FONT_SCALE] and up), the back button (and the action, on its right) get a row of
 * their own above the title, so a long title such as "Notifications" is never squeezed into a few
 * characters per line.
 */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    containerColor: Color = PrimaryBlueSolid,
    applyStatusBarInsets: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val stacked = isLargeText() || trailing != null
    HeaderSurface(modifier = modifier, containerColor = containerColor, applyStatusBarInsets = applyStatusBarInsets) {
        if (stacked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderBackButton(onClick = onBack)
                if (trailing != null) trailing()
            }
            Column(modifier = Modifier.padding(top = Spacing.md)) { HeaderTitleBlock(title, subtitle) }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                HeaderBackButton(onClick = onBack)
                Column(modifier = Modifier.weight(1f)) { HeaderTitleBlock(title, subtitle) }
            }
        }
    }
}

@Composable
private fun HeaderTitleBlock(title: String, subtitle: String?) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = White,
        modifier = Modifier.semantics { heading() }
    )
    if (subtitle != null) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = White
        )
    }
}
