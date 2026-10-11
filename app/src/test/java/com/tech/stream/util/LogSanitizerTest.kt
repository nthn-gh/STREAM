package com.tech.stream.util

import io.ktor.http.HttpStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class LogSanitizerTest {

    private val supabaseDump =
        "invalid_credentials (Invalid login credentials)\n" +
            "URL: $FAKE_URL\n" +
            "Headers: [Authorization=$FAKE_BEARER, apikey=sb_publishable_FAKEKEY1234567890]\n" +
            "Http Method: POST"

    @Test
    fun `keeps only the first line of a supabase failure`() {
        assertEquals("invalid_credentials (Invalid login credentials)", sanitizeLogMessage(supabaseDump))
    }

    @Test
    fun `cuts a URL or Headers part that sits on the first line`() {
        assertEquals("Bad request", sanitizeLogMessage("Bad request URL: $FAKE_URL"))
        assertEquals("Bad request", sanitizeLogMessage("Bad request Headers: [apikey=abc]"))
        assertEquals("Bad request", sanitizeLogMessage("Bad request\nURL: $FAKE_URL"))
        assertEquals("Bad request", sanitizeLogMessage("Bad request url: $FAKE_URL"))
    }

    @Test
    fun `redacts urls hosts bearer tokens and apikeys that are left`() {
        val timeout = sanitizeLogMessage("Request timeout has expired [url=$FAKE_URL, request_timeout=10000 ms]")
        assertFalse(timeout, timeout.contains("supabase.co"))
        assertFalse(timeout, timeout.contains("https://"))

        val bearer = sanitizeLogMessage("failed with $FAKE_BEARER then stopped")
        assertFalse(bearer, bearer.contains("Bearer"))
        assertFalse(bearer, bearer.contains("eyJ"))

        val key = sanitizeLogMessage("rejected apikey=sb_publishable_FAKEKEY1234567890 for request")
        assertFalse(key, key.contains("sb_publishable"))
        assertFalse(key, key.contains("apikey"))

        val bareJwt = sanitizeLogMessage("token eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiJ9.c2ln was bad")
        assertFalse(bareJwt, bareJwt.contains("eyJ"))

        val host = sanitizeLogMessage("Failed to connect to abcdefghijklmnop.supabase.co/1.2.3.4:443")
        assertFalse(host, host.contains("supabase.co"))
    }

    @Test
    fun `null blank and empty first lines become a placeholder`() {
        assertEquals("(no message)", sanitizeLogMessage(null))
        assertEquals("(no message)", sanitizeLogMessage(""))
        assertEquals("(no message)", sanitizeLogMessage("   "))
        assertEquals("(no message)", sanitizeLogMessage("\nURL: $FAKE_URL"))
        assertEquals("(no message)", sanitizeLogMessage("URL: $FAKE_URL"))
    }

    @Test
    fun `long lines are shortened`() {
        val result = sanitizeLogMessage("x".repeat(1000))
        assertTrue(result.length <= 203)
        assertTrue(result.endsWith("..."))
    }

    @Test
    fun `plain short messages pass through unchanged`() {
        assertEquals("Read timed out", sanitizeLogMessage("Read timed out"))
    }

    @Test
    fun `log summary has the exception class and a clean first line`() {
        val summary = SocketTimeoutException("Read timed out").toLogSummary()
        assertEquals("java.net.SocketTimeoutException: Read timed out", summary)
    }

    @Test
    fun `log summary of a real supabase failure has no secret-shaped text`() {
        val e = authException(HttpStatusCode.BadRequest, "invalid_credentials", "Invalid login credentials")
        assertTrue("fixture should leak through message", e.message.orEmpty().contains("Bearer"))
        val summary = e.toLogSummary()
        assertTrue(summary, summary.startsWith("io.github.jan.supabase.auth.exception.AuthRestException: "))
        FORBIDDEN_FRAGMENTS.forEach { assertFalse("'$summary' contains '$it'", summary.contains(it, ignoreCase = true)) }
        assertFalse(summary, summary.contains("\n"))
    }

    @Test
    fun `log summary of network and generic failures has no url`() {
        listOf(
            UnknownHostException("abcdefghijklmnop.supabase.co"),
            IllegalStateException("Failed at $FAKE_URL with $FAKE_BEARER")
        ).forEach { e ->
            val summary = e.toLogSummary()
            FORBIDDEN_FRAGMENTS.forEach { assertFalse("'$summary' contains '$it'", summary.contains(it, ignoreCase = true)) }
        }
    }
}
