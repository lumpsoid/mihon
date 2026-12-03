package tachiyomi.presentation.core.util

import androidx.compose.runtime.compositionLocalOf

/** Whether the UI should skip animations and refresh live values rarely, for e-ink screens. */
val LocalEInkMode = compositionLocalOf { false }
