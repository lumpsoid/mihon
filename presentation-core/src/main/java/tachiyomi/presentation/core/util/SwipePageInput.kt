package tachiyomi.presentation.core.util

import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Turns a swipe up or down into a jump of one page, instead of a drag and a fling, for e-ink screens. Does
 * nothing unless [enabled]. [topInset] is the height of a bar drawn over the top of the list.
 */
fun Modifier.swipePageInput(state: LazyListState, enabled: Boolean, topInset: Dp = 0.dp): Modifier {
    if (!enabled) return this
    return swipeScrollInput(state, topInset) {
        val layoutInfo = state.layoutInfo
        LaidOutRows(
            height = layoutInfo.viewportSize.height -
                layoutInfo.beforeContentPadding -
                layoutInfo.afterContentPadding,
            rows = layoutInfo.visibleItemsInfo
                .sortedBy { it.index }
                .map { Row(top = it.offset, bottom = it.offset + it.size) },
        )
    }
}

/**
 * Turns a swipe up or down into a jump of one page, instead of a drag and a fling, for e-ink screens. Does
 * nothing unless [enabled].
 */
fun Modifier.swipePageInput(state: LazyGridState, enabled: Boolean): Modifier {
    if (!enabled) return this
    return swipeScrollInput(state, topInset = 0.dp) {
        val layoutInfo = state.layoutInfo
        LaidOutRows(
            height = layoutInfo.viewportSize.height -
                layoutInfo.beforeContentPadding -
                layoutInfo.afterContentPadding,
            rows = layoutInfo.visibleItemsInfo
                .groupBy { it.row }
                .toSortedMap()
                .values
                .map { rowItems ->
                    Row(
                        top = rowItems.minOf { it.offset.y },
                        bottom = rowItems.maxOf { it.offset.y + it.size.height },
                    )
                },
        )
    }
}

/** A row of the list, by the offsets of its edges from the end of the top content padding. */
private class Row(val top: Int, val bottom: Int)

/** The rows the list has laid out, in order, and its height without content padding. */
private class LaidOutRows(val height: Int, val rows: List<Row>)

/** The rows that can be seen, and the part of the list between [start] and [end] that nothing covers. */
private class VisiblePage(val start: Int, val end: Int, val rows: List<Row>) {
    val height: Int get() = end - start
}

private fun LaidOutRows.visiblePage(topInset: Int): VisiblePage {
    // A pinned sticky header overlaps the row after it and covers the top of the list like a bar
    val pinnedRows = rows.zipWithNext()
        .filter { (row, nextRow) -> row.bottom > nextRow.top }
        .map { (row, _) -> row }
    val start = maxOf(topInset, pinnedRows.maxOfOrNull { it.bottom } ?: 0)
    return VisiblePage(start = start, end = height, rows = rows.filterNot { it in pinnedRows })
}

/**
 * Scrolls so the row cut off at the bottom, or else the last row, becomes the top row. A row taller than half a
 * page would leave most of the page in view, so then it scrolls a whole page instead.
 */
private fun ScrollScope.pageForward(page: VisiblePage) {
    val nextTopRow = page.rows.lastOrNull { it.top > page.start && it.top < page.end }
    val step = nextTopRow?.let { it.top - page.start }
        ?.takeIf { it >= page.height / 2 }
        ?: page.height
    scrollBy(step.toFloat())
}

/** Scrolls so the top row, even if cut off, becomes the bottom row, the mirror of [pageForward]. */
private fun ScrollScope.pageBackward(page: VisiblePage) {
    val topRow = page.rows.firstOrNull { it.bottom > page.start }
    val step = topRow?.let { page.end - it.bottom }
        ?.takeIf { it >= page.height / 2 }
        ?: page.height
    scrollBy(-step.toFloat())
}

/**
 * Hides a row cut off at the top by scrolling the row below it to the top. Rows above the page are not laid out
 * before [pageBackward] scrolls to them, so it cannot land on a row edge by itself.
 */
private fun ScrollScope.alignTopRow(page: VisiblePage) {
    val cutRowIndex = page.rows.indexOfFirst { it.bottom > page.start }
    val cutRow = page.rows.getOrNull(cutRowIndex) ?: return
    val nextRow = page.rows.getOrNull(cutRowIndex + 1) ?: return
    val step = nextRow.top - page.start
    if (cutRow.top < page.start && step < page.height / 2) scrollBy(step.toFloat())
}

private fun Modifier.swipeScrollInput(state: ScrollableState, topInset: Dp, laidOutRows: () -> LaidOutRows): Modifier =
    pointerInput(state, topInset) {
        val topInsetPx = topInset.roundToPx()
        val visiblePage = { laidOutRows().visiblePage(topInsetPx) }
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
                            launch {
                                state.scroll {
                                    if (drag.y < 0) {
                                        pageForward(visiblePage())
                                    } else {
                                        pageBackward(visiblePage())
                                        // At the start the list keeps its own first row, which may sit under a bar
                                        if (state.canScrollBackward) alignTopRow(visiblePage())
                                    }
                                }
                            }
                        }
                        break
                    }
                }
            }
        }
    }
