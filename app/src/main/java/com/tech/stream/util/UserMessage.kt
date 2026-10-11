package com.tech.stream.util

import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.exceptions.SupabaseEncodingException
import kotlinx.serialization.SerializationException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Every string a failure can be turned into for the screen. Raw exception text (supabase-kt puts the
 * request URL and all request headers, including the bearer token and apikey, into `message`) must
 * never reach UI state; code that shows an error shows one of these, or a [UserFacingException] message.
 */
object UserMessages {
    const val INVALID_CREDENTIALS = "Incorrect email or password."
    const val EMAIL_NOT_CONFIRMED = "Please confirm your email address, then try again."
    const val USER_EXISTS = "An account with this email already exists."
    const val WEAK_PASSWORD = "That password is too weak. Choose a longer password that is harder to guess."
    const val RATE_LIMITED = "Too many attempts. Please wait a moment and try again."
    const val SIGN_IN_AGAIN = "Please sign in again."
    const val NO_ACCESS = "You don't have access to that."
    const val NETWORK = "Can't reach the server. Check your connection."
    const val UNEXPECTED_RESPONSE = "Unexpected response from the server."
    const val TRACKING = "Tracking couldn't start. Close other camera apps and try again."
    const val GENERIC = "Something went wrong. Please try again."

    /** The closed set of strings [toUserMessage] and [toTrackingMessage] can produce on their own. */
    val ALL: List<String> = listOf(
        INVALID_CREDENTIALS, EMAIL_NOT_CONFIRMED, USER_EXISTS, WEAK_PASSWORD, RATE_LIMITED,
        SIGN_IN_AGAIN, NO_ACCESS, NETWORK, UNEXPECTED_RESPONSE, TRACKING, GENERIC
    )
}

/**
 * A failure whose [userMessage] was written for the user. Its [cause] keeps the real exception for
 * logging; the cause is never shown.
 */
open class UserFacingException(
    val userMessage: String,
    cause: Throwable? = null
) : Exception(userMessage, cause)

/** What the mapper needs from a supabase REST failure. [key] is the lower-cased error text and code, letters and digits only. */
internal data class RestFailure(val status: Int, val key: String)

internal fun classifyRest(failure: RestFailure): String {
    val k = failure.key
    return when {
        "invalidcredentials" in k || "invalidlogincredentials" in k || "invalidgrant" in k ->
            UserMessages.INVALID_CREDENTIALS
        "emailnotconfirmed" in k -> UserMessages.EMAIL_NOT_CONFIRMED
        "useralreadyexists" in k || "emailexists" in k || "alreadyregistered" in k ||
            "alreadybeenregistered" in k -> UserMessages.USER_EXISTS
        "weakpassword" in k -> UserMessages.WEAK_PASSWORD
        failure.status == 429 || "ratelimit" in k -> UserMessages.RATE_LIMITED
        failure.status == 401 -> UserMessages.SIGN_IN_AGAIN
        failure.status == 403 -> UserMessages.NO_ACCESS
        else -> UserMessages.GENERIC
    }
}

private fun restKey(e: RestException): String {
    val code = (e as? AuthRestException)?.errorCode?.name
    return listOfNotNull(e.error, e.description, code)
        .joinToString(" ")
        .lowercase()
        .filter { it.isLetterOrDigit() }
}

private fun classify(t: Throwable): String? = when {
    t is UserFacingException -> t.userMessage
    t is CancellationException -> null
    t is RestException -> classifyRest(RestFailure(t.statusCode, restKey(t)))
    t is SerializationException || t is SupabaseEncodingException -> UserMessages.UNEXPECTED_RESPONSE
    // UnknownHost, SocketTimeout, Connect, SSL, supabase HttpRequestException and Ktor's timeouts are all IOExceptions.
    t is IOException || t.javaClass.simpleName.endsWith("TimeoutException") -> UserMessages.NETWORK
    else -> null
}

/**
 * The only text a failure may become on screen. Walks the cause chain (a wrapper around a network
 * error is still a network error) and falls back to a generic message; never reads `message`.
 */
fun Throwable.toUserMessage(): String {
    var current: Throwable? = this
    var depth = 0
    while (current != null && depth < MAX_CAUSE_DEPTH) {
        classify(current)?.let { return it }
        val next = current.cause
        current = if (next === current) null else next
        depth++
    }
    return UserMessages.GENERIC
}

/** Camera and pose-model failures are all shown as the same plain sentence; details go to the log only. */
@Suppress("UnusedReceiverParameter")
fun Throwable.toTrackingMessage(): String = UserMessages.TRACKING

/** True when sign-up failed only because the account already exists (used for flow control, never shown). */
fun Throwable.isUserAlreadyExists(): Boolean =
    toUserMessage() == UserMessages.USER_EXISTS ||
        generateSequence(this) { it.cause }.take(MAX_CAUSE_DEPTH)
            .any { it.message?.contains("already registered", ignoreCase = true) == true }

// ---- Log sanitizer -----------------------------------------------------------------------------

private const val MAX_CAUSE_DEPTH = 6
private const val MAX_LOG_LINE = 200

private val CUT_AT_REQUEST_DUMP = Regex("""\s*\b(?:URL|Headers|Http Method)\s*:.*$""", RegexOption.IGNORE_CASE)
private val BEARER = Regex("""(?i)\bbearer\s+[A-Za-z0-9._~+/=-]+""")
private val CREDENTIAL_PAIR = Regex("""(?i)\b(?:apikey|api[-_ ]key|authorization)\b\s*[=:]\s*\S+""")
private val JWT = Regex("""eyJ[A-Za-z0-9_-]{10,}(?:\.[A-Za-z0-9_-]+)*""")
private val URL = Regex("""(?i)\bhttps?://\S+""")
private val SUPABASE_HOST = Regex("""(?i)\b[a-z0-9-]+\.supabase\.(?:co|in)\b""")

/**
 * The first line of [raw], cut off before any `URL:` / `Headers:` / `Http Method:` part, with anything
 * token- or URL-shaped that is left replaced, and shortened. Safe to write to logcat.
 */
fun sanitizeLogMessage(raw: String?): String {
    if (raw.isNullOrBlank()) return "(no message)"
    var line = raw.lineSequence().first()
    line = CUT_AT_REQUEST_DUMP.replace(line, "")
    line = BEARER.replace(line, "[redacted]")
    line = CREDENTIAL_PAIR.replace(line, "[redacted]")
    line = JWT.replace(line, "[redacted]")
    line = URL.replace(line, "[url]")
    line = SUPABASE_HOST.replace(line, "[host]")
    line = line.trim()
    if (line.isEmpty()) return "(no message)"
    return if (line.length > MAX_LOG_LINE) line.take(MAX_LOG_LINE) + "..." else line
}

/** "fully.qualified.ClassName: first line of the message", sanitized. This is what the logs record. */
fun Throwable.toLogSummary(): String = "${javaClass.name}: ${sanitizeLogMessage(message)}"
