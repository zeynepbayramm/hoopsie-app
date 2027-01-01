package com.hoopsie.app.ui.patterns

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Chapter
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.rule.LevelRules
import com.hoopsie.app.ui.WhileSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PatternFilter {
    data object All : PatternFilter
    data object Favourites : PatternFilter
    data class InChapter(val id: String) : PatternFilter
}

data class PatternsUiState(
    val filter: PatternFilter = PatternFilter.All,
    val chapters: List<Chapter> = emptyList(),
    val patterns: List<PatternItem> = emptyList(),
    val buttons: Int = 0,
    val loading: Boolean = true,
)

data class PatternItem(
    val pattern: Pattern,
    /** What a tap starts: a secret pattern stays secret on the board too, until it is finished. */
    val task: StitchTask,
    val levelNumber: Int,
    val price: Int,
    val isOpen: Boolean,
    val isFavourite: Boolean,
    val draftId: Long,
) {
    val isSecret: Boolean get() = task.mode == StitchMode.Secret
}

@HiltViewModel
class PatternsViewModel @Inject constructor(
    private val patterns: PatternRepository,
    projects: ProjectRepository,
    private val game: GameRepository,
) : ViewModel() {
    private val filter = MutableStateFlow<PatternFilter>(PatternFilter.All)

    val uiState: StateFlow<PatternsUiState> = combine(projects.projects, game.state, filter) { all, state, filter ->
        val catalog = patterns.catalog()
        val seen = all.filter { it.isFinished }.map { it.task.patternId }.toSet()
        val rules = LevelRules(catalog, all.filter { it.isFinished }.map { it.task }.toSet(), state)
        val drafts = all.filterNot { it.isFinished }.asReversed().associate { it.task to it.id }
        val shown = when (filter) {
            PatternFilter.All -> catalog.patterns
            PatternFilter.Favourites -> catalog.patterns.filter { it.id in state.favourites }
            is PatternFilter.InChapter ->
                catalog.chapters.first { it.id == filter.id }.levels.map { catalog.pattern(it.task.patternId) }
        }
        PatternsUiState(
            filter = filter,
            chapters = catalog.chapters,
            patterns = shown.map { pattern ->
                val level = catalog.levelOf(pattern.id)
                val isSecret = level?.task?.mode == StitchMode.Secret && pattern.id !in seen
                val task = StitchTask(pattern.id, if (isSecret) StitchMode.Secret else StitchMode.Classic)
                PatternItem(
                    pattern = pattern,
                    task = task,
                    levelNumber = level?.number ?: 0,
                    price = level?.let(LevelRules::price) ?: 0,
                    isOpen = rules.isOpen(pattern.id),
                    isFavourite = pattern.id in state.favourites,
                    draftId = drafts[task] ?: 0,
                )
            },
            buttons = state.buttons,
            loading = false,
        )
    }.stateIn(viewModelScope, WhileSubscribed, PatternsUiState())

    fun onFilter(value: PatternFilter) {
        filter.value = value
    }

    fun buy(item: PatternItem) {
        viewModelScope.launch { game.buyLevel(item.levelNumber, item.price) }
    }

    fun onFavourite(patternId: String) {
        viewModelScope.launch { game.toggleFavourite(patternId) }
    }
}
