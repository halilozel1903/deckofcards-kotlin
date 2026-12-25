package io.github.halilozel1903.deckofcards

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.util.concurrent.CopyOnWriteArrayList

/** Reads `src/test/resources/fixtures/<name>`. */
internal fun fixture(name: String): String =
    requireNotNull(MockDeckApi::class.java.getResource("/fixtures/$name")) { "No fixture $name" }.readText()

/** One canned answer: an HTTP status and a body (a fixture file name, or raw text when [raw]). */
internal data class Route(val status: Int, val body: String, val raw: Boolean = false)

internal fun ok(fixture: String) = Route(200, fixture)
internal fun status(code: Int, fixture: String) = Route(code, fixture)

/**
 * A client on a Ktor [MockEngine]. [routes] maps a url relative to the deck root, query included
 * (`"3p40paa87x90/draw/?count=2"`), to its answer; anything else is a 404 like Django's.
 */
internal class MockDeckApi(private val routes: Map<String, Route>) : AutoCloseable {
    val requests: MutableList<HttpRequestData> = CopyOnWriteArrayList()

    val engine = MockEngine { request ->
        requests += request
        val relative = request.url.toString().removePrefix(DeckOfCardsClient.DEFAULT_BASE_URL)
        val route = routes[relative]
        when {
            route == null -> respond("<h1>Not Found</h1>", HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, "text/html"))
            route.raw -> respond(route.body, HttpStatusCode.fromValue(route.status), headersOf(HttpHeaders.ContentType, "text/html"))
            else -> respond(
                fixture(route.body),
                HttpStatusCode.fromValue(route.status),
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
    }

    val client = DeckOfCardsClient {
        engine = this@MockDeckApi.engine
        retries = 0
    }

    /** Requested urls relative to the deck root. */
    val paths: List<String> get() = requests.map { it.url.toString().removePrefix(DeckOfCardsClient.DEFAULT_BASE_URL) }

    override fun close() {
        client.close()
        engine.close()
    }
}

internal const val DECK = "3p40paa87x90"

internal fun mockApi(vararg routes: Pair<String, Route>) = MockDeckApi(routes.toMap())
