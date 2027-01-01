package com.hoopsie.app.domain.model

const val BLANK_PATTERN_ID = "blank"

/**
 * A chart: [cells] holds one entry per square, row by row, null where the cloth stays empty.
 */
data class Pattern(
    val id: String,
    val nameEn: String,
    val nameTr: String,
    val cloth: Int,
    val width: Int,
    val height: Int,
    val cells: List<ThreadColor?>,
) {
    val isBlank: Boolean get() = id == BLANK_PATTERN_ID

    /** Cells that need a stitch, in reading order. */
    val stitchCells: List<Int> by lazy { cells.indices.filter { cells[it] != null } }

    /** Threads used by the pattern, the most used one first. */
    val threads: List<ThreadColor> by lazy {
        cells.filterNotNull().groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
    }

    fun name(language: String): String = if (language == "tr") nameTr else nameEn

    /** Copies the left half onto the right half, so an "other half" level is truly symmetrical. */
    fun mirrored(): Pattern = copy(
        cells = List(cells.size) { i ->
            val x = i % width
            val y = i / width
            cells[y * width + minOf(x, width - 1 - x)]
        },
    )

    companion object {
        fun fromRows(id: String, nameEn: String, nameTr: String, cloth: Int, rows: List<String>): Pattern {
            val width = rows.first().length
            require(rows.all { it.length == width }) { "Rows of $id have different lengths" }
            return Pattern(id, nameEn, nameTr, cloth, width, rows.size, rows.flatMap { row -> row.map(ThreadColor::fromCode) })
        }

        fun blank(width: Int = 40, height: Int = 44): Pattern =
            Pattern(BLANK_PATTERN_ID, "My design", "Benim desenim", 0, width, height, List(width * height) { null })
    }
}
