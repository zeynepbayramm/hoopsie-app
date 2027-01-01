package com.hoopsie.app.ui

import com.hoopsie.app.FakeGameRepository
import com.hoopsie.app.FakePatternRepository
import com.hoopsie.app.FakeProjectRepository
import com.hoopsie.app.domain.model.GameState
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.rule.DailyPattern
import com.hoopsie.app.realCatalog
import com.hoopsie.app.ui.patterns.PatternItem
import com.hoopsie.app.ui.patterns.PatternsViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PatternsViewModelTest {
    private val projects = FakeProjectRepository()
    private val secretLevels = realCatalog.levels.filter { it.task.mode == StitchMode.Secret }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `secret patterns stay secret until they are finished`() = runTest {
        val viewModel = viewModel(GameState(everythingOpen = true))
        assertEquals(14, secretLevels.size)
        assertEquals(secretLevels.map { it.task }.toSet(), viewModel.items().filter { it.isSecret }.map { it.task }.toSet())

        val first = secretLevels.first()
        projects.save(Project(task = first.task, stitches = emptyList(), cloth = 0, updatedAt = 1, finishedAt = 1))
        val item = viewModel.items { all -> all.any { it.levelNumber == first.number && !it.isSecret } }.first { it.levelNumber == first.number }
        assertEquals(StitchMode.Classic, item.task.mode)
    }

    @Test
    fun `a locked pattern can be opened from the board`() = runTest {
        val viewModel = viewModel(GameState(buttons = 10))
        val locked = viewModel.items().first { it.levelNumber == 3 }
        assertFalse(locked.isOpen)
        viewModel.buy(locked)
        assertTrue(viewModel.items { all -> all.first { it.levelNumber == 3 }.isOpen }.isNotEmpty())
    }

    @Test
    fun `the daily pattern never shows a secret level`() {
        val secret = secretLevels.map { it.task.patternId }.toSet()
        val tasks = (0L until 400L).map { DailyPattern.of(LocalDate.of(2027, 1, 1).plusDays(it), realCatalog) }
        assertTrue(tasks.filter { it.patternId in secret }.all { it.mode == StitchMode.Secret })
    }

    private fun viewModel(state: GameState) = PatternsViewModel(FakePatternRepository(), projects, FakeGameRepository(state))

    private suspend fun PatternsViewModel.items(until: (List<PatternItem>) -> Boolean = { true }): List<PatternItem> =
        uiState.first { !it.loading && until(it.patterns) }.patterns
}
