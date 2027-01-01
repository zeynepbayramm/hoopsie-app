package com.hoopsie.app.domain.model

/** Whether charts can be bought in this version of the app. */
enum class Sale {
    /** There is no shop yet. */
    ComingSoon,

    /** A test build: unlocking works, and nothing is charged. */
    Test,
}

/** Which designs may be saved as a PDF: every one after buying, and otherwise one, for free. */
data class ChartAccess(val unlocked: Boolean = false, val freeDesign: String? = null, val sale: Sale = Sale.ComingSoon) {
    val isFreeLeft: Boolean get() = !unlocked && freeDesign == null

    /** Paid for, or the one that was free. It can be saved as often as the player likes. */
    fun owns(design: String): Boolean = unlocked || freeDesign == design

    fun canExport(design: String): Boolean = owns(design) || isFreeLeft

    companion object {
        /** A pattern is one design, however often it is stitched. Every own design counts by itself. */
        fun designOf(project: Project): String =
            if (project.task.patternId == BLANK_PATTERN_ID) "own:${project.id}" else project.task.patternId
    }
}
