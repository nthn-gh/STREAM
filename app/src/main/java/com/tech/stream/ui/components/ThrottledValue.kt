package com.tech.stream.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * The value to announce to a screen reader: it follows [value], but **changes at most once every
 * [minIntervalMillis]**, and only when the value really is different. A sentence that changes every
 * few frames (live coaching) would otherwise be read out again and again and drown out everything
 * else; with this the reader hears the newest sentence, at most once per interval, and the visible
 * text is not delayed at all (it uses [value] directly).
 *
 * The first value is announced as it is. If the value changes during the pause, the latest one wins
 * when the pause ends (the ones in between are dropped).
 */
@Composable
fun <T> rememberThrottled(value: T, minIntervalMillis: Long): T {
    var shown by remember { mutableStateOf(value) }
    var cooling by remember { mutableStateOf(false) }

    // takes the newest value when the pause is over (or at once when there is no pause)
    LaunchedEffect(value, cooling) {
        if (!cooling && value != shown) {
            shown = value
            cooling = true
        }
    }
    // the pause itself: its own effect, so a new value does not cancel it
    LaunchedEffect(cooling) {
        if (cooling) {
            delay(minIntervalMillis)
            cooling = false
        }
    }
    return shown
}
