package com.hoopsie.app.domain.rule

import com.hoopsie.app.domain.model.Catalog
import com.hoopsie.app.domain.model.Chapter
import com.hoopsie.app.domain.model.GameState
import com.hoopsie.app.domain.model.Level
import com.hoopsie.app.domain.model.StitchTask

/** Which levels and cloths are open. The next two unfinished levels are always playable. */
class LevelRules(
    private val catalog: Catalog,
    private val finished: Set<StitchTask>,
    private val game: GameState,
) {
    private val alwaysOpen: Set<Int> = catalog.levels.filter { it.task !in finished }.take(OPEN_AHEAD).map { it.number }.toSet()

    val doneCount: Int = catalog.levels.count { it.task in finished }
    val next: Level? = catalog.levels.firstOrNull { it.task !in finished }

    fun isDone(level: Level): Boolean = level.task in finished

    fun isOpen(level: Level): Boolean =
        game.everythingOpen || isDone(level) || level.number in alwaysOpen || level.number in game.boughtLevels

    fun isOpen(patternId: String): Boolean = catalog.levelOf(patternId)?.let(::isOpen) ?: true

    fun isDone(chapter: Chapter): Boolean = chapter.levels.all(::isDone)

    /** The first five cloths are free, the rest are chapter rewards. */
    fun openCloths(): List<Int> =
        (0 until FREE_CLOTHS) + catalog.chapters.filter(::isDone).map { it.rewardCloth }

    companion object {
        const val OPEN_AHEAD = 2
        const val FREE_CLOTHS = 5
        fun price(level: Level): Int = 10 + 5 * ((level.number - 1) / 8)
    }
}
