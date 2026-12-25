package io.github.halilozel1903.deckofcards.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One playing card, as the Deck of Cards API returns it:
 *
 * ```json
 * {"code": "0H", "image": "https://deckofcardsapi.com/static/img/0H.png",
 *  "images": {"svg": "https://deckofcardsapi.com/static/img/0H.svg", "png": "https://deckofcardsapi.com/static/img/0H.png"},
 *  "value": "10", "suit": "HEARTS"}
 * ```
 *
 * The API writes a ten as `0` in [code] ("0H") and as "10" in [value]. Jokers are `X1` (black) and `X2` (red).
 */
@Serializable
public data class Card(
    /** Two characters: the rank ("A", "2" to "9", "0" for ten, "J", "Q", "K", "X" for a joker) and the suit. */
    val code: String,
    /** The rank. */
    val value: Rank,
    /** The suit; jokers have [Suit.BLACK] or [Suit.RED]. */
    val suit: Suit,
    /** The PNG image of the card face (226 x 314). Same as `images.png`. */
    val image: String,
    /** The face as SVG and PNG. */
    val images: CardImages,
) {
    /** The rank, named like a card instead of like the API's field. */
    val rank: Rank get() = value

    /** Whether this is one of the two jokers. */
    val isJoker: Boolean get() = value == Rank.JOKER

    /** Whether the card is red (hearts, diamonds or the red joker). */
    val isRed: Boolean get() = suit.isRed

    /** A short label such as "10♥", "A♠" or "Joker". */
    val label: String get() = if (isJoker) "Joker" else "${value.symbol}${suit.symbol}"

    /** A readable name such as "Ten of Hearts", "Ace of Spades" or "Red Joker". */
    val displayName: String
        get() = if (isJoker) "${suit.displayName} Joker" else "${value.displayName} of ${suit.displayName}"

    override fun toString(): String = code
}

/** Image urls of a card face. */
@Serializable
public data class CardImages(
    /** Vector image. */
    val svg: String,
    /** Bitmap image, 226 x 314. */
    val png: String,
)

/** A card rank. The serial names are the API's `value` strings. */
@Serializable
public enum class Rank(
    /** The rank's character in a card code; a ten is `0`. */
    public val code: Char,
    /** Shown on a card: "A", "2" to "10", "J", "Q", "K", or "★" for a joker. */
    public val symbol: String,
    /** Its value in blackjack. Aces count 1 here; [io.github.halilozel1903.deckofcards.blackjack.BlackjackHand] adds the soft 10. Jokers count 0. */
    public val blackjackValue: Int,
) {
    @SerialName("ACE") ACE('A', "A", 1),
    @SerialName("2") TWO('2', "2", 2),
    @SerialName("3") THREE('3', "3", 3),
    @SerialName("4") FOUR('4', "4", 4),
    @SerialName("5") FIVE('5', "5", 5),
    @SerialName("6") SIX('6', "6", 6),
    @SerialName("7") SEVEN('7', "7", 7),
    @SerialName("8") EIGHT('8', "8", 8),
    @SerialName("9") NINE('9', "9", 9),
    @SerialName("10") TEN('0', "10", 10),
    @SerialName("JACK") JACK('J', "J", 10),
    @SerialName("QUEEN") QUEEN('Q', "Q", 10),
    @SerialName("KING") KING('K', "K", 10),
    @SerialName("JOKER") JOKER('X', "★", 0),
    ;

    /** "Ace", "Two", ..., "King", "Joker". */
    public val displayName: String get() = name.lowercase().replaceFirstChar { it.uppercase() }

    /** Jack, queen or king. */
    public val isFace: Boolean get() = this == JACK || this == QUEEN || this == KING

    public companion object {
        /** The rank of a card code character, or `null` when there is none. */
        public fun fromCode(code: Char): Rank? = entries.firstOrNull { it.code == code.uppercaseChar() }
    }
}

/** A suit. The serial names are the API's `suit` strings; jokers have a colour instead of a suit. */
@Serializable
public enum class Suit(
    /** The suit's character in a card code. */
    public val code: Char,
    /** "♠", "♥", "♦", "♣"; empty for the joker colours. */
    public val symbol: String,
    /** Red suits and the red joker. */
    public val isRed: Boolean,
) {
    @SerialName("SPADES") SPADES('S', "♠", false),
    @SerialName("HEARTS") HEARTS('H', "♥", true),
    @SerialName("DIAMONDS") DIAMONDS('D', "♦", true),
    @SerialName("CLUBS") CLUBS('C', "♣", false),

    /** The black joker, `X1`. */
    @SerialName("BLACK") BLACK('1', "", false),

    /** The red joker, `X2`. */
    @SerialName("RED") RED('2', "", true),
    ;

    /** "Spades", "Hearts", ..., "Black", "Red". */
    public val displayName: String get() = name.lowercase().replaceFirstChar { it.uppercase() }

    /** Whether this is one of the four real suits rather than a joker colour. */
    public val isStandard: Boolean get() = this != BLACK && this != RED

    public companion object {
        /** The four real suits, in the order of a new deck: spades, diamonds, clubs, hearts. */
        public val standard: List<Suit> = listOf(SPADES, DIAMONDS, CLUBS, HEARTS)

        /** The suit of a card code character, or `null` when there is none. */
        public fun fromCode(code: Char): Suit? = entries.firstOrNull { it.code == code.uppercaseChar() }
    }
}
