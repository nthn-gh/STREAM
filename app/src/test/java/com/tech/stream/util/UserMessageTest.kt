package com.tech.stream.util

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

class UserMessageTest {

    // ---- supabase REST failures (real RestException / AuthRestException objects) ----------------

    @Test
    fun `the fixture really reproduces the leak the mapper exists for`() {
        val e = authException(HttpStatusCode.BadRequest, "invalid_credentials", "Invalid login credentials")
        val raw = e.message.orEmpty()
        assertTrue("fixture should carry the request dump: $raw", raw.contains("Headers:"))
        assertTrue(raw.contains("Bearer"))
        assertTrue(raw.contains("supabase.co"))
    }

    @Test
    fun `wrong password maps to incorrect email or password`() {
        val e = authException(HttpStatusCode.BadRequest, "invalid_credentials", "Invalid login credentials")
        assertEquals("Incorrect email or password.", e.toUserMessage())
    }

    @Test
    fun `invalid_grant style credential errors also map to incorrect email or password`() {
        val e = authException(HttpStatusCode.BadRequest, "invalid_grant", "Invalid login credentials")
        assertEquals(UserMessages.INVALID_CREDENTIALS, e.toUserMessage())
    }

    @Test
    fun `unconfirmed email maps to a confirm your email message`() {
        val e = authException(HttpStatusCode.BadRequest, "email_not_confirmed", "Email not confirmed")
        assertEquals(UserMessages.EMAIL_NOT_CONFIRMED, e.toUserMessage())
    }

    @Test
    fun `existing user maps to an account already exists message`() {
        val code = authException(HttpStatusCode.UnprocessableEntity, "user_already_exists", "User already registered")
        assertEquals(UserMessages.USER_EXISTS, code.toUserMessage())
        val emailExists = authException(HttpStatusCode.UnprocessableEntity, "email_exists", "Email address already exists")
        assertEquals(UserMessages.USER_EXISTS, emailExists.toUserMessage())
    }

    @Test
    fun `weak password maps to a password message`() {
        val e = authException(HttpStatusCode.UnprocessableEntity, "weak_password", "Password should be at least 6 characters")
        assertEquals(UserMessages.WEAK_PASSWORD, e.toUserMessage())
    }

    @Test
    fun `rate limiting maps to wait and retry`() {
        val byStatus = restException(HttpStatusCode.TooManyRequests, "Too Many Requests", "slow down")
        assertEquals(UserMessages.RATE_LIMITED, byStatus.toUserMessage())
        val byCode = authException(HttpStatusCode.TooManyRequests, "over_request_rate_limit", "Request rate limit reached")
        assertEquals(UserMessages.RATE_LIMITED, byCode.toUserMessage())
    }

    @Test
    fun `401 asks to sign in again and 403 says no access`() {
        assertEquals(
            "Please sign in again.",
            restException(HttpStatusCode.Unauthorized, "Unauthorized", "JWT expired").toUserMessage()
        )
        assertEquals(
            "You don't have access to that.",
            restException(HttpStatusCode.Forbidden, "Forbidden", "permission denied for table patients").toUserMessage()
        )
    }

    @Test
    fun `other 4xx and 5xx map to the generic message`() {
        listOf(
            HttpStatusCode.BadRequest, HttpStatusCode.NotFound, HttpStatusCode.Conflict,
            HttpStatusCode.InternalServerError, HttpStatusCode.BadGateway, HttpStatusCode.ServiceUnavailable
        ).forEach { status ->
            assertEquals(
                "Something went wrong. Please try again.",
                restException(status, "Error", "details nobody should see").toUserMessage()
            )
        }
    }

    // ---- network ---------------------------------------------------------------------------------

    @Test
    fun `network failures map to a connection message`() {
        val network = "Can't reach the server. Check your connection."
        listOf(
            UnknownHostException("abcdefghijklmnop.supabase.co"),
            SocketTimeoutException("Read timed out"),
            ConnectException("Failed to connect to abcdefghijklmnop.supabase.co/1.2.3.4:443"),
            IOException("Software caused connection abort"),
            // Ktor's HttpRequestTimeoutException / ConnectTimeoutException are IOExceptions; a differently
            // typed *TimeoutException is still treated as network by name.
            RequestTimeoutException("Request timeout has expired [url=$FAKE_URL, request_timeout=10000 ms]")
        ).forEach { assertEquals(network, it.toUserMessage()) }
    }

    @Test
    fun `a wrapped network failure is still a network failure`() {
        val wrapped = IllegalStateException("Failed to load plan from public.exercise_plans", UnknownHostException("x"))
        assertEquals(UserMessages.NETWORK, wrapped.toUserMessage())
    }

    @Test
    fun `a wrapped 401 still asks to sign in again`() {
        val wrapped = RuntimeException("outer", restException(HttpStatusCode.Unauthorized, "Unauthorized", "JWT expired"))
        assertEquals(UserMessages.SIGN_IN_AGAIN, wrapped.toUserMessage())
    }

    // ---- serialization and everything else -----------------------------------------------------

    @Test
    fun `serialization failures map to unexpected response`() {
        val e = SerializationException("Unexpected JSON token at offset 0: $FAKE_URL")
        assertEquals("Unexpected response from the server.", e.toUserMessage())
    }

    @Test
    fun `camera and pose failures all map to the tracking message`() {
        val tracking = "Tracking couldn't start. Close other camera apps and try again."
        assertEquals(tracking, RuntimeException("Camera in use by another app").toTrackingMessage())
        assertEquals(tracking, IllegalStateException("MediaPipe: graph failed to start").toTrackingMessage())
        assertEquals(tracking, UserMessages.TRACKING)
    }

    @Test
    fun `anything else maps to the generic message and never echoes its text`() {
        val e = IllegalStateException("secret $FAKE_BEARER at $FAKE_URL")
        assertEquals("Something went wrong. Please try again.", e.toUserMessage())
        assertEquals(UserMessages.GENERIC, CancellationException("cancelled").toUserMessage())
        assertEquals(UserMessages.GENERIC, RuntimeException().toUserMessage())
    }

    @Test
    fun `a UserFacingException shows its own text and hides its cause`() {
        val e = UserFacingException(
            "Profile setup failed. Can't reach the server. Check your connection.",
            IllegalStateException("raw $FAKE_BEARER")
        )
        assertEquals("Profile setup failed. Can't reach the server. Check your connection.", e.toUserMessage())
    }

    @Test
    fun `a cause cycle does not loop forever`() {
        val a = RuntimeException("a")
        val b = RuntimeException("b", a)
        a.initCause(b)
        assertEquals(UserMessages.GENERIC, a.toUserMessage())
    }

    // ---- flow-control helper -------------------------------------------------------------------

    @Test
    fun `isUserAlreadyExists recognises supabase and text variants`() {
        assertTrue(authException(HttpStatusCode.UnprocessableEntity, "user_already_exists", "User already registered").isUserAlreadyExists())
        assertTrue(IllegalStateException("User already registered").isUserAlreadyExists())
        assertFalse(authException(HttpStatusCode.BadRequest, "invalid_credentials", "Invalid login credentials").isUserAlreadyExists())
        assertFalse(UnknownHostException("x").isUserAlreadyExists())
    }

    // ---- closed output set ---------------------------------------------------------------------

    @Test
    fun `no fixed message contains a secret-shaped fragment`() {
        UserMessages.ALL.forEach { message ->
            FORBIDDEN_FRAGMENTS.forEach { fragment ->
                assertFalse("'$message' contains '$fragment'", message.contains(fragment, ignoreCase = true))
            }
        }
    }

    private class RequestTimeoutException(message: String) : RuntimeException(message)
}
