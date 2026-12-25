package io.github.halilozel1903.deckofcards.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.halilozel1903.deckofcards.blackjack.BlackjackHand

/** The felt: dealer at the top, player at the bottom, the shoe and the buttons below. */
@Composable
fun TableScreen(
    table: BlackjackTable,
    onDeal: () -> Unit,
    onHit: () -> Unit,
    onStand: () -> Unit,
    cardWidth: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .background(Brush.verticalGradient(listOf(Felt.top, Felt.bottom)))
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        val dealerValue = when {
            table.dealer.isEmpty() -> ""
            table.holeCardHidden -> "Shows ${BlackjackHand(table.dealer.take(1)).total}"
            else -> table.dealerHand.description
        }
        HandHeader("Dealer", dealerValue)
        Spacer(Modifier.height(10.dp))
        HandRow(table.dealer, cardWidth, hideSecond = table.holeCardHidden)

        Spacer(Modifier.weight(1f))
        StatusBanner(table, onRetry = onDeal)
        Spacer(Modifier.weight(1f))

        HandHeader("You", if (table.player.isEmpty()) "" else table.playerHand.description)
        Spacer(Modifier.height(10.dp))
        HandRow(table.player, cardWidth)

        Spacer(Modifier.height(20.dp))
        ShoeBar(table)
        Spacer(Modifier.height(14.dp))
        Controls(table, onDeal = onDeal, onHit = onHit, onStand = onStand)
    }
}

@Composable
private fun HandHeader(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Felt.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        if (value.isNotEmpty()) {
            Text(
                value,
                color = Felt.text,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun StatusBanner(table: BlackjackTable, onRetry: () -> Unit) {
    val error = table.error
    val outcome = table.outcome
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            error != null -> {
                Text(error, color = Felt.lose, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                if (table.phase != Phase.PlayerTurn) {
                    OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) { Text("Retry", color = Felt.text) }
                }
            }
            outcome != null -> {
                Text(
                    outcome.message,
                    color = when {
                        outcome.sign > 0 -> Felt.win
                        outcome.sign < 0 -> Felt.lose
                        else -> Felt.gold
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "You ${table.playerHand.total} · Dealer ${table.dealerHand.total}",
                    color = Felt.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            else -> {
                val text = when (table.phase) {
                    Phase.Starting -> "Opening a ${table.decks} deck shoe…"
                    Phase.Dealing -> "Dealing…"
                    Phase.PlayerTurn -> "Hit or stand?"
                    Phase.DealerTurn -> "Dealer draws to 17"
                    Phase.Finished -> ""
                }
                Text(text, color = Felt.text, style = MaterialTheme.typography.titleMedium)
            }
        }
        table.notice?.let { Text(it, color = Felt.gold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp)) }
    }
}

@Composable
private fun ShoeBar(table: BlackjackTable) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                "${table.remaining} of ${table.shoeSize} cards left",
                color = Felt.text,
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (table.round > 0) "Round ${table.round}" else "",
                color = Felt.muted,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { if (table.shoeSize == 0) 0f else table.remaining / table.shoeSize.toFloat() },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
            color = Felt.gold,
            trackColor = Felt.line,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun Controls(table: BlackjackTable, onDeal: () -> Unit, onHit: () -> Unit, onStand: () -> Unit) {
    val colors = ButtonDefaults.buttonColors(
        containerColor = Felt.gold,
        contentColor = Color(0xFF2B1D00),
        disabledContainerColor = Felt.line,
        disabledContentColor = Felt.muted,
    )
    val outlined = ButtonDefaults.outlinedButtonColors(contentColor = Felt.text, disabledContentColor = Felt.muted)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        when (table.phase) {
            Phase.PlayerTurn -> {
                OutlinedButton(onClick = onHit, enabled = !table.busy, colors = outlined, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text("Hit", style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = onStand, enabled = !table.busy, colors = colors, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text("Stand", style = MaterialTheme.typography.titleMedium)
                }
            }
            Phase.Finished -> Button(onClick = onDeal, enabled = !table.busy, colors = colors, modifier = Modifier.weight(1f).height(52.dp)) {
                Text("New round", style = MaterialTheme.typography.titleMedium)
            }
            else -> Button(onClick = onDeal, enabled = !table.busy, colors = colors, modifier = Modifier.weight(1f).height(52.dp)) {
                Text(if (table.busy) "Dealing…" else "Deal", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
