package com.tech.stream.util

import android.util.Log

/**
 * The one way to log a failure. It records the exception class and the sanitized first line of its
 * message, and deliberately does not pass the throwable to [Log]: logcat would print the full message
 * and stack, and a supabase-kt message carries the request URL and headers.
 */
object SafeLog {
    fun warn(tag: String, what: String, error: Throwable) {
        Log.w(tag, "$what: ${error.toLogSummary()}")
    }
}
