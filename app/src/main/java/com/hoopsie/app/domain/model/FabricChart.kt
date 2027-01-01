package com.hoopsie.app.domain.model

/** A thread from the shop. The names are the official English ones, so they match the label. */
data class Floss(val number: String, val name: String)

/** The DMC thread that is closest to the colour on the screen. */
val ThreadColor.floss: Floss
    get() = when (this) {
        ThreadColor.Burgundy -> Floss("816", "Garnet")
        ThreadColor.Rose -> Floss("3731", "Dusty Rose Very Dark")
        ThreadColor.Blush -> Floss("776", "Pink Medium")
        ThreadColor.Cinnamon -> Floss("3772", "Desert Sand Very Dark")
        ThreadColor.Cream -> Floss("712", "Cream")
        ThreadColor.Sage -> Floss("3364", "Pine Green")
        ThreadColor.Olive -> Floss("3362", "Pine Green Dark")
        ThreadColor.Honey -> Floss("3820", "Straw Dark")
        ThreadColor.Plum -> Floss("154", "Grape Very Dark")
        ThreadColor.Lilac -> Floss("210", "Lavender Medium")
        ThreadColor.Apricot -> Floss("3853", "Autumn Gold Dark")
        ThreadColor.Sky -> Floss("799", "Delft Blue Medium")
    }

data class ChartSquare(val x: Int, val y: Int, val thread: ThreadColor)

data class ThreadNeed(val thread: ThreadColor, val stitches: Int) {
    /** One skein, used with two strands on 14 count cloth, is enough for about 1,400 crosses. */
    val skeins: Int get() = (stitches + STITCHES_PER_SKEIN - 1) / STITCHES_PER_SKEIN

    private companion object {
        const val STITCHES_PER_SKEIN = 1_400
    }
}

/** A finished piece as a chart for real 14 count Aida cloth, without the empty cloth around it. */
data class FabricChart(val width: Int, val height: Int, val squares: List<ChartSquare>) {
    /** What to buy, the most used thread first. */
    val threads: List<ThreadNeed> =
        squares.groupingBy { it.thread }.eachCount().map { (thread, count) -> ThreadNeed(thread, count) }.sortedByDescending { it.stitches }

    companion object {
        /** Three inches of spare cloth on every side, enough to put it in a hoop. */
        const val SPARE_STITCHES = 2 * 3 * 14

        fun inches(stitches: Int): Double = stitches / 14.0
        fun centimetres(stitches: Int): Double = inches(stitches) * 2.54

        /** Null when nothing has been stitched. [columns] is the width of the cloth in squares. */
        fun of(stitches: List<Stitch>, columns: Int): FabricChart? {
            if (stitches.isEmpty()) return null
            // A square that was stitched twice shows the last thread.
            val placed = stitches.associate { it.cell to it.thread }
            val left = placed.keys.minOf { it % columns }
            val top = placed.keys.minOf { it / columns }
            return FabricChart(
                width = placed.keys.maxOf { it % columns } - left + 1,
                height = placed.keys.maxOf { it / columns } - top + 1,
                squares = placed.map { (cell, thread) -> ChartSquare(cell % columns - left, cell / columns - top, thread) },
            )
        }
    }
}
