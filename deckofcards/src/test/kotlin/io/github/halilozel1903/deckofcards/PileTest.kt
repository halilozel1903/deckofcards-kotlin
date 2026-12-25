package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.model.PileSide
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PileTest {

    @Test
    fun addToPile() = runTest {
        mockApi("$DECK/pile/discard/add/?cards=KH,0C" to ok("pile-add.json")).use { api ->
            val piles = api.client.addToPile(DECK, "discard", listOf("KH", "0c"))
            assertEquals(48, piles.remaining)
            assertEquals(2, piles["discard"]?.remaining)
            assertNull(piles["discard"]?.cards)
        }
    }

    @Test
    fun addCardsToPile() = runTest {
        mockApi(
            "$DECK/draw/?count=2" to ok("draw-2.json"),
            "$DECK/pile/discard/add/?cards=KH,0C" to ok("pile-add.json"),
        ).use { api ->
            val draw = api.client.draw(DECK, 2)
            api.client.addCardsToPile(DECK, "discard", draw.cards)
            assertEquals("$DECK/pile/discard/add/?cards=KH,0C", api.paths.last())
        }
    }

    @Test
    fun listOnePile() = runTest {
        mockApi("$DECK/pile/alice/list/" to ok("pile-list.json")).use { api ->
            val piles = api.client.listPile(DECK, "alice")
            assertEquals(listOf("AS", "2D", "QC"), piles["alice"]?.cards?.map { it.code })
            // Other piles only come with their counts.
            assertEquals(5, piles["bob"]?.remaining)
            assertNull(piles["bob"]?.cards)
        }
    }

    @Test
    fun listAllPiles() = runTest {
        mockApi("$DECK/pile/list/" to ok("pile-list-all.json")).use { api ->
            val piles = api.client.listPiles(DECK)
            assertEquals(setOf("alice", "bob"), piles.piles.keys)
            assertEquals(listOf("7H", "JD"), piles["bob"]?.cards?.map { it.code })
            assertEquals("bob", piles["bob"]?.name)
        }
    }

    @Test
    fun shufflePile() = runTest {
        mockApi("$DECK/pile/alice/shuffle/" to ok("pile-shuffle.json")).use { api ->
            assertEquals(3, api.client.shufflePile(DECK, "alice")["alice"]?.remaining)
        }
    }

    @Test
    fun drawFromEachSide() = runTest {
        mockApi(
            "$DECK/pile/alice/draw/?count=1" to ok("pile-draw-top.json"),
            "$DECK/pile/alice/draw/bottom/?count=1" to ok("pile-draw-bottom.json"),
            "$DECK/pile/bob/draw/random/?count=2" to ok("pile-draw-random.json"),
        ).use { api ->
            assertEquals("QC", api.client.drawFromPile(DECK, "alice").cards.single().code)
            val bottom = api.client.drawFromPile(DECK, "alice", from = PileSide.Bottom)
            assertEquals("AS", bottom.cards.single().code)
            assertEquals(2, bottom.piles["alice"]?.remaining)
            val random = api.client.drawFromPile(DECK, "bob", count = 2, from = PileSide.Random)
            assertEquals(listOf("JD", "7H"), random.cards.map { it.code })
            assertEquals(0, random.piles["bob"]?.remaining)
        }
    }

    @Test
    fun drawNamedCardsFromPile() = runTest {
        mockApi("$DECK/pile/alice/draw/?cards=QC" to ok("pile-draw-top.json")).use { api ->
            assertEquals("QC", api.client.drawCardsFromPile(DECK, "alice", listOf("qc")).cards.single().code)
        }
    }

    @Test
    fun drawTooManyFromPile() = runTest {
        mockApi("$DECK/pile/alice/draw/?count=9" to status(404, "pile-draw-not-enough.json")).use { api ->
            val error = assertFailsWith<DeckOfCardsException.NotEnoughCards> { api.client.drawFromPile(DECK, "alice", 9) }
            assertEquals(emptyList(), error.cards)
        }
    }

    @Test
    fun missingPile() = runTest {
        mockApi("$DECK/pile/nobody/return/" to status(404, "pile-not-exist.json")).use { api ->
            val error = assertFailsWith<DeckOfCardsException.Api> { api.client.returnPileToDeck(DECK, "nobody") }
            assertEquals(404, error.status)
            assertEquals("The pile, nobody does not exist.", error.error)
        }
    }

    @Test
    fun returnPile() = runTest {
        mockApi(
            "$DECK/pile/alice/return/" to ok("pile-return.json"),
            "$DECK/pile/alice/return/?cards=AS" to ok("pile-return.json"),
        ).use { api ->
            val piles = api.client.returnPileToDeck(DECK, "alice")
            assertEquals(47, piles.remaining)
            assertEquals(0, piles["alice"]?.remaining)
            api.client.returnPileToDeck(DECK, "alice", listOf("AS"))
            assertEquals(2, api.requests.size)
        }
    }
}
