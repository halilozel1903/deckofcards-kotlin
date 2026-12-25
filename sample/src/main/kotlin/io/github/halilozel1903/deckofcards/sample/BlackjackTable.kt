package io.github.halilozel1903.deckofcards.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.halilozel1903.deckofcards.DeckOfCardsClient
import io.github.halilozel1903.deckofcards.DeckOfCardsException
import io.github.halilozel1903.deckofcards.blackjack.Blackjack
import io.github.halilozel1903.deckofcards.blackjack.BlackjackHand
import io.github.halilozel1903.deckofcards.blackjack.BlackjackOutcome
import io.github.halilozel1903.deckofcards.model.Card
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex

enum class Phase { Starting, Dealing, PlayerTurn, DealerTurn, Finished }

/** A finished round, newest first in [BlackjackTable.history]. */
data class RoundRecord(
    val number: Int,
    val player: List<Card>,
    val dealer: List<Card>,
    val outcome: BlackjackOutcome,
) {
    val playerTotal: Int get() = BlackjackHand(player).total
    val dealerTotal: Int get() = BlackjackHand(dealer).total
}

/**
 * The game. Every card comes from one shoe on the Deck of Cards API: a shuffled deck of [decks] standard decks.
 * One deck by default, because the API only accepts a card into a pile when no copy of it is left in the shoe.
 * Finished hands go to the API pile [DISCARD_PILE], and when the shoe runs low the whole deck is reshuffled on the
 * server, which also brings the discard pile back in.
 */
class BlackjackTable(
    private val client: DeckOfCardsClient,
    val decks: Int = 1,
    private val dealerDelayMillis: Long = 450,
) {
    var deckId by mutableStateOf<String?>(null)
        private set
    var remaining by mutableIntStateOf(0)
        private set
    val shoeSize: Int get() = decks * 52

    var player by mutableStateOf(emptyList<Card>())
        private set
    var dealer by mutableStateOf(emptyList<Card>())
        private set
    var phase by mutableStateOf(Phase.Starting)
        private set
    var outcome by mutableStateOf<BlackjackOutcome?>(null)
        private set
    var round by mutableIntStateOf(0)
        private set

    /** Finished rounds, newest first. */
    val history = mutableStateListOf<RoundRecord>()

    /** The discard pile as the API lists it, bottom to top. */
    var discard by mutableStateOf(emptyList<Card>())
        private set

    /** A one-off note such as "Shoe reshuffled". */
    var notice by mutableStateOf<String?>(null)
        private set

    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    val playerHand: BlackjackHand get() = BlackjackHand(player)
    val dealerHand: BlackjackHand get() = BlackjackHand(dealer)

    /** The dealer's second card stays face down until the player stands. */
    val holeCardHidden: Boolean get() = phase == Phase.Dealing || phase == Phase.PlayerTurn

    private val mutex = Mutex()

    /** Clears the table into the discard pile and deals a new round: player, dealer, player, dealer. */
    suspend fun newRound() = action {
        val id = deckId ?: client.newDeck(deckCount = decks).also { deck ->
            deckId = deck.deckId
            remaining = deck.remaining
        }.deckId

        val used = player + dealer
        if (used.isNotEmpty()) {
            client.addCardsToPile(id, DISCARD_PILE, used)
            discard = client.listPile(id, DISCARD_PILE)[DISCARD_PILE]?.cards.orEmpty()
        }
        player = emptyList()
        dealer = emptyList()
        outcome = null
        notice = null

        if (remaining < RESHUFFLE_BELOW) {
            remaining = client.shuffle(id).remaining
            discard = emptyList()
            notice = "Shoe reshuffled"
        }

        phase = Phase.Dealing
        val draw = client.draw(id, count = 4)
        remaining = draw.remaining
        val (p1, d1, p2, d2) = draw.cards
        player = listOf(p1, p2)
        dealer = listOf(d1, d2)
        round++
        if (playerHand.isBlackjack || dealerHand.isBlackjack) {
            finish()
        } else {
            phase = Phase.PlayerTurn
        }
    }

    /** One more card for the player. */
    suspend fun hit() = action {
        if (phase != Phase.PlayerTurn) return@action
        val draw = client.draw(requireNotNull(deckId), count = 1)
        remaining = draw.remaining
        player = player + draw.cards
        when {
            playerHand.isBust -> finish()
            playerHand.total == 21 -> dealerPlays()
            else -> Unit
        }
    }

    /** The player stands; the dealer turns the hole card and draws to 17. */
    suspend fun stand() = action {
        if (phase != Phase.PlayerTurn) return@action
        dealerPlays()
    }

    private suspend fun dealerPlays() {
        phase = Phase.DealerTurn
        val id = requireNotNull(deckId)
        while (Blackjack.dealerShouldHit(dealerHand)) {
            delay(dealerDelayMillis)
            val draw = client.draw(id, count = 1)
            remaining = draw.remaining
            dealer = dealer + draw.cards
        }
        finish()
    }

    private fun finish() {
        val result = Blackjack.outcome(playerHand, dealerHand)
        outcome = result
        phase = Phase.Finished
        history.add(0, RoundRecord(round, player, dealer, result))
    }

    private suspend fun action(block: suspend () -> Unit) {
        if (!mutex.tryLock()) return
        busy = true
        error = null
        try {
            block()
        } catch (e: DeckOfCardsException) {
            if (e is DeckOfCardsException.DeckNotFound) {
                // Decks expire after two weeks without use; start a new shoe next time.
                deckId = null
            }
            error = e.message ?: "The Deck of Cards API failed"
        } finally {
            busy = false
            mutex.unlock()
        }
    }

    companion object {
        const val DISCARD_PILE = "discard"

        /** Reshuffle when fewer cards than this are left; one round rarely needs more. */
        const val RESHUFFLE_BELOW = 16
    }
}
