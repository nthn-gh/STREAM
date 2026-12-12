package com.tech.stream.media

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking

class SessionVideoFileTest {
    @Test fun fiveMegabyteGuardRejectsLargerFile() {
        val file = File.createTempFile("stream-video", ".mp4")
        try {
            file.writeBytes(byteArrayOf(1))
            assertTrue(isSessionVideoWithinSizeLimit(file))
            java.io.RandomAccessFile(file, "rw").use { it.setLength(MAX_SESSION_VIDEO_BYTES + 1) }
            assertFalse(isSessionVideoWithinSizeLimit(file))
        } finally { file.delete() }
    }

    @Test fun localVideoIsDeletedAfterUploadSuccessAndFailureOrDiscard() = runBlocking {
        val success = File.createTempFile("stream-video-success", ".mp4")
        withVideoFileCleanup(success) { Result.success(Unit) }
        assertFalse(success.exists())

        val failed = File.createTempFile("stream-video-failed", ".mp4")
        try { withVideoFileCleanup<Unit>(failed) { error("network failed") } } catch (_: IllegalStateException) { }
        assertFalse(failed.exists())

        val discarded = File.createTempFile("stream-video-discarded", ".mp4")
        discardSessionVideoFile(discarded)
        assertFalse(discarded.exists())
    }
}
