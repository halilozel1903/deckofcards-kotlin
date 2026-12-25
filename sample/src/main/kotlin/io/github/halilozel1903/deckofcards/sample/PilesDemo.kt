package io.github.halilozel1903.deckofcards.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.halilozel1903.deckofcards.CardCodes
import io.github.halilozel1903.deckofcards.DeckOfCardsClient
import io.github.halilozel1903.deckofcards.DeckOfCardsException
import io.github.halilozel1903.deckofcards.model.Pile
import io.github.halilozel1903.deckofcards.model.PileSide
import io.github.halilozel1903.deckofcards.model.Rank
import kotlinx.coroutines.sync.Mutex

/** One call of the demo: the Kotlin call, the request it made and what came back. */
data class ApiCall(val call: String, val request: String, val result: String)

/**
 * Walks through the pile endpoints on a partial deck: the 20 high cards (aces, kings, queens, jacks, tens) are dealt
 * into two piles, one pile is shuffled, cards are drawn from its bottom and from random places in the other, and
 * those go to a third pile. Then every pile is listed with its cards.
 */
class PilesDemo(private val client: DeckOfCardsClient) {
    var piles by mutableStateOf(emptyList<Pile>())
        private set
    var remaining by mutableStateOf<Int?>(null)
        private set
    val calls = mutableStateListOf<ApiCall>()
    var running by mutableStateOf(false)
        private set
    var done by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private val mutex = Mutex()

    suspend fun run() {
        if (!mutex.tryLock()) return
        running = true
        done = false
        error = null
        calls.clear()
        try {
            val codes = CardCodes.of(ranks = HIGH_CARDS)
            val deck = client.newPartialDeck(codes)
            val id = deck.deckId
            calls += ApiCall("newPartialDeck(${codes.size} codes)", "new/shuffle/?cards=AS,KS,QS,…", "${deck.remaining} cards, shuffled")

            val draw = client.draw(id, count = 12)
            calls += ApiCall("draw(count = 12)", "$id/draw/?count=12", "${draw.cards.size} cards, ${draw.remaining} left")

            client.addCardsToPile(id, NORTH, draw.cards.take(6))
            val south = client.addCardsToPile(id, SOUTH, draw.cards.drop(6))
            calls += ApiCall("addToPile(\"$NORTH\" / \"$SOUTH\")", "$id/pile/$NORTH/add/?cards=…", "6 cards each, ${south.piles.size} piles")

            client.shufflePile(id, NORTH)
            calls += ApiCall("shufflePile(\"$NORTH\")", "$id/pile/$NORTH/shuffle/", "shuffled")

            val bottom = client.drawFromPile(id, NORTH, count = 1, from = PileSide.Bottom)
            calls += ApiCall("drawFromPile(\"$NORTH\", from = Bottom)", "$id/pile/$NORTH/draw/bottom/?count=1", bottom.cards.joinToString { it.label })

            val random = client.drawFromPile(id, SOUTH, count = 2, from = PileSide.Random)
            calls += ApiCall("drawFromPile(\"$SOUTH\", 2, from = Random)", "$id/pile/$SOUTH/draw/random/?count=2", random.cards.joinToString { it.label })

            client.addCardsToPile(id, TABLE, bottom.cards + random.cards)
            calls += ApiCall("addToPile(\"$TABLE\")", "$id/pile/$TABLE/add/?cards=…", "3 cards")

            val listed = client.listPiles(id)
            calls += ApiCall("listPiles()", "$id/pile/list/", "${listed.piles.size} piles, ${listed.remaining} left in the deck")
            remaining = listed.remaining
            piles = listOf(NORTH, SOUTH, TABLE).mapNotNull { listed[it] }
            done = true
        } catch (e: DeckOfCardsException) {
            error = e.message ?: "The Deck of Cards API failed"
        } finally {
            running = false
            mutex.unlock()
        }
    }

    companion object {
        const val NORTH = "north"
        const val SOUTH = "south"
        const val TABLE = "table"
        val HIGH_CARDS = listOf(Rank.ACE, Rank.KING, Rank.QUEEN, Rank.JACK, Rank.TEN)
    }
}
