package io.github.halilozel1903.deckofcards.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier

/**
 * A blackjack table on deckofcards-kotlin: a shuffled deck on the live Deck of Cards API, card faces loaded from the
 * API's image urls with Coil, and a piles demo. `scripts/screenshots.sh` starts it with `--es scene <scene>` to
 * play a fixed situation against the live API:
 *
 * - `table`: a round waiting for hit or stand
 * - `result`: a finished round with its outcome
 * - `tablet`: three finished rounds, then a new round, with the history and discard pile panel
 * - `piles`: the piles demo after every pile call
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val scene = Scene.from(intent.getStringExtra(EXTRA_SCENE))
        setContent {
            BlackjackTheme(dark = isSystemInDarkTheme()) {
                // The Surface makes text default to onBackground, so it stays readable in dark mode.
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    BlackjackApp(scene = scene, client = Clients.get())
                }
            }
        }
    }

    companion object {
        const val EXTRA_SCENE = "scene"
    }
}
