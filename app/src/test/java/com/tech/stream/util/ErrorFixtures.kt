package com.tech.stream.util

import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.HttpClient
import io.ktor.client.call.HttpClientCall
import io.ktor.client.engine.android.Android
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.statement.HttpResponse
import io.ktor.http.Headers
import io.ktor.http.HttpMethod
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.content.OutgoingContent
import io.ktor.util.Attributes
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.InternalAPI
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.Job
import kotlin.coroutines.EmptyCoroutineContext

/** Strings that must never reach the screen or logcat. */
val FORBIDDEN_FRAGMENTS = listOf("Bearer", "Headers:", "supabase.co", "apikey")

const val FAKE_URL = "https://abcdefghijklmnop.supabase.co/auth/v1/token?grant_type=password"
const val FAKE_BEARER = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiJ9.c2lnbmF0dXJl"

/** A real Ktor [HttpResponse] with the given status, carrying request headers like the ones supabase-kt dumps. */
@OptIn(InternalAPI::class)
fun fakeResponse(status: HttpStatusCode): HttpResponse {
    val client = HttpClient(Android)
    val requestData = HttpRequestData(
        Url(FAKE_URL),
        HttpMethod.Post,
        Headers.build {
            append("Authorization", FAKE_BEARER)
            append("apikey", "sb_publishable_FAKEKEY1234567890")
        },
        object : OutgoingContent.NoContent() {},
        Job(),
        Attributes()
    )
    val responseData = HttpResponseData(
        status,
        GMTDate(),
        Headers.Empty,
        HttpProtocolVersion.HTTP_1_1,
        ByteReadChannel(ByteArray(0)),
        EmptyCoroutineContext
    )
    return HttpClientCall(client, requestData, responseData).response
}

fun restException(status: HttpStatusCode, error: String, description: String): RestException =
    RestException(error, description, fakeResponse(status))

fun authException(status: HttpStatusCode, code: String, description: String): AuthRestException =
    AuthRestException(code, description, fakeResponse(status))
