package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.model.ApiResponse
import io.github.halilozel1903.deckofcards.model.Card
import io.github.halilozel1903.deckofcards.model.Deck
import io.github.halilozel1903.deckofcards.model.Draw
import io.github.halilozel1903.deckofcards.model.PileDraw
import io.github.halilozel1903.deckofcards.model.PileSide
import io.github.halilozel1903.deckofcards.model.Piles
import io.github.halilozel1903.deckofcards.model.toPiles
import io.github.halilozel1903.deckofcards.transport.DeckOfCardsTransport
import io.github.halilozel1903.deckofcards.transport.KtorTransport
import io.github.halilozel1903.deckofcards.transport.TransportResponse
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException

/**
 * A coroutine client for the [Deck of Cards API](https://deckofcardsapi.com).
 *
 * ```kotlin
 * val client = DeckOfCardsClient()
 * val deck = client.newDeck()                           // a shuffled 52 card deck
 * val draw = client.draw(deck.deckId, count = 2)
 * draw.cards.map { it.label }                           // [K♠, 7♦]
 * draw.cards.first().images.png                         // https://deckofcardsapi.com/static/img/KS.png
 *
 * client.addToPile(deck.deckId, "discard", draw.cards)
 * client.listPile(deck.deckId, "discard")["discard"]?.cards
 * ```
 *
 * Decks live on the server and are identified by their id; every function is main-safe and throws a
 * [DeckOfCardsException] on failure. The API changes state on GET requests, so nothing is cached. Close the client
 * when you no longer need it.
 */
public class DeckOfCardsClient(configure: DeckOfCardsConfig.() -> Unit = {}) : AutoCloseable {

    private val config = DeckOfCardsConfig().apply(configure)

    /** The deck endpoint root, always ending with a slash. */
    public val baseUrl: String = config.baseUrl.let { if (it.endsWith('/')) it else "$it/" }

    private val transport: DeckOfCardsTransport = config.transport ?: KtorTransport(
        httpClient = config.httpClient,
        engine = config.engine,
        userAgent = config.userAgent,
        requestTimeoutMillis = config.requestTimeoutMillis,
        retries = config.retries,
    )

    // region Decks

    /**
     * A new deck of [deckCount] standard decks (1 to 20), shuffled unless [shuffled] is false, with the two jokers of
     * each deck when [jokersEnabled]. `GET new/shuffle/?deck_count=` or `GET new/`.
     */
    public suspend fun newDeck(deckCount: Int = 1, shuffled: Boolean = true, jokersEnabled: Boolean = false): Deck {
        checkDeckCount(deckCount)
        val params = buildList<Pair<String, String>> {
            add("deck_count" to deckCount.toString())
            if (jokersEnabled) add("jokers_enabled" to "true")
        }
        return call(url(if (shuffled) "new/shuffle/" else "new/", params)).toDeck()
    }

    /**
     * A new partial deck of just [cards], given as codes ("AS", "0H", "KD"; see [CardCodes]), [deckCount] times over.
     * The deck remembers these cards: shuffling it again later uses the same subset. Jokers ("X1", "X2") are only
     * kept when [jokersEnabled]. `GET new/shuffle/?cards=AS,2S,...`.
     */
    public suspend fun newPartialDeck(
        cards: Collection<String>,
        shuffled: Boolean = true,
        deckCount: Int = 1,
        jokersEnabled: Boolean = false,
    ): Deck {
        checkDeckCount(deckCount)
        val codes = CardCodes.normalize(cards)
        val params = buildList<Pair<String, String>> {
            add("cards" to codes.joinToString(","))
            if (deckCount != 1) add("deck_count" to deckCount.toString())
            if (jokersEnabled) add("jokers_enabled" to "true")
        }
        return call(url(if (shuffled) "new/shuffle/" else "new/", params)).toDeck()
    }

    /** The deck [deckId]: how many cards are left and whether it was shuffled. `GET {id}/`. */
    public suspend fun deck(deckId: String): Deck = call(url("${id(deckId)}/")).toDeck()

    /**
     * Shuffles a deck. By default every card goes back in first (drawn cards and piles too, and the piles are
     * removed); with [remainingOnly] only the cards still in the deck are shuffled. `GET {id}/shuffle/` or
     * `GET {id}/shuffle/?remaining=true`.
     */
    public suspend fun shuffle(deckId: String, remainingOnly: Boolean = false): Deck {
        val params = if (remainingOnly) listOf("remaining" to "true") else emptyList()
        return call(url("${id(deckId)}/shuffle/", params)).toDeck()
    }

    /**
     * Puts drawn cards back at the bottom of the deck: [cards] (codes or [Card]s via [returnCardsToDeck]), or every
     * drawn card that is not in a pile when `null`. `GET {id}/return/`.
     */
    public suspend fun returnToDeck(deckId: String, cards: Collection<String>? = null): Deck {
        val params = cards?.let { listOf("cards" to CardCodes.normalize(it).joinToString(",")) }.orEmpty()
        return call(url("${id(deckId)}/return/", params)).toDeck()
    }

    /** [returnToDeck] for [cards]. */
    public suspend fun returnCardsToDeck(deckId: String, cards: Collection<Card>): Deck =
        returnToDeck(deckId, cards.map { it.code })

    // endregion

    // region Drawing

    /**
     * Draws [count] cards from the top of the deck. `GET {id}/draw/?count=`.
     *
     * @throws DeckOfCardsException.NotEnoughCards when fewer than [count] are left; the cards that were left are
     * drawn anyway and are in the exception.
     */
    public suspend fun draw(deckId: String, count: Int = 1): Draw {
        checkCount(count)
        return call(url("${id(deckId)}/draw/", listOf("count" to count.toString()))).toDraw()
    }

    /** Creates a shuffled deck and draws [count] cards from it in one request. `GET new/draw/?count=`. */
    public suspend fun drawFromNewDeck(count: Int = 1, deckCount: Int = 1, jokersEnabled: Boolean = false): Draw {
        checkCount(count)
        checkDeckCount(deckCount)
        val params = buildList<Pair<String, String>> {
            add("count" to count.toString())
            if (deckCount != 1) add("deck_count" to deckCount.toString())
            if (jokersEnabled) add("jokers_enabled" to "true")
        }
        return call(url("new/draw/", params)).toDraw()
    }

    // endregion

    // region Piles

    /**
     * Adds drawn [cards] (codes) to the pile [pile], creating it if needed. Cards still in the deck are ignored by
     * the API, and a card that is in another pile moves.
     *
     * The API compares codes, not physical cards: with more than one deck, a drawn card is also ignored, without an
     * error, while another copy of it is still in the deck. Use a single deck when you need complete piles, or
     * compare the returned `remaining` with what you expect. `GET {id}/pile/{pile}/add/?cards=`.
     */
    public suspend fun addToPile(deckId: String, pile: String, cards: Collection<String>): Piles {
        val codes = CardCodes.normalize(cards)
        return call(url("${pilePath(deckId, pile)}add/", listOf("cards" to codes.joinToString(",")))).toPiles()
    }

    /** [addToPile] for [cards]. */
    public suspend fun addCardsToPile(deckId: String, pile: String, cards: Collection<Card>): Piles =
        addToPile(deckId, pile, cards.map { it.code })

    /** Lists the cards of [pile] (bottom to top); the other piles come with their counts only. `GET {id}/pile/{pile}/list/`. */
    public suspend fun listPile(deckId: String, pile: String): Piles =
        call(url("${pilePath(deckId, pile)}list/")).toPiles()

    /** Every pile of the deck with its cards. `GET {id}/pile/list/`. */
    public suspend fun listPiles(deckId: String): Piles = call(url("${id(deckId)}/pile/list/")).toPiles()

    /** Shuffles the cards of [pile]. `GET {id}/pile/{pile}/shuffle/`. */
    public suspend fun shufflePile(deckId: String, pile: String): Piles =
        call(url("${pilePath(deckId, pile)}shuffle/")).toPiles()

    /**
     * Draws [count] cards from [pile]: from the top (the cards added last), the bottom or random positions.
     * `GET {id}/pile/{pile}/draw/?count=`, `.../draw/bottom/?count=` or `.../draw/random/?count=`.
     *
     * @throws DeckOfCardsException.NotEnoughCards when the pile has fewer than [count] cards; nothing is drawn.
     */
    public suspend fun drawFromPile(deckId: String, pile: String, count: Int = 1, from: PileSide = PileSide.Top): PileDraw {
        checkCount(count)
        val path = pilePath(deckId, pile) + "draw/" + (from.pathSegment?.let { "$it/" } ?: "")
        return call(url(path, listOf("count" to count.toString()))).toPileDraw()
    }

    /** Draws the named [cards] (codes) out of [pile]. `GET {id}/pile/{pile}/draw/?cards=`. */
    public suspend fun drawCardsFromPile(deckId: String, pile: String, cards: Collection<String>): PileDraw {
        val codes = CardCodes.normalize(cards)
        return call(url("${pilePath(deckId, pile)}draw/", listOf("cards" to codes.joinToString(",")))).toPileDraw()
    }

    /** Puts [cards] of [pile], or the whole pile when `null`, back into the deck. `GET {id}/pile/{pile}/return/`. */
    public suspend fun returnPileToDeck(deckId: String, pile: String, cards: Collection<String>? = null): Piles {
        val params = cards?.let { listOf("cards" to CardCodes.normalize(it).joinToString(",")) }.orEmpty()
        return call(url("${pilePath(deckId, pile)}return/", params)).toPiles()
    }

    // endregion

    /** Releases the HTTP client this instance created. */
    override fun close() {
        (transport as? AutoCloseable)?.close()
    }

    private fun url(path: String, params: List<Pair<String, String>> = emptyList()): String =
        baseUrl + path + if (params.isEmpty()) "" else params.joinToString("&", prefix = "?") { (k, v) -> "$k=$v" }

    private suspend fun call(url: String): ApiResponse {
        val response: TransportResponse = try {
            transport.get(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: DeckOfCardsException) {
            throw e
        } catch (e: Exception) {
            throw DeckOfCardsException.Network(url, e)
        }
        val parsed: ApiResponse? = try {
            json.decodeFromString(ApiResponse.serializer(), response.body)
        } catch (e: SerializationException) {
            if (response.status in 200..299) throw DeckOfCardsException.Decoding(url, e)
            null
        } catch (e: IllegalArgumentException) {
            if (response.status in 200..299) throw DeckOfCardsException.Decoding(url, e)
            null
        }
        val error = parsed?.error
        if (parsed != null && error != null) {
            if (error.startsWith("Not enough cards")) {
                throw DeckOfCardsException.NotEnoughCards(url, error, parsed.cards.orEmpty(), parsed.remaining)
            }
            if (error.startsWith("Deck ID does not exist")) throw DeckOfCardsException.DeckNotFound(url)
        }
        if (parsed == null || response.status !in 200..299) {
            if (error != null) throw DeckOfCardsException.Api(url, response.status, error)
            throw DeckOfCardsException.Http(url, response.status)
        }
        if (!parsed.success) throw DeckOfCardsException.Api(url, response.status, error ?: "The request was not successful")
        return parsed
    }

    private fun ApiResponse.requireDeckId(): String = deckId ?: throw DeckOfCardsException.Decoding(
        baseUrl,
        SerializationException("The response has no deck_id"),
    )

    private fun ApiResponse.toDeck(): Deck = Deck(requireDeckId(), remaining ?: 0, shuffled)

    private fun ApiResponse.toDraw(): Draw = Draw(requireDeckId(), cards.orEmpty(), remaining ?: 0)

    private fun ApiResponse.toPiles(): Piles = Piles(requireDeckId(), remaining, piles.toPiles())

    private fun ApiResponse.toPileDraw(): PileDraw = PileDraw(requireDeckId(), cards.orEmpty(), piles.toPiles())

    public companion object {
        /** `https://deckofcardsapi.com/api/deck/`. */
        public const val DEFAULT_BASE_URL: String = "https://deckofcardsapi.com/api/deck/"

        /** The most decks one deck id can hold. */
        public const val MAX_DECK_COUNT: Int = 20

        private val SLUG = Regex("[A-Za-z0-9_-]+")

        internal val json: Json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

        private fun checkDeckCount(deckCount: Int) {
            require(deckCount in 1..MAX_DECK_COUNT) { "deckCount must be 1 to $MAX_DECK_COUNT, was $deckCount" }
        }

        private fun checkCount(count: Int) {
            require(count >= 1) { "count must be at least 1, was $count" }
        }

        private fun id(deckId: String): String {
            require(SLUG.matches(deckId)) { "\"$deckId\" is not a deck id" }
            return deckId
        }

        private fun pilePath(deckId: String, pile: String): String {
            require(SLUG.matches(pile)) { "Pile names may only use letters, digits, - and _, was \"$pile\"" }
            return "${id(deckId)}/pile/$pile/"
        }
    }
}
