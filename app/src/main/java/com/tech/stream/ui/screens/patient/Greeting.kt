package com.tech.stream.ui.screens.patient

import androidx.annotation.StringRes
import com.tech.stream.R
import java.time.Clock
import java.time.LocalTime

/** The three greetings on Home. */
internal enum class Greeting(@StringRes val text: Int) {
    Morning(R.string.home_greeting_morning),
    Afternoon(R.string.home_greeting_afternoon),
    Evening(R.string.home_greeting_evening)
}

/**
 * Morning is 05:00 to 11:59, afternoon 12:00 to 17:59, evening is everything else (18:00 to 04:59,
 * so midnight and the small hours are evening, not morning).
 */
internal fun greetingForHour(hour: Int): Greeting = when (hour) {
    in 5..11 -> Greeting.Morning
    in 12..17 -> Greeting.Afternoon
    else -> Greeting.Evening
}

/** The hour on [clock]; tests pass a fixed clock, the app uses the phone's. */
internal fun currentHour(clock: Clock = Clock.systemDefaultZone()): Int = LocalTime.now(clock).hour
