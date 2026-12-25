package io.github.halilozel1903.deckofcards.sample

import io.github.halilozel1903.deckofcards.DeckOfCardsClient
import io.ktor.client.engine.okhttp.OkHttp

/** The app's one client, created on first use. */
object Clients {
    private var client: DeckOfCardsClient? = null

    @Synchronized
    fun get(): DeckOfCardsClient = client ?: DeckOfCardsClient {
        // Shares OkHttp with Coil, which loads the card images.
        engine = OkHttp.create()
        userAgent = "deckofcards-kotlin-sample/1.0.0 (+https://github.com/halilozel1903/deckofcards-kotlin)"
        retries = 3
    }.also { client = it }
}
