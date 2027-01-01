package com.hoopsie.app.domain.rule


object Rewards {
    const val DAILY_BONUS = 10
    private const val REPEAT = 2
    private const val OWN_DESIGN = 5
    private const val OWN_DESIGN_MIN_STITCHES = 50

    fun buttons(isBlank: Boolean, patternSize: Int, ownStitches: Int, doneBefore: Boolean, daily: Boolean): Int {
        val base = when {
            isBlank -> if (ownStitches >= OWN_DESIGN_MIN_STITCHES) OWN_DESIGN else 0
            doneBefore -> REPEAT
            else -> 5 + (patternSize / 120).coerceAtMost(10)
        }
        return base + if (daily) DAILY_BONUS else 0
    }
}
