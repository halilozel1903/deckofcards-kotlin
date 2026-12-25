package io.github.halilozel1903.deckofcards.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.halilozel1903.deckofcards.model.Pile

/** The piles demo: every pile with its cards, then the calls that built them. */
@Composable
fun PilesScreen(demo: PilesDemo, onRun: () -> Unit, cardWidth: Dp, modifier: Modifier = Modifier) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Piles", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "A partial deck of the 20 high cards (aces, kings, queens, jacks and tens), dealt into named piles on the server.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        demo.remaining?.let {
            Text("Deck: $it cards left", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        val error = demo.error
        when {
            error != null -> {
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onRun) { Text("Retry") }
            }
            demo.running && !demo.done -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.padding(end = 12.dp))
                Text("Calling the pile endpoints…")
            }
        }

        demo.piles.forEach { pile -> PileCard(pile, cardWidth) }

        if (demo.calls.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text("API calls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            demo.calls.forEach { call ->
                Column {
                    Text(call.call, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
                    Text(
                        "GET ${call.request}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("→ ${call.result}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (demo.done) {
            Button(onClick = onRun, enabled = !demo.running) { Text("Run again") }
        }
    }
}

@Composable
private fun PileCard(pile: Pile, cardWidth: Dp) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Felt.bottom,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(pile.name, color = Felt.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("${pile.remaining} cards", color = Felt.muted, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(10.dp))
            HandRow(pile.cards.orEmpty(), cardWidth)
        }
    }
}
