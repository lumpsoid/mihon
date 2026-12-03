package eu.kanade.tachiyomi.util.view

import android.animation.ValueAnimator
import androidx.compose.ui.MotionDurationScale
import tachiyomi.core.common.preference.Preference

/** Finishes Compose animations at once while [eInkMode] is on, and follows the system animation scale otherwise. */
class EInkMotionDurationScale(private val eInkMode: Preference<Boolean>) : MotionDurationScale {
    override val scaleFactor: Float
        get() = if (eInkMode.get()) 0f else ValueAnimator.getDurationScale()
}
