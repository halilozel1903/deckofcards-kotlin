package io.github.halilozel1903.deckofcards.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.halilozel1903.deckofcards.DeckOfCardsClient
import kotlinx.coroutines.launch

/**
 * The app: a top bar with the Table and Piles tabs. On wide screens the table gets a side panel with the round
 * history and the API's discard pile. Screenshot [scene]s play a fixed situation and report to a [SceneMonitor].
 */
@Composable
fun BlackjackApp(scene: Scene?, client: DeckOfCardsClient) {
    val monitor = remember(scene) { scene?.let { SceneMonitor(it) } }
    monitor?.Report()
    val table = remember(client) { BlackjackTable(client) }
    val piles = remember(client) { PilesDemo(client) }
    var tab by rememberSaveable { mutableStateOf(scene?.tab ?: AppTab.Table) }
    val scope = rememberCoroutineScope()

    if (scene != null && monitor != null) {
        LaunchedEffect(scene) { playScene(scene, table, piles, monitor) }
    } else {
        LaunchedEffect(table) { if (table.phase == Phase.Starting) table.newRound() }
    }
    if (tab == AppTab.Piles && scene == null) {
        LaunchedEffect(piles) { if (!piles.done && !piles.running) piles.run() }
    }

    CompositionLocalProvider(LocalSceneMonitor provides monitor) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            val wide = maxWidth >= 840.dp
            Column(Modifier.fillMaxSize()) {
                TopBar(tab = tab, onTab = { tab = it })
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        AppTab.Table -> if (wide) {
                            Row(Modifier.fillMaxSize()) {
                                TableScreen(
                                    table = table,
                                    onDeal = { scope.launch { table.newRound() } },
                                    onHit = { scope.launch { table.hit() } },
                                    onStand = { scope.launch { table.stand() } },
                                    cardWidth = 118.dp,
                                    modifier = Modifier.weight(0.64f).fillMaxHeight(),
                                )
                                Box(
                                    Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant),
                                )
                                HistoryPanel(table, Modifier.weight(0.36f).fillMaxHeight())
                            }
                        } else {
                            TableScreen(
                                table = table,
                                onDeal = { scope.launch { table.newRound() } },
                                onHit = { scope.launch { table.hit() } },
                                onStand = { scope.launch { table.stand() } },
                                cardWidth = 96.dp,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        AppTab.Piles -> PilesScreen(
                            demo = piles,
                            onRun = { scope.launch { piles.run() } },
                            cardWidth = if (wide) 84.dp else 58.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(tab: AppTab, onTab: (AppTab) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text("Blackjack", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "  on deckofcardsapi.com",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        PrimaryTabRow(selectedTabIndex = tab.ordinal, containerColor = MaterialTheme.colorScheme.background) {
            AppTab.entries.forEach { entry ->
                Tab(selected = tab == entry, onClick = { onTab(entry) }, text = { Text(entry.label) })
            }
        }
    }
}
