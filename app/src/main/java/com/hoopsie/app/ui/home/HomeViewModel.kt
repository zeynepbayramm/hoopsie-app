package com.hoopsie.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Level
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.rule.DailyPattern
import com.hoopsie.app.domain.rule.LevelRules
import com.hoopsie.app.ui.WhileSubscribed
import com.hoopsie.app.ui.navigation.StitchRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val drafts: List<DraftItem> = emptyList(),
    val hoopPattern: Pattern? = null,
    val daily: DailyItem? = null,
    val journey: JourneySummary = JourneySummary(),
)

data class DraftItem(val project: Project, val pattern: Pattern, val progress: Float) {
    val isSecret: Boolean get() = project.task.mode == StitchMode.Secret
}

data class DailyItem(val task: StitchTask, val pattern: Pattern, val done: Boolean, val route: StitchRoute)

data class JourneySummary(val next: Level? = null, val done: Int = 0, val total: Int = 0, val buttons: Int = 0)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val patterns: PatternRepository,
    private val projects: ProjectRepository,
    game: GameRepository,
    private val clock: Clock,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(projects.projects, game.state) { all, state ->
        val catalog = patterns.catalog()
        val finished = all.filter { it.isFinished }
        val drafts = all.filterNot { it.isFinished }.map { project ->
            val pattern = catalog.patternFor(project.task)
            DraftItem(project, pattern, project.progress(pattern))
        }
        val rules = LevelRules(catalog, finished.map { it.task }.toSet(), state)
        HomeUiState(
            loading = false,
            drafts = drafts,
            hoopPattern = drafts.firstOrNull()?.pattern ?: catalog.pattern("kaz2"),
            daily = daily(all, state.dailyDone, catalog::patternFor) { DailyPattern.of(it, catalog) },
            journey = JourneySummary(rules.next, rules.doneCount, catalog.levels.size, state.buttons),
        )
    }.stateIn(viewModelScope, WhileSubscribed, HomeUiState())

    fun deleteDraft(id: Long) {
        viewModelScope.launch { projects.delete(id) }
    }

    private fun daily(
        all: List<Project>,
        doneDates: Set<LocalDate>,
        patternFor: (StitchTask) -> Pattern,
        pick: (LocalDate) -> StitchTask,
    ): DailyItem {
        val today = LocalDate.now(clock)
        val task = pick(today)
        val started = all.firstOrNull { it.dailyDate == today }
        val route = StitchRoute(started?.id ?: 0, task.patternId, task.mode.name, today.toString())
        return DailyItem(task, patternFor(task), today in doneDates, route)
    }
}
