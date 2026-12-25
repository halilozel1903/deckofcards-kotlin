package io.github.halilozel1903.deckofcards.transport

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import java.net.ConnectException
import java.net.UnknownHostException

/** The default transport: GET requests with Ktor. Closes the client only when it created it. */
internal class KtorTransport(
    httpClient: HttpClient?,
    engine: HttpClientEngine?,
    private val userAgent: String,
    requestTimeoutMillis: Long,
    retries: Int,
) : DeckOfCardsTransport, AutoCloseable {

    private val ownsClient = httpClient == null
    private val client: HttpClient = httpClient ?: run {
        val setup: HttpClientConfig<*>.() -> Unit = {
            expectSuccess = false
            install(HttpTimeout) {
                this.requestTimeoutMillis = requestTimeoutMillis
            }
            if (retries > 0) {
                install(HttpRequestRetry) {
                    // Draws change the deck, so only retry when the request cannot have reached the server
                    // (connection refused, unknown host) or the server failed (5xx).
                    retryOnServerErrors(maxRetries = retries)
                    retryOnExceptionIf(maxRetries = retries) { _, cause -> cause.isConnectFailure() }
                    exponentialDelay()
                }
            }
        }
        if (engine != null) HttpClient(engine, setup) else HttpClient(CIO, setup)
    }

    override suspend fun get(url: String): TransportResponse {
        val response = client.get(url) {
            header(HttpHeaders.UserAgent, userAgent)
            accept(ContentType.Application.Json)
        }
        return TransportResponse(response.status.value, response.bodyAsText())
    }

    override fun close() {
        if (ownsClient) client.close()
    }
}

private fun Throwable.isConnectFailure(): Boolean {
    var current: Throwable? = this
    while (current != null) {
        if (current is ConnectException || current is UnknownHostException) return true
        if (current::class.simpleName == "ConnectTimeoutException") return true
        current = current.cause
    }
    return false
}
