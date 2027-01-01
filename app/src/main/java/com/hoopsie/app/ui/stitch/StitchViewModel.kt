package com.hoopsie.app.ui.stitch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.hoopsie.app.di.ApplicationScope
import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Reward
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.domain.rule.LevelRules
import com.hoopsie.app.domain.rule.StitchBoard
import com.hoopsie.app.domain.usecase.FinishProject
import com.hoopsie.app.ui.navigation.StitchRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class StitchViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val patterns: PatternRepository,
    private val projects: ProjectRepository,
    private val game: GameRepository,
    private val finishProject: FinishProject,
    private val clock: Clock,
    @param:ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {
    private val _uiState = MutableStateFlow<StitchUiState>(StitchUiState.Loading)
    val uiState: StateFlow<StitchUiState> = _uiState.asStateFlow()

    private lateinit var project: Project
    private val undoStack = ArrayDeque<StitchBoard>()
    private var strokeStart: StitchBoard? = null

    /** Saves run one after the other, so a slow old save can never overwrite a newer one. */
    private val saving = Mutex()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val route = savedState.toRoute<StitchRoute>()
        val catalog = patterns.catalog()
        val existing = (savedState[SAVED_ID] ?: route.projectId).takeIf { it != 0L }?.let { projects.get(it) }
        val task = existing?.task ?: StitchTask(route.patternId, StitchMode.valueOf(route.mode))
        val pattern = catalog.patternFor(task)
        val board = existing?.let { StitchBoard.resume(pattern, task, it.stitches, it.prefilled) } ?: StitchBoard.start(pattern, task)
        project = existing ?: Project(
            task = task,
            stitches = board.toStitches(),
            prefilled = board.prefilled,
            cloth = pattern.cloth,
            updatedAt = clock.millis(),
            dailyDate = route.daily.takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
        )
        val finished = projects.projects.first().filter { it.isFinished }.map { it.task }.toSet()
        val cloths = LevelRules(catalog, finished, game.state.first()).openCloths()
        val thread = if (board.isFree) ThreadColor.Burgundy else board.firstUnfinishedThread() ?: pattern.threads.first()
        _uiState.value = StitchUiState.Ready(
            board = board,
            thread = thread,
            threads = board.threadChoices(),
            cloth = project.cloth,
            cloths = (cloths + project.cloth).distinct(),
            isFinished = project.isFinished,
        )
    }

    /** Called for every square the finger passes. One drag, from down to up, is one undo step. */
    fun onStitch(points: List<GridPoint>) = updateReady { state ->
        if (state.isFinished) return@updateReady state
        val before = state.board
        val radius = if (before.mode == StitchMode.OopsHunt) 0 else state.needle.radius
        val touched = points.flatMapTo(LinkedHashSet()) { before.brush(it.x, it.y, radius) }
        val cells: Set<Int> = if (state.mirror) before.withMirror(touched) else touched
        val after = when {
            before.mode == StitchMode.OopsHunt -> cells.fold(before) { board, cell -> board.fix(cell) }
            state.unpicking -> before.unpick(cells)
            else -> before.stitch(cells, state.thread)
        }
        if (after === before) return@updateReady state
        if (strokeStart == null) strokeStart = before
        state.with(after)
    }

    fun onStrokeEnd() {
        val start = strokeStart ?: return
        strokeStart = null
        pushUndo(start)
        updateReady { state ->
            val threadDone = !state.board.isFree && state.board.left(state.thread) == 0
            state.copy(
                thread = if (threadDone) state.board.firstUnfinishedThread() ?: state.thread else state.thread,
                canUndo = true,
            )
        }
        val board = ready()?.board ?: return
        if (board.isComplete) finish() else save(board)
    }

    fun onThread(thread: ThreadColor) = updateReady { it.copy(thread = thread, unpicking = false) }

    fun onNeedle() = updateReady { it.copy(needle = it.needle.next()) }

    fun onMirror() = updateReady { it.copy(mirror = !it.mirror) }

    fun onUnpick() = updateReady { it.copy(unpicking = !it.unpicking) }

    fun onUndo() {
        val board = undoStack.removeLastOrNull() ?: return
        updateReady { it.with(board).copy(canUndo = undoStack.isNotEmpty()) }
        save(board)
    }

    fun onClear() {
        val state = ready() ?: return
        if (state.board.ownStitches == 0) return
        pushUndo(state.board)
        val cleared = state.board.cleared()
        updateReady { it.with(cleared).copy(canUndo = true) }
        save(cleared)
    }

    fun onCloth(cloth: Int) {
        updateReady { it.copy(cloth = cloth) }
        ready()?.let { save(it.board) }
    }

    /** Patterns finish themselves with the last stitch, your own design is done when you say so. */
    fun onFinishOwnDesign() {
        val state = ready() ?: return
        if (state.board.isFree && state.board.placed.isNotEmpty()) finish()
    }

    /** Hands over the saved project, after the last stitch is in the database. */
    fun onChart(open: (Long) -> Unit) {
        viewModelScope.launch {
            val id = saving.withLock { project.id }
            if (id != 0L) open(id)
        }
    }

    fun onRewardSeen() = updateReady { it.copy(reward = null) }

    private fun finish() {
        val state = ready() ?: return
        updateReady { it.copy(isFinished = true, canUndo = false) }
        launchSave {
            val (finished, reward) = finishProject(project.copy(stitches = state.board.toStitches(), cloth = state.cloth))
            remember(finished)
            showReward(reward)
        }
    }

    private fun showReward(reward: Reward) = updateReady { it.copy(reward = reward) }

    /** An untouched cloth is not a draft, so it is never stored, and clearing one removes it. */
    private fun save(board: StitchBoard) {
        val cloth = ready()?.cloth ?: return
        launchSave {
            val next = project.copy(stitches = board.toStitches(), cloth = cloth, updatedAt = clock.millis())
            when {
                board.ownStitches > 0 -> remember(next.copy(id = projects.save(next)))
                project.id != 0L -> {
                    projects.delete(project.id)
                    remember(next.copy(id = 0))
                }
            }
        }
    }

    private fun remember(saved: Project) {
        project = saved
        savedState[SAVED_ID] = saved.id
    }

    /** Not in viewModelScope: leaving the screen must not cancel the last save. */
    private fun launchSave(block: suspend () -> Unit) {
        appScope.launch { saving.withLock { block() } }
    }

    private fun pushUndo(board: StitchBoard) {
        undoStack.addLast(board)
        if (undoStack.size > MAX_UNDO) undoStack.removeFirst()
    }

    private fun ready() = _uiState.value as? StitchUiState.Ready

    private fun updateReady(change: (StitchUiState.Ready) -> StitchUiState.Ready) =
        _uiState.update { if (it is StitchUiState.Ready) change(it) else it }

    private fun StitchUiState.Ready.with(board: StitchBoard) = copy(board = board, threads = board.threadChoices())

    private fun StitchBoard.threadChoices(): List<ThreadChoice> =
        if (isFree) ThreadColor.entries.map { ThreadChoice(it, null) } else pattern.threads.map { ThreadChoice(it, left(it)) }

    private fun StitchBoard.firstUnfinishedThread(): ThreadColor? = pattern.threads.firstOrNull { left(it) > 0 }

    private companion object {
        const val SAVED_ID = "savedProjectId"
        const val MAX_UNDO = 60
    }
}
