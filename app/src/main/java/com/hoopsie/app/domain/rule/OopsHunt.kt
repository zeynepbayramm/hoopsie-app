package com.hoopsie.app.domain.rule

import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.ThreadColor
import kotlin.math.abs
import kotlin.random.Random

/** Chooses which stitches of a pattern are wrong. The same pattern always gives the same mistakes. */
object OopsHunt {
    private const val MIN_DISTANCE = 4
    private const val MIN_CONTRAST = 90

    fun mistakes(pattern: Pattern): Map<Int, ThreadColor> {
        val random = Random(pattern.id.hashCode())
        val target = (6 + pattern.stitchCells.size / 150).coerceAtMost(12)
        val result = LinkedHashMap<Int, ThreadColor>()
        for (cell in pattern.stitchCells.filter { it.isInsideOneColour(pattern) }.shuffled(random)) {
            if (result.size == target) break
            if (result.keys.any { distance(it, cell, pattern.width) < MIN_DISTANCE }) continue
            val right = pattern.cells[cell] ?: continue
            val options = pattern.threads.filter { it != right && abs(it.brightness - right.brightness) > MIN_CONTRAST }
            if (options.isNotEmpty()) result[cell] = options.random(random)
        }
        return result
    }

    /** A mistake on an edge would look like part of the drawing, so all four neighbours must match. */
    private fun Int.isInsideOneColour(p: Pattern): Boolean {
        val x = this % p.width
        val y = this / p.width
        if (x == 0 || y == 0 || x == p.width - 1 || y == p.height - 1) return false
        return listOf(this - 1, this + 1, this - p.width, this + p.width).all { p.cells[it] == p.cells[this] }
    }

    private fun distance(a: Int, b: Int, width: Int) = abs(a % width - b % width) + abs(a / width - b / width)
}
