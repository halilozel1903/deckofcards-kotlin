package io.github.halilozel1903.deckofcards.model

/** A deck on the server, identified by [deckId]. Keep the id to draw from it later; unused decks expire after two weeks. */
public data class Deck(
    /** The id the API generated, such as "3p40paa87x90". */
    val deckId: String,
    /** Cards still in the deck (not drawn and not in a pile). */
    val remaining: Int,
    /** Whether the deck was shuffled, or `null` when the response does not say (the `return` endpoint). */
    val shuffled: Boolean?,
)

/** The cards of a draw, and what is left in the deck. */
public data class Draw(
    val deckId: String,
    /** The drawn cards, from the top of the deck. */
    val cards: List<Card>,
    /** Cards still in the deck. */
    val remaining: Int,
)
