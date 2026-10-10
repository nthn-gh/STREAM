package com.tech.stream.debug

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Release twin: the debug readout does not exist here. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun CalDebugOverlay(modifier: Modifier = Modifier) = Unit

fun Modifier.calDebugToggle(): Modifier = this
