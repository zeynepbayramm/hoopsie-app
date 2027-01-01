package com.hoopsie.app.ui.journey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Chapter
import com.hoopsie.app.domain.model.Level
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.rule.LevelRules
import com.hoopsie.app.ui.WhileSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JourneyUiState(
    val chapters: List<ChapterItem> = emptyList(),
    val done: Int = 0,
    val total: Int = 0,
    val buttons: Int = 0,
    val everythingOpen: Boolean = false,
)

data class ChapterItem(val chapter: Chapter, val levels: List<LevelItem>) {
    val done: Int get() = levels.count { it.status == LevelStatus.Done }
    val isDone: Boolean get() = done == levels.size
}

enum class LevelStatus { Done, Next, Open, Locked }

data class LevelItem(val level: Level, val pattern: Pattern, val status: LevelStatus, val price: Int, val draftId: Long)

@HiltViewModel
class JourneyViewModel @Inject constructor(
    private val patterns: PatternRepository,
    projects: ProjectRepository,
    private val game: GameRepository,
) : ViewModel() {
    val uiState: StateFlow<JourneyUiState> = combine(projects.projects, game.state) { all, state ->
        val catalog = patterns.catalog()
        val rules = LevelRules(catalog, all.filter { it.isFinished }.map { it.task }.toSet(), state)
        // Newest first, so the draft that is kept per task is the latest one.
        val drafts = all.filterNot { it.isFinished }.asReversed().associate { it.task to it.id }
        JourneyUiState(
            chapters = catalog.chapters.map { chapter ->
                ChapterItem(
                    chapter,
                    chapter.levels.map { level ->
                        LevelItem(
                            level = level,
                            pattern = catalog.patternFor(level.task),
                            status = when {
                                rules.isDone(level) -> LevelStatus.Done
                                level == rules.next -> LevelStatus.Next
                                rules.isOpen(level) -> LevelStatus.Open
                                else -> LevelStatus.Locked
                            },
                            price = LevelRules.price(level),
                            draftId = drafts[level.task] ?: 0,
                        )
                    },
                )
            },
            done = rules.doneCount,
            total = catalog.levels.size,
            buttons = state.buttons,
            everythingOpen = state.everythingOpen,
        )
    }.stateIn(viewModelScope, WhileSubscribed, JourneyUiState())

    fun buy(item: LevelItem) {
        viewModelScope.launch { game.buyLevel(item.level.number, item.price) }
    }

    fun setEverythingOpen(open: Boolean) {
        viewModelScope.launch { game.setEverythingOpen(open) }
    }
}
