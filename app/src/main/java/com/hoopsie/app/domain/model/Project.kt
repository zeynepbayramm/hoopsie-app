package com.hoopsie.app.domain.model

import java.time.LocalDate

data class Stitch(val cell: Int, val thread: ThreadColor)

/** One piece of work, from the first stitch to the journal. */
data class Project(
    val id: Long = 0,
    val task: StitchTask,
    val stitches: List<Stitch>,
    val prefilled: Int = 0,
    val cloth: Int,
    val updatedAt: Long,
    val finishedAt: Long? = null,
    val dailyDate: LocalDate? = null,
    val note: String = "",
) {
    val isFinished: Boolean get() = finishedAt != null

    /** Stitches made by the player, without the ones that were there from the start. */
    val ownStitches: Int get() = stitches.size - prefilled

    fun progress(pattern: Pattern): Float {
        val total = pattern.stitchCells.size - prefilled
        return if (pattern.isBlank || total <= 0) 0f else (ownStitches.toFloat() / total).coerceIn(0f, 1f)
    }
}
