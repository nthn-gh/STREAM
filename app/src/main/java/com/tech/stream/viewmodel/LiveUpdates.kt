package com.tech.stream.viewmodel

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs a live-updates subscription so that a failed or dropped subscription can
 * never crash the app: [subscribe] then [collect], with [unsubscribe] always
 * attempted afterwards (even when cancelled).
 *
 * Any non-cancellation failure from any of the three steps is passed to
 * [onFailure] and swallowed. Cancellation is never swallowed, so Compose can still
 * cancel the surrounding LaunchedEffect normally.
 */
suspend fun runLiveUpdates(
    subscribe: suspend () -> Unit,
    collect: suspend () -> Unit,
    unsubscribe: suspend () -> Unit,
    onFailure: (Throwable) -> Unit
) {
    try {
        subscribe()
        collect()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onFailure(e)
    } finally {
        withContext(NonCancellable) {
            try {
                unsubscribe()
            } catch (e: Exception) {
                onFailure(e)
            }
        }
    }
}
