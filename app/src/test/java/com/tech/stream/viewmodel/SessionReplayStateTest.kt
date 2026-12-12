package com.tech.stream.viewmodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionReplayStateTest {
    @Test
    fun failedOptionalReplayLeavesTheSessionSavedButDoesNotNavigateAway() {
        val saving = ExerciseSessionUiState(isActive = false, isPaused = true, isPersisting = true, replayOptedIn = true)
        val failed = sessionSavedState(saving, replayFailed = true)
        assertFalse(failed.isPersisting)
        assertFalse(failed.isActive)
        assertFalse(failed.isCompleted)
        assertTrue(failed.replaySaveFailed)
        val saved = sessionSavedState(saving, replayFailed = false)
        assertTrue(saved.isCompleted)
        assertFalse(saved.replaySaveFailed)
    }

    @Test
    fun failedOptionalVideoLeavesTheSessionSavedButDoesNotNavigateAway() {
        val saving = ExerciseSessionUiState(isPersisting = true, videoOptedIn = true)
        val failed = sessionSavedState(saving, replayFailed = false, videoFailed = true)
        assertFalse(failed.isPersisting)
        assertFalse(failed.isCompleted)
        assertTrue(failed.videoSaveFailed)
    }
}
