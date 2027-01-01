package com.hoopsie.app.domain.rule

import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.model.ThreadColor

/**
 * The rules of the cloth. Immutable: every change returns a new board, which keeps undo simple
 * (the ViewModel holds on to the previous boards) and the rules easy to test without Android.
 */
data class StitchBoard(
    val pattern: Pattern,
    val mode: StitchMode,
    val placed: Map<Int, ThreadColor>,
    val prefilled: Int = 0,
    val mistakes: Map<Int, ThreadColor> = emptyMap(),
) {
    val isFree: Boolean get() = pattern.isBlank
    val ownStitches: Int get() = placed.size - prefilled
    val left: Int get() = if (isFree) 0 else pattern.stitchCells.size - placed.size
    val isComplete: Boolean get() = !isFree && left == 0
    val progress: Float
        get() {
            val total = pattern.stitchCells.size - prefilled
            return if (isFree || total <= 0) 0f else ownStitches.toFloat() / total
        }

    fun left(thread: ThreadColor): Int = pattern.stitchCells.count { pattern.cells[it] == thread && it !in placed }

    /** In a pattern only the right thread sticks. On a blank cloth anything goes. */
    fun accepts(cell: Int, thread: ThreadColor): Boolean = when {
        cell !in pattern.cells.indices -> false
        isFree -> placed[cell] != thread
        else -> cell !in placed && pattern.cells[cell] == thread
    }

    fun stitch(cells: Collection<Int>, thread: ThreadColor): StitchBoard {
        val accepted = cells.filter { accepts(it, thread) }
        return if (accepted.isEmpty()) this else copy(placed = placed + accepted.associateWith { thread })
    }

    /** Oops hunt: tapping a wrong stitch puts the right thread in, whatever thread is in hand. */
    fun fix(cell: Int): StitchBoard {
        val right = pattern.cells.getOrNull(cell)
        return if (right == null || cell !in mistakes || cell in placed) this else copy(placed = placed + (cell to right))
    }

    /** Only your own design can be unpicked, a pattern has no wrong stitches to take out. */
    fun unpick(cells: Collection<Int>): StitchBoard =
        if (!isFree || cells.none { it in placed }) this else copy(placed = placed - cells.toSet())

    fun cleared(): StitchBoard = copy(placed = placed.entries.take(prefilled).associate { it.toPair() })

    /** Adds the mirror image of every cell, around the vertical middle line. */
    fun withMirror(cells: Collection<Int>): Set<Int> =
        cells.flatMapTo(LinkedHashSet()) { listOf(it, it / pattern.width * pattern.width + pattern.width - 1 - it % pattern.width) }

    /** The square block of cells under a needle of the given [radius], clipped to the cloth. */
    fun brush(x: Int, y: Int, radius: Int): List<Int> = buildList {
        for (row in y - radius..y + radius) for (column in x - radius..x + radius) {
            if (column in 0 until pattern.width && row in 0 until pattern.height) add(row * pattern.width + column)
        }
    }

    fun toStitches(): List<Stitch> = placed.map { Stitch(it.key, it.value) }

    companion object {
        /** A new cloth, with the stitches that some modes start with. */
        fun start(pattern: Pattern, task: StitchTask): StitchBoard {
            val mistakes = if (task.mode == StitchMode.OopsHunt) OopsHunt.mistakes(pattern) else emptyMap()
            val cells = when (task.mode) {
                StitchMode.OtherHalf -> pattern.stitchCells.filter { it % pattern.width < (pattern.width + 1) / 2 }
                StitchMode.OopsHunt -> pattern.stitchCells.filter { it !in mistakes }
                else -> emptyList()
            }
            return StitchBoard(pattern, task.mode, cells.associateWith { pattern.cells[it]!! }, cells.size, mistakes)
        }

        fun resume(pattern: Pattern, task: StitchTask, stitches: List<Stitch>, prefilled: Int): StitchBoard =
            start(pattern, task).copy(placed = stitches.associate { it.cell to it.thread }, prefilled = prefilled)
    }
}
