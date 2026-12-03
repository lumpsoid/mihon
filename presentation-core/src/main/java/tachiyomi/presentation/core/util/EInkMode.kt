package tachiyomi.presentation.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.sample
import kotlin.time.Duration.Companion.seconds

/** Whether the UI should skip animations and refresh live values rarely, for e-ink screens. */
val LocalEInkMode = compositionLocalOf { false }

/** How often a live value is redrawn in e-ink mode. */
val EInkRefreshInterval = 2.seconds

/**
 * The value [read] returns, re-read at most every [EInkRefreshInterval] in e-ink mode so a live count
 * redraws rarely there. Outside e-ink mode it is [read] on every recomposition.
 */
@Composable
fun <T> rememberEInkSampled(read: () -> T): T {
    if (!LocalEInkMode.current) return read()
    val currentRead by rememberUpdatedState(read)
    val sampled = produceState(initialValue = read()) {
        snapshotFlow { currentRead() }
            .sample(EInkRefreshInterval)
            .collect { value = it }
    }
    return sampled.value
}
