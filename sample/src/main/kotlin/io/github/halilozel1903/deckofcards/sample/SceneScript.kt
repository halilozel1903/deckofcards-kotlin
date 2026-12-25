package io.github.halilozel1903.deckofcards.sample

import io.github.halilozel1903.deckofcards.blackjack.BlackjackHand

/**
 * Plays a screenshot scene against the live API, as a person would with the buttons, and tells the [monitor] when
 * the screen is complete. Any API error fails the scene.
 */
suspend fun playScene(scene: Scene, table: BlackjackTable, piles: PilesDemo, monitor: SceneMonitor) {
    fun check(error: String?) {
        if (error != null) {
            monitor.fail(error)
            throw SceneFailed()
        }
    }

    try {
        when (scene) {
            Scene.Table -> {
                dealUntilPlayerTurn(table, ::check)
            }
            Scene.Result -> {
                dealUntilPlayerTurn(table, ::check)
                playHand(table, hitBelow = 14, ::check)
                if (table.phase != Phase.Finished) monitor.fail("The round did not finish")
            }
            Scene.Tablet -> {
                repeat(3) {
                    table.newRound()
                    check(table.error)
                    playHand(table, hitBelow = 17, ::check)
                }
                dealUntilPlayerTurn(table, ::check)
                if (table.history.size < 3 || table.discard.isEmpty()) monitor.fail("History or discard pile is empty")
            }
            Scene.Piles -> {
                piles.run()
                check(piles.error)
                if (!piles.done) monitor.fail("The piles demo did not finish")
            }
        }
        monitor.done()
    } catch (failed: SceneFailed) {
        // Already reported.
    }
}

private class SceneFailed : Exception()

/** Deals until the player has a decision to make (a natural ends the round at once). */
private suspend fun dealUntilPlayerTurn(table: BlackjackTable, check: (String?) -> Unit) {
    repeat(8) {
        table.newRound()
        check(table.error)
        if (table.phase == Phase.PlayerTurn) return
    }
    check("No round without a natural in 8 deals")
}

/** Hits below [hitBelow], then stands. */
private suspend fun playHand(table: BlackjackTable, hitBelow: Int, check: (String?) -> Unit) {
    while (table.phase == Phase.PlayerTurn && BlackjackHand(table.player).total < hitBelow) {
        table.hit()
        check(table.error)
    }
    if (table.phase == Phase.PlayerTurn) {
        table.stand()
        check(table.error)
    }
}
