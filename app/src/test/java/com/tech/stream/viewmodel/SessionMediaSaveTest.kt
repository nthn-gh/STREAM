package com.tech.stream.viewmodel

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionMediaSaveTest {
    @Test fun resultsAndReplayAreSavedBeforeFailedVideo() = runBlocking {
        val calls = mutableListOf<String>()
        val outcome = saveSessionMedia(
            saveResults = { calls += "results"; Result.success(Unit) },
            saveReplay = { calls += "replay"; Result.success(Unit) },
            saveVideo = { calls += "video"; Result.failure(IllegalStateException("offline")) }
        ) as SessionMediaSaveResult.Saved
        assertEquals(listOf("results", "replay", "video"), calls)
        assertFalse(outcome.replayFailed)
        assertTrue(outcome.videoFailed)
    }

    @Test fun failedResultsNeverAttemptEitherMediaSave() = runBlocking {
        val calls = mutableListOf<String>()
        val outcome = saveSessionMedia(
            saveResults = { calls += "results"; Result.failure(IllegalStateException("save failed")) },
            saveReplay = { calls += "replay"; Result.success(Unit) },
            saveVideo = { calls += "video"; Result.success(Unit) }
        )
        assertTrue(outcome is SessionMediaSaveResult.ResultsFailed)
        assertEquals(listOf("results"), calls)
    }
}
