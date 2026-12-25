package io.github.halilozel1903.deckofcards.sample

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import io.github.halilozel1903.deckofcards.model.Card
import kotlinx.coroutines.delay

/** Width over height of the API's card images (226 x 314). */
const val CARD_RATIO = 226f / 314f

/** How often a failed image is requested again before it counts as failed. */
private const val ImageRetries = 3

/**
 * A card face: the PNG from the card's `images.png` url, loaded with Coil. A faint outline stands in while it loads,
 * and a failed load is retried a few times. Screenshot scenes wait until every face on screen has loaded.
 */
@Composable
fun CardFace(card: Card, modifier: Modifier = Modifier) {
    val url = card.images.png
    var attempt by remember(url) { mutableIntStateOf(0) }
    var status by remember(url) { mutableStateOf(ImageStatus.Loading) }
    ReportImage(status, retrying = attempt < ImageRetries)
    if (status == ImageStatus.Failed && attempt < ImageRetries) {
        LaunchedEffect(url, attempt) {
            delay(1_000L shl attempt)
            status = ImageStatus.Loading
            attempt++
        }
    }
    Box(modifier.aspectRatio(CARD_RATIO), contentAlignment = Alignment.Center) {
        if (status != ImageStatus.Loaded) {
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.18f),
                    cornerRadius = CornerRadius(size.width * 0.07f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
        key(url, attempt) {
            AsyncImage(
                model = url,
                contentDescription = card.displayName,
                modifier = Modifier.fillMaxSize(),
                onState = { state ->
                    status = when (state) {
                        is AsyncImagePainter.State.Success -> ImageStatus.Loaded
                        is AsyncImagePainter.State.Error -> ImageStatus.Failed
                        else -> ImageStatus.Loading
                    }
                },
            )
        }
    }
}

/** The back of a card, drawn: the dealer's hole card. */
@Composable
fun CardBack(modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .aspectRatio(CARD_RATIO)
            .semantics { contentDescription = "Face down card" },
    ) {
        val radius = CornerRadius(size.width * 0.07f)
        drawRoundRect(Color.White, cornerRadius = radius)
        val inset = size.width * 0.06f
        val inner = Size(size.width - inset * 2, size.height - inset * 2)
        drawRoundRect(Felt.back, topLeft = Offset(inset, inset), size = inner, cornerRadius = CornerRadius(radius.x * 0.6f))
        val clip = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = inset, top = inset, right = size.width - inset, bottom = size.height - inset,
                    cornerRadius = CornerRadius(radius.x * 0.6f),
                ),
            )
        }
        clipPath(clip) {
            // A diamond lattice.
            val step = size.width / 6f
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(Felt.backDark, Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = step * 0.18f)
                drawLine(Felt.backDark, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = step * 0.18f)
                x += step
            }
        }
        drawRoundRect(
            Color.White.copy(alpha = 0.7f),
            topLeft = Offset(inset * 1.8f, inset * 1.8f),
            size = Size(size.width - inset * 3.6f, size.height - inset * 3.6f),
            cornerRadius = CornerRadius(radius.x * 0.4f),
            style = Stroke(width = size.width * 0.012f),
        )
    }
}

/**
 * A hand of cards side by side, overlapping when they do not fit in the width. With [hideSecond] the second card is
 * shown face down (the dealer's hole card).
 */
@Composable
fun HandRow(cards: List<Card>, cardWidth: Dp, modifier: Modifier = Modifier, hideSecond: Boolean = false) {
    val rowHeight = cardWidth / CARD_RATIO
    BoxWithConstraints(modifier.fillMaxWidth().height(rowHeight)) {
        val n = cards.size
        val step = if (n <= 1) 0.dp else minOf(cardWidth + 10.dp, (maxWidth - cardWidth) / (n - 1))
        val total = cardWidth + step * (n - 1).coerceAtLeast(0)
        Box(
            Modifier
                .align(Alignment.Center)
                .width(total)
                .fillMaxHeight(),
        ) {
            cards.forEachIndexed { index, card ->
                key(index, card.code) {
                    val cardModifier = Modifier
                        .offset(x = step * index)
                        .width(cardWidth)
                    if (hideSecond && index == 1) CardBack(cardModifier) else CardFace(card, cardModifier)
                }
            }
        }
    }
}
