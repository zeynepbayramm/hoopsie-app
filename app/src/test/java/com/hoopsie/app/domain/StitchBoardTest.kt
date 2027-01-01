package com.hoopsie.app.domain

import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.model.ThreadColor.Burgundy
import com.hoopsie.app.domain.model.ThreadColor.Rose
import com.hoopsie.app.domain.rule.StitchBoard
import com.hoopsie.app.patternOf
import com.hoopsie.app.realCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class StitchBoardTest {
    private val pattern = patternOf(
        "rr.p",
        "rr.p",
    )
    private val board = StitchBoard.start(pattern, StitchTask("test"))

    @Test
    fun `only the right thread sticks to a pattern`() {
        val after = board.stitch(listOf(0, 2, 3), Burgundy)
        assertEquals(mapOf(0 to Burgundy), after.placed)
        assertEquals(3, after.left(Burgundy))
        assertEquals(2, after.left(Rose))
    }

    @Test
    fun `a stitch that changes nothing returns the same board`() {
        assertSame(board, board.stitch(listOf(2), Burgundy))
        val once = board.stitch(listOf(0), Burgundy)
        assertSame(once, once.stitch(listOf(0), Burgundy))
    }

    @Test
    fun `the last stitch completes the pattern`() {
        val almost = board.stitch(listOf(0, 1, 4, 5), Burgundy).stitch(listOf(3), Rose)
        assertFalse(almost.isComplete)
        val done = almost.stitch(listOf(7), Rose)
        assertTrue(done.isComplete)
        assertEquals(1f, done.progress)
    }

    @Test
    fun `a blank cloth takes any thread, can be recoloured and unpicked, and never completes itself`() {
        val blank = StitchBoard.start(Pattern.blank(4, 2), StitchTask("blank"))
        val stitched = blank.stitch(listOf(0, 1), Rose).stitch(listOf(1), Burgundy)
        assertEquals(mapOf(0 to Rose, 1 to Burgundy), stitched.placed)
        assertEquals(mapOf(1 to Burgundy), stitched.unpick(listOf(0)).placed)
        assertFalse(stitched.isComplete)
    }

    @Test
    fun `patterns can not be unpicked`() {
        val stitched = board.stitch(listOf(0), Burgundy)
        assertSame(stitched, stitched.unpick(listOf(0)))
    }

    @Test
    fun `mirror adds the square on the other side`() {
        assertEquals(setOf(0, 3, 5, 6), board.withMirror(listOf(0, 5)))
    }

    @Test
    fun `the needle is clipped at the edge of the cloth`() {
        assertEquals(listOf(0, 1, 4, 5), board.brush(0, 0, radius = 1))
        assertEquals(emptyList<Int>(), board.brush(-3, 0, radius = 1))
    }

    @Test
    fun `other half starts with the left side and clearing keeps it`() {
        val task = StitchTask("fiyonk", StitchMode.OtherHalf)
        val half = StitchBoard.start(realCatalog.patternFor(task), task)
        assertTrue(half.prefilled > 0)
        assertEquals(0f, half.progress)
        val cell = half.pattern.stitchCells.first { it !in half.placed }
        val stitched = half.stitch(listOf(cell), half.pattern.cells[cell]!!)
        assertEquals(1, stitched.ownStitches)
        assertEquals(half.placed, stitched.cleared().placed)
    }

    @Test
    fun `an oops hunt is finished by tapping every mistake`() {
        val task = StitchTask("dugme", StitchMode.OopsHunt)
        val hunt = StitchBoard.start(realCatalog.patternFor(task), task)
        assertEquals(hunt.mistakes.size, hunt.left)
        assertSame(hunt, hunt.fix(hunt.placed.keys.first()))
        assertTrue(hunt.mistakes.keys.fold(hunt) { board, cell -> board.fix(cell) }.isComplete)
    }
}
