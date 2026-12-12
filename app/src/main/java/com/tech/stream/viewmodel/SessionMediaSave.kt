package com.tech.stream.viewmodel

internal sealed interface SessionMediaSaveResult {
    data class ResultsFailed(val error: Throwable) : SessionMediaSaveResult
    data class Saved(val replayFailed: Boolean, val videoFailed: Boolean) : SessionMediaSaveResult
}

/** Optional media follows the authoritative results write, even if either media write fails. */
internal suspend fun saveSessionMedia(
    saveResults: suspend () -> Result<Unit>,
    saveReplay: (suspend () -> Result<Unit>)?,
    saveVideo: (suspend () -> Result<Unit>)?
): SessionMediaSaveResult {
    val results = saveResults()
    if (results.isFailure) return SessionMediaSaveResult.ResultsFailed(results.exceptionOrNull()!!)
    val replayFailed = saveReplay?.invoke()?.isFailure == true
    val videoFailed = saveVideo?.invoke()?.isFailure == true
    return SessionMediaSaveResult.Saved(replayFailed, videoFailed)
}
