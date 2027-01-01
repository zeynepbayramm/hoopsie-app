package com.hoopsie.app.domain.usecase

import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Reward
import com.hoopsie.app.domain.rule.LevelRules
import com.hoopsie.app.domain.rule.Rewards
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Moves a project to the journal and pays out what it earned. */
class FinishProject @Inject constructor(
    private val patterns: PatternRepository,
    private val projects: ProjectRepository,
    private val game: GameRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(project: Project): Pair<Project, Reward> {
        val catalog = patterns.catalog()
        val pattern = catalog.patternFor(project.task)
        val finishedBefore = projects.projects.first().filter { it.isFinished }.map { it.task }.toSet()
        val state = game.state.first()
        val today = LocalDate.now(clock)
        val isDaily = project.dailyDate == today && today !in state.dailyDone

        val buttons = Rewards.buttons(
            isBlank = pattern.isBlank,
            patternSize = pattern.stitchCells.size,
            ownStitches = project.ownStitches,
            doneBefore = project.task in finishedBefore,
            daily = isDaily,
        )
        val clothsBefore = LevelRules(catalog, finishedBefore, state).openCloths()
        val clothsAfter = LevelRules(catalog, finishedBefore + project.task, state).openCloths()

        val finished = project.copy(finishedAt = clock.millis(), updatedAt = clock.millis())
        val id = projects.save(finished)
        game.addButtons(buttons)
        if (isDaily) game.markDailyDone(today)
        return finished.copy(id = id) to Reward(buttons, (clothsAfter - clothsBefore.toSet()).firstOrNull())
    }
}
