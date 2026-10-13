package com.tech.stream.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity

/**
 * From this system font scale up, rows that share a line (header parts, a name and its chip) stack
 * vertically instead. 1.15 is where the Home header's row, the tightest one, starts to run out of room.
 */
internal const val STACK_AT_FONT_SCALE = 1.15f

@Composable
internal fun isLargeText(): Boolean = LocalDensity.current.fontScale >= STACK_AT_FONT_SCALE
