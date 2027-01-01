package com.hoopsie.app.domain

import com.hoopsie.app.domain.model.ChartSquare
import com.hoopsie.app.domain.model.FabricChart
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.domain.model.ThreadNeed
import com.hoopsie.app.domain.model.floss
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FabricChartTest {
    @Test
    fun `the empty cloth around a design is left out`() {
        val chart = FabricChart.of(listOf(Stitch(23, ThreadColor.Rose), Stitch(34, ThreadColor.Sage), Stitch(45, ThreadColor.Rose)), columns = 10)!!

        assertEquals(3, chart.width)
        assertEquals(3, chart.height)
        assertEquals(ChartSquare(0, 0, ThreadColor.Rose), chart.squares.first())
        assertEquals(listOf(ThreadNeed(ThreadColor.Rose, 2), ThreadNeed(ThreadColor.Sage, 1)), chart.threads)
    }

    @Test
    fun `a square counts once, with its last thread`() {
        val chart = FabricChart.of(listOf(Stitch(0, ThreadColor.Rose), Stitch(0, ThreadColor.Sky)), columns = 10)!!

        assertEquals(listOf(ThreadNeed(ThreadColor.Sky, 1)), chart.threads)
    }

    @Test
    fun `no stitches, no chart`() = assertNull(FabricChart.of(emptyList(), columns = 10))

    @Test
    fun `sizes follow 14 count cloth`() {
        assertEquals(2.0, FabricChart.inches(28), 0.001)
        assertEquals(5.08, FabricChart.centimetres(28), 0.001)
    }

    @Test
    fun `skeins are rounded up`() {
        assertEquals(1, ThreadNeed(ThreadColor.Rose, 1).skeins)
        assertEquals(1, ThreadNeed(ThreadColor.Rose, 1_400).skeins)
        assertEquals(2, ThreadNeed(ThreadColor.Rose, 1_401).skeins)
    }

    @Test
    fun `every thread has its own number`() = assertEquals(12, ThreadColor.entries.map { it.floss.number }.toSet().size)
}
