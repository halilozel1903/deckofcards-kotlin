package io.github.halilozel1903.deckofcards.sample

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Screenshot scenes, picked with the `scene` intent extra. Each one plays against the live API. */
enum class Scene(val key: String, val tab: AppTab) {
    /** A dealt round, waiting for hit or stand. */
    Table("table", AppTab.Table),

    /** A finished round showing its outcome. */
    Result("result", AppTab.Table),

    /** Three finished rounds, then a new one; for the tablet layout with history and discard pile. */
    Tablet("tablet", AppTab.Table),

    /** The piles demo after all of its calls. */
    Piles("piles", AppTab.Piles),
    ;

    companion object {
        fun from(key: String?): Scene? = entries.firstOrNull { it.key == key }
    }
}

enum class AppTab(val label: String) { Table("Table"), Piles("Piles") }

/** Where an image of a screenshot scene is. */
enum class ImageStatus { Loading, Loaded, Failed }

/**
 * Tells `scripts/screenshots.sh` when a screenshot scene is complete: the scene's calls to the live API are done
 * and every card image on screen has loaded. The script waits for `SCENE_READY <scene>` in logcat before it
 * captures, and fails on `SCENE_FAILED`, so an error state or a missing card never ends up in the README.
 */
class SceneMonitor(private val scene: Scene) {
    private var stage by mutableStateOf<Stage>(Stage.Playing)
    private val images = mutableStateMapOf<Any, ImageStatus>()

    private sealed interface Stage {
        data object Playing : Stage
        data object Done : Stage
        data class Failed(val reason: String) : Stage
    }

    /** The scene's API calls have finished. */
    fun done() {
        if (stage == Stage.Playing) stage = Stage.Done
    }

    fun fail(reason: String) {
        stage = Stage.Failed(reason)
    }

    fun image(id: Any, status: ImageStatus?) {
        if (status == null) images.remove(id) else images[id] = status
    }

    private sealed interface Status {
        data object Waiting : Status
        data object Ready : Status
        data class Failed(val reason: String) : Status
    }

    private fun status(): Status {
        val current = stage
        return when {
            current is Stage.Failed -> Status.Failed(current.reason)
            images.values.any { it == ImageStatus.Failed } -> Status.Failed("A card image did not load.")
            current == Stage.Done && images.isNotEmpty() && images.values.all { it == ImageStatus.Loaded } -> Status.Ready
            else -> Status.Waiting
        }
    }

    @Composable
    fun Report() {
        LaunchedEffect(this) {
            snapshotFlow { status() }.collectLatest { status ->
                when (status) {
                    Status.Waiting -> Unit
                    // Ready for a moment without anything new loading: layout has settled.
                    Status.Ready -> {
                        delay(1_500)
                        withFrameNanos { }
                        Log.i(TAG, "SCENE_READY ${scene.key}")
                    }
                    is Status.Failed -> Log.e(TAG, "SCENE_FAILED ${scene.key}: ${status.reason}")
                }
            }
        }
    }

    companion object {
        const val TAG = "BlackjackScene"
    }
}

/** The monitor of the screenshot scene being shown, or `null` in normal use. */
val LocalSceneMonitor = staticCompositionLocalOf<SceneMonitor?> { null }

/** Registers an image with the scene monitor, if there is one, for as long as it is on screen. */
@Composable
fun ReportImage(status: ImageStatus, retrying: Boolean) {
    val monitor = LocalSceneMonitor.current ?: return
    val id = remember { Any() }
    DisposableEffect(monitor, id) { onDispose { monitor.image(id, null) } }
    // A failure that will be retried still counts as loading.
    val reported = if (status == ImageStatus.Failed && retrying) ImageStatus.Loading else status
    LaunchedEffect(monitor, id, reported) { monitor.image(id, reported) }
}
