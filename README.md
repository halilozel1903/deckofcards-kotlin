<p align="center">
  <img src="docs/banner.svg" alt="deckofcards-kotlin: Kotlin client for the Deck of Cards API with a Jetpack Compose blackjack table" width="100%">
</p>

<p align="center">
  <a href="https://github.com/halilozel1903/deckofcards-kotlin/actions/workflows/ci.yml"><img src="https://github.com/halilozel1903/deckofcards-kotlin/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://jitpack.io/#halilozel1903/deckofcards-kotlin"><img src="https://jitpack.io/v/halilozel1903/deckofcards-kotlin.svg" alt="JitPack"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.5">
  <img src="https://img.shields.io/badge/API-deckofcardsapi.com-0F6141" alt="Deck of Cards API">
  <img src="https://img.shields.io/badge/Ktor-3.6-087CFA?logo=ktor&logoColor=white" alt="Ktor 3.6">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-sample-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose sample">
  <img src="https://img.shields.io/badge/minSdk-24-3DDC84?logo=android&logoColor=white" alt="minSdk 24">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT License"></a>
</p>

**deckofcards-kotlin** is a Kotlin client for the [Deck of Cards API](https://deckofcardsapi.com), the free API that keeps shuffled decks on its server for you. It covers every deck endpoint with `suspend` functions: new and shuffled decks (up to 20 decks in one shoe, with or without jokers), partial decks, drawing, reshuffling only the remaining cards, returning cards, and named piles you can add to, list, shuffle and draw from the top, bottom or random positions. Cards come back as typed models with `Rank` and `Suit` enums and the API's PNG and SVG image urls. A blackjack helper scores hands with soft aces and settles rounds. The core is pure Kotlin/JVM (Ktor and kotlinx.serialization), and the sample app is a Jetpack Compose blackjack table for phones and tablets.

```kotlin
val client = DeckOfCardsClient()

val deck = client.newDeck()                               // shuffled, 52 cards
val draw = client.draw(deck.deckId, count = 2)
draw.cards.map { it.label }                               // [K♠, 7♦]
draw.cards.first().images.png                             // https://deckofcardsapi.com/static/img/KS.png
draw.remaining                                            // 50

val hand = BlackjackHand(draw.cards)
hand.total                                                // 17

client.addCardsToPile(deck.deckId, "discard", draw.cards)
client.listPile(deck.deckId, "discard")["discard"]?.cards // [K♠, 7♦]
```

## Screenshots

Captured by CI on Android emulators while the sample plays against the live Deck of Cards API: every shoe, draw and pile is a real API call, and the cards are the API's own images. The cards differ from run to run because the decks are really shuffled.

| A round in play | The round settled | The piles demo |
| :---: | :---: | :---: |
| <img src="docs/screenshots/phone-table.png" alt="The blackjack table on a phone: the dealer's up card and a face down hole card, the player's hand with its total, the remaining cards of the deck, and Hit and Stand buttons" width="250"> | <img src="docs/screenshots/phone-result.png" alt="A finished round: both hands face up with their totals, the outcome message and a New round button" width="250"> | <img src="docs/screenshots/phone-piles.png" alt="The piles demo: the piles north, south and table with their cards, and the list of pile API calls that built them" width="250"> |

**Tablet:** the table next to the round history and the API's discard pile.

<img src="docs/screenshots/tablet-table.png" alt="A tablet in landscape showing the blackjack table on the left and, on the right, the discard pile listed from the API and the history of finished rounds" width="800">

## Features

- **Every deck endpoint**: new decks (shuffled or not, 1 to 20 decks, jokers), partial decks from card codes, deck info, draw, draw from a brand new deck in one request, reshuffle all cards or only the remaining ones, and return cards.
- **Piles**: add, list one or all, shuffle, draw from the top, bottom or random positions, draw named cards, and return a pile to the deck.
- **Typed models**: `Card` with `code`, `value` (`Rank`), `suit` (`Suit`), `image` and `images.svg` / `images.png`, plus `label` ("10♥"), `displayName` ("Ten of Hearts"), `isRed` and `isJoker`. `Deck`, `Draw`, `Pile`, `Piles` and `PileDraw` for the responses.
- **Card codes**: `CardCodes` builds and checks the API's codes (`0` is a ten, `X1`/`X2` are the jokers), so partial decks are easy: `CardCodes.of(ranks = listOf(Rank.ACE, Rank.KING))`.
- **Blackjack helper**: `BlackjackHand` with soft aces (`total`, `hardTotal`, `isSoft`, `isBlackjack`, `isBust`), the dealer's draw-to-17 rule with an optional hit on soft 17, and `Blackjack.outcome` for naturals, busts and pushes.
- **Clear errors**: `DeckOfCardsException` with `DeckNotFound`, `NotEnoughCards` (which carries the cards the API dealt anyway), `Api` (the API's own message), `Http`, `Network` and `Decoding`.
- **Careful retries**: 5xx answers and connection failures are retried; timeouts are not, because a draw that timed out may already have taken cards.
- **Pluggable HTTP**: Ktor with the CIO engine by default; pass OkHttp, Android, Java or a `MockEngine`, a ready `HttpClient`, or your own `DeckOfCardsTransport`.
- **Explicit API**, unit tested against JSON fixtures in the API's response format.

### API coverage

Paths are relative to `https://deckofcardsapi.com/api/deck/`.

| Endpoint | Function | Returns |
| --- | --- | --- |
| `GET new/shuffle/?deck_count=` | `newDeck(deckCount, shuffled = true, jokersEnabled)` | `Deck` |
| `GET new/?deck_count=&jokers_enabled=true` | `newDeck(shuffled = false, jokersEnabled = true)` | `Deck` |
| `GET new/shuffle/?cards=AS,2S,KD` | `newPartialDeck(cards, shuffled, deckCount, jokersEnabled)` | `Deck` |
| `GET {id}/` | `deck(deckId)` | `Deck` |
| `GET {id}/draw/?count=` | `draw(deckId, count)` | `Draw` |
| `GET new/draw/?count=` | `drawFromNewDeck(count, deckCount, jokersEnabled)` | `Draw` |
| `GET {id}/shuffle/` | `shuffle(deckId)` | `Deck` |
| `GET {id}/shuffle/?remaining=true` | `shuffle(deckId, remainingOnly = true)` | `Deck` |
| `GET {id}/return/?cards=` | `returnToDeck(deckId, cards)`, `returnCardsToDeck(deckId, cards)` | `Deck` |
| `GET {id}/pile/{pile}/add/?cards=` | `addToPile(deckId, pile, codes)`, `addCardsToPile(deckId, pile, cards)` | `Piles` |
| `GET {id}/pile/{pile}/list/` | `listPile(deckId, pile)` | `Piles` |
| `GET {id}/pile/list/` | `listPiles(deckId)` | `Piles` |
| `GET {id}/pile/{pile}/shuffle/` | `shufflePile(deckId, pile)` | `Piles` |
| `GET {id}/pile/{pile}/draw/?count=` | `drawFromPile(deckId, pile, count)` | `PileDraw` |
| `GET {id}/pile/{pile}/draw/bottom/?count=` | `drawFromPile(deckId, pile, count, PileSide.Bottom)` | `PileDraw` |
| `GET {id}/pile/{pile}/draw/random/?count=` | `drawFromPile(deckId, pile, count, PileSide.Random)` | `PileDraw` |
| `GET {id}/pile/{pile}/draw/?cards=` | `drawCardsFromPile(deckId, pile, codes)` | `PileDraw` |
| `GET {id}/pile/{pile}/return/` | `returnPileToDeck(deckId, pile, codes)` | `Piles` |

## Installation

Add JitPack to `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Then the dependency:

```kotlin
dependencies {
    implementation("com.github.halilozel1903.deckofcards-kotlin:deckofcards:1.0.0")

    // Optional: use OkHttp instead of Ktor's CIO engine.
    implementation("io.ktor:ktor-client-okhttp:3.6.0")
}
```

> The build is also set up for Maven Central (`io.github.halilozel1903:deckofcards`) via the vanniktech publish plugin.

`deckofcards` is a plain Kotlin/JVM library (JDK 17+), so it also works in server and desktop projects.

## Usage

**Create a client**

```kotlin
val client = DeckOfCardsClient {
    engine = OkHttp.create()                     // default: CIO
    userAgent = "my-card-game/1.0"
    requestTimeoutMillis = 15_000
    retries = 2                                  // 5xx and connection failures, with backoff
}
// ...
client.close()
```

Create one client and share it; it is safe to use from many coroutines. The deck itself lives on the server: keep its `deckId` to keep playing with it (the API removes decks that have not been used for two weeks).

**Decks and draws**

```kotlin
val deck = client.newDeck()                                   // one shuffled deck
val shoe = client.newDeck(deckCount = 6)                      // a six deck blackjack shoe
val ordered = client.newDeck(shuffled = false, jokersEnabled = true)   // 54 cards in order

val draw = client.draw(deck.deckId, count = 5)
draw.cards.forEach { println("${it.displayName}: ${it.images.svg}") }

client.shuffle(deck.deckId, remainingOnly = true)             // shuffle what is left, keep drawn cards out
client.returnCardsToDeck(deck.deckId, draw.cards)             // put cards back
client.shuffle(deck.deckId)                                   // everything back in and shuffled, piles removed

val quick = client.drawFromNewDeck(count = 2)                 // new deck and a draw in one request
```

**Partial decks**

```kotlin
// Euchre: nines to aces.
val euchre = CardCodes.of(ranks = listOf(Rank.NINE, Rank.TEN, Rank.JACK, Rank.QUEEN, Rank.KING, Rank.ACE))
val deck = client.newPartialDeck(euchre)                      // 24 cards, shuffled

// Or name the cards: "0" is a ten, X1 and X2 are the jokers.
client.newPartialDeck(listOf("AS", "AD", "AC", "AH", "X1", "X2"), jokersEnabled = true)
```

The API remembers the subset, so shuffling that deck later keeps the same cards.

**Piles**

```kotlin
val id = deck.deckId
val hand = client.draw(id, count = 6).cards
client.addCardsToPile(id, "alice", hand.take(3))
client.addCardsToPile(id, "bob", hand.drop(3))

client.shufflePile(id, "alice")
client.drawFromPile(id, "alice", from = PileSide.Bottom).cards       // the card added first
client.drawFromPile(id, "bob", count = 2, from = PileSide.Random).cards
client.drawCardsFromPile(id, "bob", listOf("QH"))                    // a named card

client.listPiles(id).piles.forEach { (name, pile) -> println("$name: ${pile.cards?.map { it.label }}") }
client.returnPileToDeck(id, "alice")
```

Pile names may use letters, digits, `-` and `_`. A card added to a pile leaves any other pile it was in.

**Piles need a single deck.** The API compares card codes, so in a shoe of several decks a drawn card is left out of the pile, without an error, while another copy of it is still in the shoe. Use `newDeck()` with one deck when you need complete piles.

**Blackjack**

```kotlin
val player = BlackjackHand(cards)               // A♠ 6♥
player.total                                    // 17
player.isSoft                                   // true
player.description                              // "Soft 17"
(player + tenOfClubs).total                     // 17, hard now

Blackjack.dealerShouldHit(dealer)               // below 17
Blackjack.dealerShouldHit(dealer, hitSoft17 = true)
Blackjack.outcome(player, dealer)               // PlayerBlackjack, PlayerWins, DealerBust, Push, DealerWins, PlayerBust
```

**Errors**

```kotlin
try {
    client.draw(deckId, count = 10)
} catch (e: DeckOfCardsException.NotEnoughCards) {
    e.cards                                     // the last cards: the API deals them anyway
} catch (e: DeckOfCardsException.DeckNotFound) {
    // expired or unknown deck id: start a new deck
} catch (e: DeckOfCardsException.Network) {
    // offline or timed out
}
```

**Testing your code**

Pass a Ktor `MockEngine` as `engine`, as this library's own tests do, or a `DeckOfCardsTransport` that returns canned `TransportResponse`s.

## Sample app

The `sample` module is a blackjack table. It opens a shuffled deck on the API and deals player, dealer, player, dealer; the dealer's hole card stays face down until you stand, and the dealer draws to 17. Every card is drawn from the API and shown with the API's PNG image (loaded with Coil). The bar under the table shows how many cards are left in the shoe. Finished hands go to an API pile called `discard`, and when fewer than 16 cards are left the whole deck is reshuffled on the server. On tablets a side panel shows the discard pile, listed from the API, and the history of finished rounds. The Piles tab runs the pile endpoints on a partial deck of the 20 high cards and shows each pile and the calls that built it.

For screenshots it plays a fixed situation from an intent extra (used by `scripts/screenshots.sh`):

```bash
./gradlew :sample:installDebug
adb shell am start -n io.github.halilozel1903.deckofcards.sample/.MainActivity --es scene result
```

`scene` is one of `table` (a dealt round waiting for hit or stand), `result` (a round played out: hit below 14, then stand), `tablet` (three rounds played, then a new deal, for the history panel) or `piles` (the piles demo). Scenes use the live API through the same client as a normal launch, and log `SCENE_READY` once their calls are done and every card image on screen has loaded. CI captures `tablet` on a Pixel Tablet in landscape and the others on a Pixel 7, and fails instead of capturing when a scene shows an error, does not finish, misses the expected text or is blank.

## Project structure

| Module | What it is |
| --- | --- |
| `deckofcards` | Pure Kotlin/JVM: `DeckOfCardsClient`, models, `CardCodes`, the blackjack helper. Published as `deckofcards` |
| `sample` | The Compose blackjack table for phones and tablets, with the piles demo and screenshot scenes |

## Tech stack

Kotlin 2.5 · Ktor 3.6 (CIO, OkHttp) · kotlinx.serialization · kotlinx.coroutines · AGP 9.5 with built-in Kotlin · Gradle 9.9 · Jetpack Compose (BOM 2026.12) · Material 3 · Coil 3 (sample) · GitHub Actions with Android emulators

## Credits

All decks, draws, piles and card images come from the [Deck of Cards API](https://deckofcardsapi.com) by Chase Roberts ([source on GitHub](https://github.com/crobertsbmw/deckofcards)). It is free to use; please be gentle with it. This project is not affiliated with it.

## License

MIT. See [LICENSE](LICENSE).
