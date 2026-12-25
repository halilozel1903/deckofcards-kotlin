package io.github.halilozel1903.deckofcards.transport

/**
 * Sends a GET request and returns the response, whatever its status. The client uses a Ktor based transport by
 * default; supply your own through `DeckOfCardsConfig.transport` to use another HTTP stack or to serve canned
 * responses in tests.
 *
 * Throw any exception when no response arrived; the client reports it as
 * [io.github.halilozel1903.deckofcards.DeckOfCardsException.Network].
 */
public fun interface DeckOfCardsTransport {
    public suspend fun get(url: String): TransportResponse
}

/** An HTTP response: its [status] code and its [body] text. */
public class TransportResponse(public val status: Int, public val body: String) {
    override fun toString(): String = "TransportResponse($status, ${body.take(80)})"
}
