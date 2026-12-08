package com.tech.stream.data.supabase

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.tech.stream.util.UserFacingException
import com.tech.stream.util.UserMessages
import com.tech.stream.ml.ReplayPayload
import com.tech.stream.ml.SessionReplayRecording

/**
 * The requests the session repository really sends, against a fake server (the exact method, path, body and
 * headers), and what it does with the answers. These are the paths that failed on the phone on 2026-10-14:
 * completing, pausing and resuming a session never reached the server.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SessionRepositoryTest {

    private val replay = SessionReplayRecording(
        consentedAt = "2026-12-08T10:00:00+08:00",
        durationMs = 200,
        payload = ReplayPayload(listOf(listOf(0) + List(24) { 0 }, listOf(200) + List(24) { 255 }))
    )

    @Test
    fun replayInsertUsesContractJsonAndNeverRequestsTheRowBack() {
        val server = MockSupabase { created() }
        val result = runBlocking { SessionRepository(server.client).saveReplay("s1", replay) }
        assertTrue(result.isSuccess)
        assertEquals(listOf("POST /rest/v1/session_replays"), server.sent.map { "${it.method} ${it.path}" })
        val sent = server.sent.single()
        assertFalse(sent.prefer.orEmpty().contains("return=representation"))
        listOf("\"session_id\":\"s1\"", "\"consent_version\":\"skeleton-replay-v1\"",
            "\"consented_at\":\"2026-12-08T10:00:00+08:00\"", "\"model_name\":\"pose_landmarker_heavy.task\"",
            "\"frame_count\":2", "\"duration_ms\":200", "\"payload\":{\"frames\":[[0,", "[200,")
            .forEach { assertTrue("$it in ${sent.body}", it in sent.body) }
        assertFalse("database default owns schema_version", "schema_version" in sent.body)
    }

    @Test
    fun replayInsertFailureIsSeparateFromCompletedSession() {
        val server = MockSupabase { FakeReply(HttpStatusCode.Forbidden, """{"message":"denied"}""") }
        val result = runBlocking { SessionRepository(server.client).saveReplay("s1", replay) }
        assertTrue(result.isFailure)
        assertEquals(listOf("POST /rest/v1/session_replays"), server.sent.map { "${it.method} ${it.path}" })
    }

    private val sessionRow = """[{"id":"s1","patient_id":"p1","plan_id":"pl1","exercise_id":"e1","started_at":"2026-10-14T10:36:39.855754+00:00","completed_at":"2026-10-14T10:50:00+00:00","status":"completed","duration_seconds":95,"created_at":"2026-10-14T10:36:39+00:00","reps_completed":0,"notes":null}]"""

    private fun complete(repo: SessionRepository) = runBlocking {
        repo.completeSession(
            sessionId = "s1", exerciseId = "e1", repsCompleted = 8, durationSeconds = 95,
            rangeOfMotion = 91.0, accuracyScore = 82.5, notes = "Keep going",
            validationStatus = "supported", validationReason = "ok"
        )
    }

    // ------------------------------------------------------------------ completing a session

    @Test
    fun completingSendsTheUpdateAskingForTheRowBackThenTheLog() {
        val server = MockSupabase { r -> if (r.method == "PATCH") ok(sessionRow) else created() }
        val result = complete(SessionRepository(server.client))

        assertTrue("completion should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        assertEquals(listOf("PATCH /rest/v1/sessions", "POST /rest/v1/session_logs"), server.sent.map { "${it.method} ${it.path}" })

        val patch = server.sent[0]
        assertEquals("id=eq.s1", patch.query.substringBefore("&select").substringAfter("?"))
        assertTrue("the updated row is asked for: ${patch.prefer}", patch.prefer.orEmpty().contains("return=representation"))
        val body = patch.body
        assertTrue(body, body.contains("\"status\":\"completed\""))
        assertTrue(body, body.contains("\"duration_seconds\":95"))
        assertTrue(body, Regex("\"completed_at\":\"[^\"]+\"").containsMatchIn(body))

        val log = server.sent[1].body
        listOf("\"session_id\":\"s1\"", "\"exercise_id\":\"e1\"", "\"reps_completed\":8", "\"accuracy_score\":82.5", "\"range_of_motion\":91.0", "\"notes\":\"Keep going\"", "\"validation_status\":\"supported\"", "\"validation_reason\":\"ok\"")
            .forEach { assertTrue("$it in $log", log.contains(it)) }
    }

    @Test
    fun anUpdateThatMatchedNoRowIsAFailureAndNoLogIsWritten() {
        val server = MockSupabase { ok("[]") } // row-level security hid the row, or a wrong id
        val result = complete(SessionRepository(server.client))

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()
        assertTrue("should be a plain-sentence error: $error", error is UserFacingException)
        assertEquals(UserMessages.GENERIC, (error as UserFacingException).userMessage)
        assertEquals("no session_logs insert after a failed update", listOf("PATCH"), server.sent.map { it.method })
    }

    @Test
    fun aServerErrorOnTheUpdateIsAFailureAndNoLogIsWritten() {
        val server = MockSupabase { FakeReply(HttpStatusCode.InternalServerError, """{"message":"boom"}""") }
        val result = complete(SessionRepository(server.client))

        assertTrue(result.isFailure)
        assertEquals(listOf("PATCH"), server.sent.map { it.method })
    }

    @Test
    fun aFailureOnTheLogInsertAfterASuccessfulUpdateIsReportedToo() {
        val server = MockSupabase { r -> if (r.method == "PATCH") ok(sessionRow) else FakeReply(HttpStatusCode.Forbidden, """{"message":"denied"}""") }
        val result = complete(SessionRepository(server.client))
        assertTrue(result.isFailure)
        assertEquals(listOf("PATCH", "POST"), server.sent.map { it.method })
    }

    @Test
    fun anOldSchemaRejectsTheNewLogFieldsWithoutAProductionFallback() {
        val server = MockSupabase { r ->
            if (r.method == "PATCH") ok(sessionRow)
            else FakeReply(HttpStatusCode.BadRequest, """{"message":"validation_status column missing"}""")
        }
        val result = complete(SessionRepository(server.client))
        assertTrue(result.isFailure)
        assertEquals(listOf("PATCH", "POST"), server.sent.map { it.method })
        assertTrue(server.sent.last().body.contains("\"validation_status\":\"supported\""))
    }

    // ------------------------------------------------------------------ pause and resume

    @Test
    fun pausingAndResumingSendTheirOwnBodiesAndNeedARowBack() {
        val server = MockSupabase { ok(sessionRow) }
        val repo = SessionRepository(server.client)
        assertTrue(runBlocking { repo.pauseSession("s1", 42) }.isSuccess)
        assertTrue(runBlocking { repo.resumeSession("s1", 42) }.isSuccess)

        assertEquals(listOf("PATCH", "PATCH"), server.sent.map { it.method })
        assertTrue(server.sent[0].body, server.sent[0].body.contains("\"status\":\"paused\"") && server.sent[0].body.contains("\"duration_seconds\":42"))
        assertTrue(server.sent[1].body, server.sent[1].body.contains("\"status\":\"in_progress\"") && server.sent[1].body.contains("\"duration_seconds\":42"))
        server.sent.forEach { assertTrue(it.prefer.orEmpty().contains("return=representation")) }
    }

    @Test
    fun pausingARowThatMatchesNothingFailsInsteadOfPretending() {
        val server = MockSupabase { ok("[]") }
        val result = runBlocking { SessionRepository(server.client).pauseSession("s1", 42) }
        assertTrue(result.isFailure)
    }

    // ------------------------------------------------------------------ starting (resume of a paused row)

    @Test
    fun resumingAPausedRowWhenStartingSendsATypedBody() {
        val pausedRow = """[{"id":"s9","patient_id":"p1","plan_id":"pl1","exercise_id":"e1","started_at":"2026-10-14T10:00:00+00:00","status":"paused","duration_seconds":10}]"""
        val server = MockSupabase { r -> if (r.method == "GET") ok(pausedRow) else FakeReply(HttpStatusCode.NoContent, "") }
        val result = runBlocking { SessionRepository(server.client).startSession("p1", "pl1", "e1") }
        assertTrue("start should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        val patch = server.sent.first { it.method == "PATCH" }
        assertTrue(patch.body, patch.body.contains("\"status\":\"in_progress\"") && patch.body.contains("\"started_at\":\"2026-10-14T10:00:00+00:00\""))
    }

    // ------------------------------------------------------------------ a null in the database must not break the list

    @Test
    fun aListWithANullStatusAndANullScoreStillLoads() {
        val sessions = """[
            {"id":"a","patient_id":"p1","plan_id":"pl1","exercise_id":"e1","started_at":"2026-10-14T10:00:00+00:00","status":null,"duration_seconds":0},
            {"id":"b","patient_id":"p1","plan_id":"pl1","exercise_id":"e1","started_at":"2026-10-13T10:00:00+00:00","completed_at":"2026-10-13T10:05:00+00:00","status":"completed","duration_seconds":300}
        ]"""
        val logs = """[
            {"id":"l1","session_id":"b","exercise_id":"e1","reps_completed":8,"accuracy_score":null,"range_of_motion":null,"notes":null,"created_at":"2026-10-13T10:05:00+00:00"}
        ]"""
        val server = MockSupabase { r ->
            when {
                r.path.endsWith("/sessions") -> ok(sessions)
                r.path.endsWith("/session_logs") -> ok(logs)
                else -> ok("[]")
            }
        }
        val result = runBlocking { SessionRepository(server.client).getRecentSessions("p1") }

        assertTrue("the list must load, not fail: ${result.exceptionOrNull()}", result.isSuccess)
        val items = result.getOrThrow()
        assertEquals(2, items.size)
        val unknownStatus = items.first { it.id == "a" }
        assertEquals("an unknown status is an empty string, shown as nothing", "", unknownStatus.status)
        val unscored = items.first { it.id == "b" }
        assertEquals("completed", unscored.status)
        assertNull("an unknown score is null, not 0", unscored.accuracyScore)
        assertNull(unscored.accuracyPercent)
        assertEquals(8, unscored.repsCompleted)
        assertNotNull(unscored.band) // the band comes from the reps, so the row still renders
        assertFalse(items.any { it.accuracyScore == 0.0 })
    }
}
