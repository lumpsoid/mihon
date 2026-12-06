package tachiyomi.presentation.core.util

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Turns a swipe up or down into a jump of one page, instead of a drag and a fling, for e-ink screens. Does
 * nothing unless [enabled].
 */
fun Modifier.swipePageInput(state: LazyListState, enabled: Boolean): Modifier {
    if (!enabled) return this
    return swipeScrollInput(state) {
        val layoutInfo = state.layoutInfo
        pageStep(
            viewport = layoutInfo.viewportSize.height -
                layoutInfo.beforeContentPadding -
                layoutInfo.afterContentPadding,
            lastRow = layoutInfo.visibleItemsInfo.lastOrNull()?.size ?: 0,
        )
    }
}

/**
 * Turns a swipe up or down into a jump of one page, instead of a drag and a fling, for e-ink screens. Does
 * nothing unless [enabled].
 */
fun Modifier.swipePageInput(state: LazyGridState, enabled: Boolean): Modifier {
    if (!enabled) return this
    return swipeScrollInput(state) {
        val layoutInfo = state.layoutInfo
        pageStep(
            viewport = layoutInfo.viewportSize.height -
                layoutInfo.beforeContentPadding -
                layoutInfo.afterContentPadding,
            lastRow = layoutInfo.visibleItemsInfo.lastOrNull()?.size?.height ?: 0,
        )
    }
}

// One row short of a page, so the last row stays in view
private fun pageStep(viewport: Int, lastRow: Int): Float {
    return (viewport - lastRow).coerceAtLeast(viewport / 2).toFloat()
}

private fun Modifier.swipeScrollInput(state: ScrollableState, step: () -> Float): Modifier =
    pointerInput(state) {
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                // Decided once, past touch slop, so a sideways pan never turns into a step halfway
                var isSwipe: Boolean? = null
                var isMultiTouch = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.size > 1) isMultiTouch = true
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val drag = change.position - down.position
                    if (isSwipe == null && (isMultiTouch || drag.getDistance() > viewConfiguration.touchSlop)) {
                        // Left to pull-to-refresh
                        val isPullAtTop = drag.y > 0 && !state.canScrollBackward
                        isSwipe = !isMultiTouch && !isPullAtTop && abs(drag.y) > abs(drag.x)
                    }
                    if (isSwipe == false) break
                    // Consumed changes make the list drop its drag and fling
                    if (isSwipe == true) event.changes.forEach { it.consume() }
                    if (!change.pressed) {
                        if (isSwipe == true && !isMultiTouch) {
                            val distance = if (drag.y < 0) step() else -step()
                            launch { state.scrollBy(distance) }
                        }
                        break
                    }
                }
            }
        }
    }
