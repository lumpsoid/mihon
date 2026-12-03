package eu.kanade.tachiyomi.ui.reader.viewer

/**
 * Settings every long strip viewer uses.
 */
data class LongStripSettings(
    val cropBorders: Boolean,
    val zoomOutDisabled: Boolean,
    /** How far a step moves, in percent of the viewer's height. */
    val scrollAmount: Int,
)
