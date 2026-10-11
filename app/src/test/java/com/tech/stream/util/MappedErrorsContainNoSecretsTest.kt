package com.tech.stream.util

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Every failure that can reach the UI goes through [toUserMessage] (or [toTrackingMessage]) and logging
 * goes through [toLogSummary]. This feeds both a corpus of failures whose raw text is full of secrets
 * and asserts that no secret-shaped fragment survives in any rendered or logged string.
 */
class MappedErrorsContainNoSecretsTest {

    private val leakyText = "boom $FAKE_URL Headers: [Authorization=$FAKE_BEARER, apikey=sb_publishable_FAKEKEY1234567890]"

    private fun corpus(): List<Throwable> = listOf(
        // supabase REST and auth failures, every status the mapper distinguishes
        authException(HttpStatusCode.BadRequest, "invalid_credentials", "Invalid login credentials"),
        authException(HttpStatusCode.BadRequest, "email_not_confirmed", "Email not confirmed"),
        authException(HttpStatusCode.UnprocessableEntity, "user_already_exists", "User already registered"),
        authException(HttpStatusCode.UnprocessableEntity, "weak_password", "Password should be at least 6 characters"),
        authException(HttpStatusCode.TooManyRequests, "over_request_rate_limit", "Request rate limit reached"),
        authException(HttpStatusCode.InternalServerError, "unexpected_failure", "database error"),
        restException(HttpStatusCode.Unauthorized, "Unauthorized", "JWT expired"),
        restException(HttpStatusCode.Forbidden, "Forbidden", "permission denied"),
        restException(HttpStatusCode.NotFound, "Not Found", "relation does not exist"),
        restException(HttpStatusCode.BadGateway, "Bad Gateway", "upstream"),
        // network
        UnknownHostException("abcdefghijklmnop.supabase.co"),
        SocketTimeoutException(leakyText),
        ConnectException(leakyText),
        IOException(leakyText),
        // serialization
        SerializationException(leakyText),
        // anything else, with the secrets in the message, in a cause, and nested
        IllegalStateException(leakyText),
        RuntimeException("outer", IllegalArgumentException(leakyText)),
        RuntimeException("outer", restException(HttpStatusCode.Unauthorized, "Unauthorized", leakyText)),
        UserFacingException("Profile setup failed. Please try again.", IllegalStateException(leakyText)),
        CancellationException(leakyText),
        RuntimeException()
    )

    private fun assertClean(rendered: String, source: Throwable) {
        FORBIDDEN_FRAGMENTS.forEach { fragment ->
            assertFalse(
                "'$rendered' (from ${source.javaClass.simpleName}) contains '$fragment'",
                rendered.contains(fragment, ignoreCase = true)
            )
        }
        assertFalse("'$rendered' contains a url", rendered.contains("https://", ignoreCase = true))
    }

    @Test
    fun `the corpus really does carry secrets in its raw text`() {
        val leaking = corpus().filter { t ->
            val raw = t.message.orEmpty()
            FORBIDDEN_FRAGMENTS.any { raw.contains(it, ignoreCase = true) }
        }
        assertTrue("expected most of the corpus to be leaky, got ${leaking.size}", leaking.size >= 10)
    }

    @Test
    fun `a rendered error never contains Bearer, Headers, supabase co or apikey`() {
        corpus().forEach { assertClean(it.toUserMessage(), it) }
    }

    @Test
    fun `a rendered tracking error never contains secrets`() {
        corpus().forEach { assertClean(it.toTrackingMessage(), it) }
    }

    @Test
    fun `a logged error never contains Bearer, Headers, supabase co or apikey`() {
        corpus().forEach { assertClean(it.toLogSummary(), it) }
    }

    @Test
    fun `every rendered error is one of the fixed messages or a UserFacingException text`() {
        corpus().forEach { t ->
            val rendered = t.toUserMessage()
            val expectedOwn = (t as? UserFacingException)?.userMessage
            assertTrue(
                "'$rendered' is not a known message",
                rendered in UserMessages.ALL || rendered == expectedOwn
            )
        }
    }
}
