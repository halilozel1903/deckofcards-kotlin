package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.model.Card

/** Every failure of [DeckOfCardsClient]. Catch the subclasses you care about, or all of them. */
public sealed class DeckOfCardsException(
    /** The requested url. */
    public val url: String,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    /** There is no deck with that id (it never existed, or it expired after two weeks without use). */
    public class DeckNotFound(url: String) : DeckOfCardsException(url, "Deck ID does not exist: $url")

    /**
     * A draw asked for more cards than the deck or pile holds. When drawing from a deck, the API still hands out the
     * cards that were left: they are in [cards] and no longer in the deck. Drawing from a pile takes nothing.
     */
    public class NotEnoughCards(
        url: String,
        /** The API's message, such as "Not enough cards remaining to draw 4 additional". */
        public val error: String,
        /** The cards that were drawn anyway; empty for piles. */
        public val cards: List<Card>,
        /** Cards left in the deck, when the response says. */
        public val remaining: Int?,
    ) : DeckOfCardsException(url, error)

    /** The API answered `"success": false` with an [error], such as "The pile, discard does not exist.". */
    public class Api(url: String, public val status: Int, public val error: String) :
        DeckOfCardsException(url, "$error ($url)")

    /** The API answered with an unsuccessful [status] and no error message (5xx, 429, ...). */
    public class Http(url: String, public val status: Int) : DeckOfCardsException(url, "HTTP $status for $url")

    /** The request failed before a response arrived (offline, timeout, DNS). */
    public class Network(url: String, cause: Throwable) :
        DeckOfCardsException(url, "Request failed for $url: ${cause.message ?: cause::class.simpleName}", cause)

    /** The response was not the JSON this library expects. */
    public class Decoding(url: String, cause: Throwable) :
        DeckOfCardsException(url, "Could not decode the response of $url: ${cause.message}", cause)
}
