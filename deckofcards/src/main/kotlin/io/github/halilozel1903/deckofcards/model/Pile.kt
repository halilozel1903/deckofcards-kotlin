package io.github.halilozel1903.deckofcards.model

/** One named pile of a deck. */
public data class Pile(
    val name: String,
    /** How many cards are in the pile. */
    val remaining: Int,
    /** The cards from bottom to top, when the response lists them (`list` endpoints); `null` otherwise. */
    val cards: List<Card>?,
)

/** The piles of a deck after a pile operation. */
public data class Piles(
    val deckId: String,
    /** Cards still in the deck, or `null` when the response does not say. */
    val remaining: Int?,
    /** Every pile of the deck, by name. */
    val piles: Map<String, Pile>,
) {
    /** The pile called [name], or `null`. */
    public operator fun get(name: String): Pile? = piles[name]
}

/** The cards drawn from a pile, and the piles afterwards. */
public data class PileDraw(
    val deckId: String,
    val cards: List<Card>,
    /** Every pile of the deck after the draw. The API does not report the deck's remaining count here. */
    val piles: Map<String, Pile>,
)

/** Where [io.github.halilozel1903.deckofcards.DeckOfCardsClient.drawFromPile] takes cards from. */
public enum class PileSide(internal val pathSegment: String?) {
    /** The top: the cards added last. */
    Top(null),

    /** The bottom: the cards added first. */
    Bottom("bottom"),

    /** Random positions in the pile. */
    Random("random"),
}
