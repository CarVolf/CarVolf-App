package com.carvolf.carvolfapp.shared.api

import com.carvolf.carvolfapp.shared.data.DataException
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject

/**
 * A call that failed. [status] is null when there was no answer, or none the app could read. [code] is the API's own
 * word for what is wrong.
 */
internal class ApiException(message: String, kind: Kind, val status: Int? = null, val code: String? = null) : DataException(message, kind)

/** Sends one request to /api/customer/v1 and reads the answer. Throws [ApiException] and nothing else. */
internal class CustomerClient(baseUrl: String, private val userAgent: String, engine: HttpClientEngine) {
    private val root = "${baseUrl.trimEnd('/')}/api/customer/v1"

    /** Unknown fields are ignored: the server can add some first. Nulls are left out of what is sent. */
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val http = HttpClient(engine) {
        expectSuccess = false
        // The API never redirects, and the token must not follow one.
        followRedirects = false
        install(HttpTimeout) {
            connectTimeoutMillis = 15_000
            // Long enough for a server that has to wake up first.
            socketTimeoutMillis = 30_000
            requestTimeoutMillis = 30_000
        }
    }

    fun <B> encode(serializer: KSerializer<B>, body: B): String = json.encodeToString(serializer, body)

    /**
     * [path] never holds a number, a name or a search: those go in [body]. [read] makes the app's model, and an answer
     * it can't read is a failure like any other.
     */
    suspend fun <T, R> send(
        method: HttpMethod,
        path: String,
        token: String?,
        answer: KSerializer<T>,
        body: String? = null,
        idempotencyKey: String? = null,
        read: (T) -> R,
    ): R {
        val (status, text) = guarded(method, path, OFFLINE) {
            val response = http.request("$root/$path") {
                this.method = method
                header(HttpHeaders.UserAgent, userAgent)
                header(HttpHeaders.Accept, "application/json")
                token?.let(::bearerAuth)
                idempotencyKey?.let { header("Idempotency-Key", it) }
                body?.let { setBody(TextContent(it, ContentType.Application.Json)) }
            }
            response.status to response.bodyAsText()
        }
        if (!status.isSuccess()) throw failure(status.value, text)
        return guarded(method, path, UNREADABLE) { read(json.decodeFromJsonElement(answer, json.parseToJsonElement(text).jsonObject["data"] ?: JsonNull)) }
    }

    private suspend inline fun <R> guarded(method: HttpMethod, path: String, message: String, work: () -> R): R = try {
        work()
    } catch (e: Exception) {
        // The screen no longer wants it. Ktor can also report a timeout as a cancellation, and that is a failure.
        currentCoroutineContext().ensureActive()
        // Only the kind of failure: its own message can quote what was sent or received.
        println("CarVolf API: ${method.value} $path failed: ${e::class.simpleName}")
        throw ApiException(message, DataException.Kind.Unavailable)
    }

    private fun failure(status: Int, text: String): ApiException {
        val error = try { json.decodeFromString(ErrorBody.serializer(), text).error } catch (_: IllegalArgumentException) { null }
        val kind = when (status) {
            404 -> DataException.Kind.NotFound
            in 400..499 -> DataException.Kind.Rejected
            else -> DataException.Kind.Unavailable
        }
        return ApiException(error?.message?.takeIf { it.isNotBlank() } ?: NO_REASON, kind, status, error?.code)
    }

    private companion object {
        const val OFFLINE = "Could not connect. Check your internet and try again."
        const val NO_REASON = "CarVolf could not answer. Try again in a minute."
        const val UNREADABLE = "This app could not read the answer. Update the app, then try again."
    }
}
