package com.hoopsie.app.domain.model

enum class StitchMode {
    /** Stitch the picture you see. */
    Classic,

    /** Only the current thread is visible, the picture is a surprise. */
    Secret,

    /** The left half is done, mirror it on the right. */
    OtherHalf,

    /** Nearly everything is done, find the wrongly coloured stitches. */
    OopsHunt,
}

/** What to stitch: the pattern and the way it is played. Two projects with the same task complete the same level. */
data class StitchTask(val patternId: String, val mode: StitchMode = StitchMode.Classic)

data class Level(val number: Int, val task: StitchTask)

data class Chapter(
    val id: String,
    val nameEn: String,
    val nameTr: String,
    val rewardCloth: Int,
    val levels: List<Level>,
) {
    fun name(language: String): String = if (language == "tr") nameTr else nameEn
}

data class Catalog(val patterns: List<Pattern>, val chapters: List<Chapter>) {
    private val byId = patterns.associateBy { it.id }
    private val blank = Pattern.blank()
    val levels: List<Level> = chapters.flatMap { it.levels }

    fun pattern(id: String): Pattern = if (id == BLANK_PATTERN_ID) blank else byId.getValue(id)

    /** The pattern as it is played: "other half" tasks use a mirrored chart. */
    fun patternFor(task: StitchTask): Pattern =
        pattern(task.patternId).let { if (task.mode == StitchMode.OtherHalf) it.mirrored() else it }

    fun levelOf(patternId: String): Level? = levels.firstOrNull { it.task.patternId == patternId }
    fun levelOf(task: StitchTask): Level? = levels.firstOrNull { it.task == task }
}
