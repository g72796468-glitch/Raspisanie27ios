package com.example.schedule5v

/**
 * Shared visual language for the 5В Android app.
 *
 * Keep semantic colors and motion values here so screens can evolve
 * without slowly drifting into unrelated palettes and timings.
 */
internal object FiveVDesign {
    const val TEXT_PRIMARY = "#F7F4FF"
    const val TEXT_SECONDARY = "#C4B5FD"
    const val ACCENT = "#9B8CFF"
    const val ACCENT_SOFT = "#B9A7FF"
    const val SUCCESS = "#34D399"
    const val BORDER_WIDTH_DP = 1
    const val CARD_ENTER_MS = 520L

    fun cardRadius(requestedDp: Int): Int = requestedDp.coerceIn(12, 28)
}
