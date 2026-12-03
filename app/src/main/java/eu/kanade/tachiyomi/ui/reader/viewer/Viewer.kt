package eu.kanade.tachiyomi.ui.reader.viewer

import android.view.ViewConfiguration
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.requireView
import androidx.compose.ui.unit.IntSize
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import kotlin.math.abs
import kotlin.math.pow

/**
 * Interface for implementing a viewer.
 */
interface Viewer {

    /**
     * Draws this viewer.
     */
    @Composable
    fun Content(modifier: Modifier)

    /**
     * Destroys this viewer. Called when leaving the reader or swapping viewers.
     */
    fun destroy() {}

    /**
     * Tells this viewer to set the given [chapters] as active.
     */
    fun setChapters(chapters: ViewerChapters)

    /**
     * Tells this viewer to move to the given [page].
     */
    fun moveToPage(page: ReaderPage)

    /**
     * Moves forward through the pages.
     */
    fun moveForward()

    /**
     * Moves backward through the pages.
     */
    fun moveBackward()

    /**
     * Zooms by [factor] around [focus], in pixels of the viewer's content, at once like a step of a pinch.
     */
    fun zoomBy(factor: Float, focus: Offset) {}

    /**
     * Whether this viewer scrolls through its pages, with [scrollBy], rather than turning them.
     */
    val isScrollable: Boolean get() = false

    /**
     * How far [moveForward] and [moveBackward] scroll, in pixels, if [isScrollable].
     */
    val scrollStep: Float get() = 0f

    /**
     * Scrolls by [distance] pixels, at once, if [isScrollable].
     */
    fun scrollBy(distance: Float) {}
}

/**
 * The reader's grayscale and inverted colours, for page images only: transition, loading and error pages keep
 * theirs. Null when both are off.
 */
val LocalPageColorFilter = compositionLocalOf<ColorFilter?> { null }

/**
 * Zooms with Ctrl and the mouse wheel, and otherwise scrolls with it, or turns pages in a viewer that doesn't scroll.
 * In one step each with [instant].
 */
fun Modifier.mouseWheelInput(viewer: Viewer, instant: Boolean): Modifier =
    this then MouseWheelInputElement(viewer, instant)

private data class MouseWheelInputElement(val viewer: Viewer, val instant: Boolean) :
    ModifierNodeElement<MouseWheelInputNode>() {
    override fun create() = MouseWheelInputNode(ViewerEasing(viewer, instant))

    override fun update(node: MouseWheelInputNode) {
        if (node.easing.viewer != viewer || node.easing.instant != instant) {
            node.easing = ViewerEasing(viewer, instant)
        }
    }
}

private class MouseWheelInputNode(var easing: ViewerEasing) : Modifier.Node(), PointerInputModifierNode {

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        // The initial pass comes before the content's own handling, so the wheel never scrolls it as well
        if (pass != PointerEventPass.Initial || pointerEvent.type != PointerEventType.Scroll) return
        val change = pointerEvent.changes.first()
        val delta = change.scrollDelta.y
        if (delta == 0f) return

        val viewer = easing.viewer
        when {
            // Zooms in by 1.25x for each notch the wheel turns up, and out by as much for each notch down
            pointerEvent.keyboardModifiers.isCtrlPressed -> {
                easing.zoomBy(1.25f.pow(-delta), change.position, coroutineScope)
            }
            // As far for a notch as the system scrolls views
            viewer.isScrollable -> {
                val scrollFactor = ViewConfiguration.get(requireView().context).scaledVerticalScrollFactor
                easing.scrollBy(delta * scrollFactor, coroutineScope)
            }
            delta > 0 -> viewer.moveForward()
            else -> viewer.moveBackward()
        }
        // Every wheel event, as once one is consumed Compose stops passing that pointer's events to an embedded view
        pointerEvent.changes.forEach { it.consume() }
    }

    override fun onCancelPointerInput() {}
}

/**
 * Turns a swipe up or down into one [Viewer.moveForward] or [Viewer.moveBackward], instead of a drag and a
 * fling, for e-ink screens. Taps, pinches and sideways pans pass through.
 */
fun Modifier.swipeStepInput(viewer: Viewer): Modifier = pointerInput(viewer) {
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
                isSwipe = !isMultiTouch && abs(drag.y) > abs(drag.x)
            }
            if (isSwipe == false) break
            // Consumed changes make the viewer drop its drag and fling
            if (isSwipe == true) event.changes.forEach { it.consume() }
            if (!change.pressed) {
                if (isSwipe == true && !isMultiTouch) {
                    if (drag.y < 0) viewer.moveForward() else viewer.moveBackward()
                }
                break
            }
        }
    }
}
