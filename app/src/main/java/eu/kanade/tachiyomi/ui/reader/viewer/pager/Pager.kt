package eu.kanade.tachiyomi.ui.reader.viewer.pager

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.viewpager.widget.DirectionalViewPager
import eu.kanade.tachiyomi.ui.reader.viewer.GestureDetectorWithLongTap
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Pager implementation that listens for tap and long tap and allows temporarily disabling touch
 * events in order to work with child views that need to disable touch events on this parent. The
 * pager can also be declared to be vertical by creating it with [isHorizontal] to false.
 */
open class Pager(
    context: Context,
    isHorizontal: Boolean = true,
) : DirectionalViewPager(context, isHorizontal) {

    /**
     * Tap listener function to execute when a tap is detected.
     */
    var tapListener: ((MotionEvent) -> Unit)? = null

    /**
     * Long tap listener function to execute when a long tap is detected.
     */
    var longTapListener: ((MotionEvent) -> Boolean)? = null

    /**
     * Gesture listener that implements tap and long tap events.
     */
    private val gestureListener = object : GestureDetectorWithLongTap.Listener() {
        override fun onSingleTapConfirmed(ev: MotionEvent): Boolean {
            tapListener?.invoke(ev)
            return true
        }

        override fun onLongTapConfirmed(ev: MotionEvent) {
            val listener = longTapListener
            if (listener != null && listener.invoke(ev)) {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    /**
     * Gesture detector which handles motion events.
     */
    private val gestureDetector = GestureDetectorWithLongTap(context, gestureListener)

    /**
     * Whether the gesture detector is currently enabled.
     */
    private var isGestureDetectorEnabled = true

    /** Turns one page at once per swipe, without dragging it, for e-ink screens. */
    var turnsPageOnSwipe = false

    private val pagesHorizontally = isHorizontal

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var swipeStartX = 0f

    private var swipeStartY = 0f

    /**
     * Whether the current gesture is a page swipe, or null until it is decided.
     */
    private var isSwipe: Boolean? = null

    /**
     * Dispatches a touch event.
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val handled = super.dispatchTouchEvent(ev)
        if (isGestureDetectorEnabled) {
            gestureDetector.onTouchEvent(ev)
        }
        return handled
    }

    /**
     * Decides page swipes in e-ink mode; otherwise only guards against crashes when child views
     * manipulate [requestDisallowInterceptTouchEvent].
     */
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (turnsPageOnSwipe) {
            // Skipping super stops ViewPager from starting its own drag and animated settle.
            return trackSwipe(ev)
        }
        return try {
            super.onInterceptTouchEvent(ev)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /**
     * Handles page swipes in e-ink mode; otherwise only guards against crashes when child views
     * manipulate [requestDisallowInterceptTouchEvent].
     */
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (turnsPageOnSwipe) {
            trackSwipe(ev)
            return true
        }
        return try {
            super.onTouchEvent(ev)
        } catch (e: NullPointerException) {
            false
        } catch (e: IndexOutOfBoundsException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /**
     * Follows the gesture until it is decided as a page swipe or not, and turns the page on release
     * if it was one. Returns whether the gesture is a page swipe.
     */
    private fun trackSwipe(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeStartX = ev.x
                swipeStartY = ev.y
                isSwipe = null
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                isSwipe = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (isSwipe == null) {
                    val dx = ev.x - swipeStartX
                    val dy = ev.y - swipeStartY
                    val distance = hypot(dx.toDouble(), dy.toDouble())
                    if (distance > touchSlop) {
                        val dragAlongPagingAxis = if (pagesHorizontally) {
                            abs(dx) > abs(dy)
                        } else {
                            abs(dy) > abs(dx)
                        }
                        isSwipe = dragAlongPagingAxis
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                val wasSwipe = isSwipe == true
                if (wasSwipe) {
                    turnPage(ev)
                }
                isSwipe = null
                return wasSwipe
            }
            MotionEvent.ACTION_CANCEL -> {
                isSwipe = null
            }
        }
        return isSwipe == true
    }

    /**
     * Moves one page in the direction [ev] travelled from the swipe start, without animating. A swipe
     * that ends within touch slop of its start turns nothing.
     */
    private fun turnPage(ev: MotionEvent) {
        val travel = if (pagesHorizontally) ev.x - swipeStartX else ev.y - swipeStartY
        if (abs(travel) <= touchSlop) {
            return
        }
        val towardNext = travel < 0
        val lastItem = (adapter?.count ?: 0) - 1
        val nextItem = if (towardNext) currentItem + 1 else currentItem - 1
        val target = nextItem.coerceIn(0, maxOf(lastItem, 0))
        if (target != currentItem) {
            setCurrentItem(target, false)
        }
    }

    /**
     * Executes the given key event when this pager has focus. Just do nothing because the reader
     * already dispatches key events to the viewer and has more control than this method.
     */
    override fun executeKeyEvent(event: KeyEvent): Boolean {
        // Disable viewpager's default key event handling
        return false
    }

    /**
     * Enables or disables the gesture detector.
     */
    fun setGestureDetectorEnabled(enabled: Boolean) {
        isGestureDetectorEnabled = enabled
    }
}
