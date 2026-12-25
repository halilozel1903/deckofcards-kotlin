package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.transport.DeckOfCardsTransport
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine

/** Settings for [DeckOfCardsClient], set in its builder block. */
public class DeckOfCardsConfig internal constructor() {
    /** The deck endpoint root. Change it for a self-hosted copy of the API. */
    public var baseUrl: String = DeckOfCardsClient.DEFAULT_BASE_URL

    /**
     * The Ktor engine. `null` uses CIO. Pass `OkHttp.create()` (add `io.ktor:ktor-client-okhttp`) to share your
     * app's OkHttp stack, or a `MockEngine` in tests. The client does not close an engine you pass.
     */
    public var engine: HttpClientEngine? = null

    /** A ready Ktor client to use as is, instead of [engine]. [requestTimeoutMillis] and [retries] then do not apply. */
    public var httpClient: HttpClient? = null

    /** Replaces HTTP entirely. */
    public var transport: DeckOfCardsTransport? = null

    /** Sent with every request. */
    public var userAgent: String = "deckofcards-kotlin/1.0.0 (+https://github.com/halilozel1903/deckofcards-kotlin)"

    /** Timeout of one request, in milliseconds. */
    public var requestTimeoutMillis: Long = 20_000

    /**
     * Retries, with exponential backoff, on 5xx responses and on connection failures. Timeouts are not retried: a
     * draw that timed out may still have taken cards from the deck.
     */
    public var retries: Int = 2
}
