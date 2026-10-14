package com.tech.stream.data.supabase

import io.github.jan.supabase.SupabaseSerializer
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlinx.serialization.SerializationException
import kotlin.reflect.typeOf

/**
 * Every PATCH body the app sends, encoded through the real client's own serializer (the one `update(` uses).
 * A body that cannot be encoded fails before any request is sent: that is what broke complete, pause and
 * resume on 2026-10-14 ("Unexpected response from the server").
 */
class RequestBodiesTest {

    private val serializer: SupabaseSerializer =
        createSupabaseClient("https://example.supabase.co", "anon-key") { install(Postgrest) }.defaultSerializer

    private inline fun <reified T : Any> encode(body: T): String = serializer.encode(typeOf<T>(), body)

    @Test
    fun theCompletionBodyEncodes() {
        assertEquals(
            """{"status":"completed","duration_seconds":95,"completed_at":"2026-10-14T18:20:11+08:00"}""",
            encode(SessionCompletionBody("completed", 95, "2026-10-14T18:20:11+08:00"))
        )
    }

    @Test
    fun thePauseAndResumeBodiesEncode() {
        assertEquals("""{"status":"paused","duration_seconds":42}""", encode(SessionStatusBody("paused", 42)))
        assertEquals("""{"status":"in_progress","started_at":"2026-10-14T10:00:00+00:00"}""", encode(SessionResumeBody("in_progress", "2026-10-14T10:00:00+00:00")))
    }

    @Test
    fun thePlanExerciseUpdateBodyEncodesAndSendsNullsSoAColumnCanBeCleared() {
        assertEquals(
            """{"sets":3,"reps":10,"duration_seconds":300,"difficulty":"easy","special_instructions":"Left arm"}""",
            encode(PlanExerciseUpdateBody(3, 10, 300, "easy", "Left arm"))
        )
        assertEquals(
            """{"sets":3,"reps":10,"duration_seconds":300,"difficulty":null,"special_instructions":null}""",
            encode(PlanExerciseUpdateBody(3, 10, 300, null, null))
        )
    }

    @Test
    fun theAlertResolveBodyEncodes() {
        assertEquals("""{"resolved":true,"resolved_at":"2026-10-14T18:20:11+08:00"}""", encode(AlertResolveBody(true, "2026-10-14T18:20:11+08:00")))
    }

    /** The test is only worth anything if the old kind of body really fails the same way. */
    @Test
    fun aMapWithValuesOfDifferentTypesCannotBeEncodedWhichIsWhyTheBodiesAreTypes() {
        val mixed = mapOf("status" to "completed", "duration_seconds" to 95)
        val error = assertThrows(SerializationException::class.java) { encode(mixed) }
        assertEquals(true, error.message.orEmpty().contains("Serializer for class 'Any' is not found"))
    }
}
