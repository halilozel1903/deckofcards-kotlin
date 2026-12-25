package io.github.halilozel1903.deckofcards.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Every endpoint answers with a subset of these fields. */
@Serializable
internal data class ApiResponse(
    val success: Boolean = false,
    @SerialName("deck_id") val deckId: String? = null,
    val remaining: Int? = null,
    val shuffled: Boolean? = null,
    val cards: List<Card>? = null,
    val piles: Map<String, PileJson>? = null,
    val error: String? = null,
)

@Serializable
internal data class PileJson(
    val remaining: Int = 0,
    val cards: List<Card>? = null,
)

internal fun Map<String, PileJson>?.toPiles(): Map<String, Pile> =
    this.orEmpty().mapValues { (name, pile) -> Pile(name, pile.remaining, pile.cards) }
