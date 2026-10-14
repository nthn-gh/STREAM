package com.tech.stream.data.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf

/** One request the app sent to the (fake) server. */
internal class SentRequest(
    val method: String,
    val path: String,
    val query: String,
    val body: String,
    val prefer: String?
) {
    override fun toString() = "$method $path?$query body=$body prefer=$prefer"
}

internal class FakeReply(val status: HttpStatusCode, val json: String)

internal fun ok(json: String) = FakeReply(HttpStatusCode.OK, json)
internal fun created() = FakeReply(HttpStatusCode.Created, "")

/**
 * A Supabase client whose HTTP engine is a fake server: every request the app makes is recorded exactly
 * as sent (method, path, query, JSON body, Prefer header) and answered by [reply]. Nothing leaves the test.
 */
internal class MockSupabase(reply: (SentRequest) -> FakeReply) {
    val sent = mutableListOf<SentRequest>()

    val client: SupabaseClient = createSupabaseClient("https://example.supabase.co", "anon-key") {
        httpEngine = MockEngine { request ->
            val body = when (val content = request.body) {
                is TextContent -> content.text
                is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
                else -> ""
            }
            val sentRequest = SentRequest(
                method = request.method.value,
                path = request.url.encodedPath,
                query = request.url.encodedQuery,
                body = body,
                prefer = request.headers["Prefer"]
            )
            sent += sentRequest
            val r = reply(sentRequest)
            respond(r.json, r.status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        install(Postgrest)
    }
}
