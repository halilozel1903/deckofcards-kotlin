package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.model.Rank
import io.github.halilozel1903.deckofcards.model.Suit

/**
 * Card codes as the API writes them: rank then suit, with `0` for a ten ("AS", "0H", "KD") and `X1`, `X2` for the
 * black and red jokers. Use these to build partial decks and to name cards for piles.
 *
 * ```kotlin
 * val faces = CardCodes.of(ranks = listOf(Rank.JACK, Rank.QUEEN, Rank.KING))   // 12 codes
 * client.newPartialDeck(faces + "AS")
 * ```
 */
public object CardCodes {
    /** The black joker. */
    public const val BLACK_JOKER: String = "X1"

    /** The red joker. */
    public const val RED_JOKER: String = "X2"

    /** The 52 codes of a standard deck in the order of a new, unshuffled deck: spades, diamonds, clubs, hearts, each ace to king. */
    public val standard: List<String> = of()

    /** The two joker codes. */
    public val jokers: List<String> = listOf(BLACK_JOKER, RED_JOKER)

    /** The code of [rank] of [suit], such as "0H" for the ten of hearts. */
    public fun of(rank: Rank, suit: Suit): String {
        require(rank != Rank.JOKER && suit.isStandard) { "Use BLACK_JOKER or RED_JOKER for jokers" }
        return "${rank.code}${suit.code}"
    }

    /** Every code with one of [ranks] and one of [suits], suit by suit in the order given. */
    public fun of(
        ranks: Collection<Rank> = Rank.entries.filter { it != Rank.JOKER },
        suits: Collection<Suit> = Suit.standard,
    ): List<String> = buildList<String> {
        for (suit in suits) for (rank in ranks) add(of(rank, suit))
    }

    /** Whether [code] names a card of a standard deck or a joker (case does not matter). */
    public fun isValid(code: String): Boolean = parse(code) != null

    /** The rank and suit of [code], or `null` when it is not a card code. */
    public fun parse(code: String): Pair<Rank, Suit>? {
        val upper = code.trim().uppercase()
        if (upper == BLACK_JOKER) return Rank.JOKER to Suit.BLACK
        if (upper == RED_JOKER) return Rank.JOKER to Suit.RED
        if (upper.length != 2) return null
        val rank = Rank.fromCode(upper[0])?.takeIf { it != Rank.JOKER } ?: return null
        val suit = Suit.fromCode(upper[1])?.takeIf { it.isStandard } ?: return null
        return rank to suit
    }

    /** Upper-cases [codes] and checks that each one is a card code. */
    internal fun normalize(codes: Collection<String>): List<String> {
        require(codes.isNotEmpty()) { "Name at least one card" }
        return codes.map { code ->
            require(isValid(code)) { "\"$code\" is not a card code (examples: AS, 0H, KD, X1)" }
            code.trim().uppercase()
        }
    }
}
