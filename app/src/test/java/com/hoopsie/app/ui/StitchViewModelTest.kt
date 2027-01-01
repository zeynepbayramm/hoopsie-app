package com.hoopsie.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hoopsie.app.FakeGameRepository
import com.hoopsie.app.FakePatternRepository
import com.hoopsie.app.FakeProjectRepository
import com.hoopsie.app.domain.model.BLANK_PATTERN_ID
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.domain.usecase.FinishProject
import com.hoopsie.app.realCatalog
import com.hoopsie.app.ui.stitch.GridPoint
import com.hoopsie.app.ui.stitch.StitchUiState
import com.hoopsie.app.ui.stitch.StitchViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class StitchViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val projects = FakeProjectRepository()
    private val game = FakeGameRepository()
    private val clock = Clock.fixed(Instant.parse("2027-01-02T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `opening a pattern does not create a draft until the first stitch`() {
        val viewModel = open("kalp")
        assertTrue(projects.projects.value.isEmpty())
        viewModel.tapFirst(ThreadColor.Burgundy)
        assertEquals(1, projects.projects.value.size)
        assertEquals(1, projects.projects.value.single().stitches.size)
    }

    @Test
    fun `undoing the only stitch removes the draft`() {
        val viewModel = open("kalp")
        viewModel.tapFirst(ThreadColor.Burgundy)
        viewModel.onUndo()
        assertTrue(projects.projects.value.isEmpty())
        assertFalse(viewModel.ready().canUndo)
    }

    @Test
    fun `a draft continues where it was left`() {
        open("kalp").tapFirst(ThreadColor.Burgundy)
        val again = open("kalp", projectId = projects.projects.value.single().id)
        assertEquals(1, again.ready().board.ownStitches)
        again.tapFirst(ThreadColor.Burgundy)
        assertEquals(2, projects.projects.value.single().stitches.size)
    }

    @Test
    fun `clear all can be undone`() {
        val viewModel = open("kalp")
        viewModel.tapFirst(ThreadColor.Burgundy)
        viewModel.onClear()
        assertEquals(0, viewModel.ready().board.ownStitches)
        viewModel.onUndo()
        assertEquals(1, viewModel.ready().board.ownStitches)
        assertEquals(1, projects.projects.value.size)
    }

    @Test
    fun `finishing a pattern moves to the next thread, then pays the reward once`() {
        val pattern = realCatalog.pattern("kalp")
        val viewModel = open("kalp")
        pattern.threads.forEach { thread ->
            assertEquals(thread, viewModel.ready().thread)
            viewModel.onStitch(pattern.stitchCells.filter { pattern.cells[it] == thread }.map { GridPoint(it % pattern.width, it / pattern.width) })
            viewModel.onStrokeEnd()
        }
        val state = viewModel.ready()
        assertTrue(state.isFinished)
        assertNotNull(state.reward)
        assertEquals(state.reward!!.buttons, game.state.value.buttons)
        assertTrue(projects.projects.value.single().isFinished)
    }

    @Test
    fun `mirror stitches both sides of your own design`() {
        val viewModel = open(BLANK_PATTERN_ID)
        viewModel.onMirror()
        viewModel.onStitch(listOf(GridPoint(0, 0)))
        viewModel.onStrokeEnd()
        assertEquals(setOf(0, viewModel.ready().pattern.width - 1), viewModel.ready().board.placed.keys)
        viewModel.onFinishOwnDesign()
        assertTrue(projects.projects.value.single().isFinished)
    }

    private fun open(patternId: String, projectId: Long = 0): StitchViewModel = StitchViewModel(
        savedState = SavedStateHandle(
            mapOf("projectId" to projectId, "patternId" to patternId, "mode" to StitchMode.Classic.name, "daily" to ""),
        ),
        patterns = FakePatternRepository(),
        projects = projects,
        game = game,
        finishProject = FinishProject(FakePatternRepository(), projects, game, clock),
        clock = clock,
        appScope = CoroutineScope(dispatcher),
    )

    private fun StitchViewModel.ready() = uiState.value as StitchUiState.Ready

    /** Puts one stitch in the first empty square of [thread]. */
    private fun StitchViewModel.tapFirst(thread: ThreadColor) {
        val board = ready().board
        val cell = board.pattern.stitchCells.first { board.pattern.cells[it] == thread && it !in board.placed }
        onThread(thread)
        onStitch(listOf(GridPoint(cell % board.pattern.width, cell / board.pattern.width)))
        onStrokeEnd()
    }
}
