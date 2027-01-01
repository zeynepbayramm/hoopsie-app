package com.hoopsie.app.domain

import com.hoopsie.app.FakeGameRepository
import com.hoopsie.app.FakePatternRepository
import com.hoopsie.app.FakeProjectRepository
import com.hoopsie.app.domain.model.GameState
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.domain.rule.DailyPattern
import com.hoopsie.app.domain.rule.LevelRules
import com.hoopsie.app.domain.rule.OopsHunt
import com.hoopsie.app.domain.usecase.FinishProject
import com.hoopsie.app.realCatalog
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRulesTest {
    private val levels = realCatalog.levels
    private val clock = Clock.fixed(Instant.parse("2027-01-02T10:00:00Z"), ZoneOffset.UTC)

    @Test
    fun `the catalog has 100 levels in 13 chapters and every level has a pattern`() {
        assertEquals(100, realCatalog.patterns.size)
        assertEquals(13, realCatalog.chapters.size)
        assertEquals((1..100).toList(), levels.map { it.number })
        assertEquals(100, levels.map { realCatalog.pattern(it.task.patternId) }.toSet().size)
    }

    @Test
    fun `every other half level is symmetrical`() {
        levels.filter { it.task.mode == StitchMode.OtherHalf }.forEach { level ->
            val p = realCatalog.patternFor(level.task)
            p.cells.indices.forEach { i ->
                assertEquals(p.cells[i], p.cells[i / p.width * p.width + p.width - 1 - i % p.width])
            }
        }
    }

    @Test
    fun `every oops hunt has mistakes, and they are always the same`() {
        realCatalog.patterns.forEach { pattern ->
            val mistakes = OopsHunt.mistakes(pattern)
            assertTrue("${pattern.id} has no mistakes", mistakes.isNotEmpty())
            assertTrue(mistakes.all { (cell, thread) -> pattern.cells[cell] != thread })
            assertEquals(mistakes, OopsHunt.mistakes(pattern))
        }
    }

    @Test
    fun `the next two unfinished levels are open`() {
        val rules = LevelRules(realCatalog, setOf(levels[0].task, levels[2].task), GameState())
        assertEquals(listOf(1, 2, 3, 4), levels.filter(rules::isOpen).map { it.number })
        assertEquals(2, rules.next?.number)
    }

    @Test
    fun `bought levels and open everything work`() {
        val bought = LevelRules(realCatalog, emptySet(), GameState(boughtLevels = setOf(50)))
        assertTrue(bought.isOpen(levels[49]))
        assertFalse(bought.isOpen(levels[50]))
        assertTrue(levels.all(LevelRules(realCatalog, emptySet(), GameState(everythingOpen = true))::isOpen))
    }

    @Test
    fun `the daily pattern changes with the date only`() {
        val day = LocalDate.of(2027, 1, 2)
        assertEquals(DailyPattern.of(day, realCatalog), DailyPattern.of(day, realCatalog))
        assertTrue((0L..9L).map { DailyPattern.of(day.plusDays(it), realCatalog) }.toSet().size > 5)
    }

    @Test
    fun `finishing the last level of a chapter pays buttons and a new cloth`() = runTest {
        val chapter = realCatalog.chapters.first()
        val projects = FakeProjectRepository(chapter.levels.dropLast(1).mapIndexed { i, level -> project(level.task, id = i + 1L, finishedAt = 1) })
        val game = FakeGameRepository()
        val (saved, reward) = FinishProject(FakePatternRepository(), projects, game, clock)(project(chapter.levels.last().task))

        assertEquals(chapter.rewardCloth, reward.newCloth)
        assertEquals(reward.buttons, game.state.value.buttons)
        assertTrue(reward.buttons >= 5)
        assertEquals(clock.millis(), projects.get(saved.id)?.finishedAt)
    }

    @Test
    fun `the daily bonus is paid once`() = runTest {
        val today = LocalDate.now(clock)
        val game = FakeGameRepository()
        val finish = FinishProject(FakePatternRepository(), FakeProjectRepository(), game, clock)
        val first = finish(project(StitchTask("kalp"), dailyDate = today)).second
        val second = finish(project(StitchTask("kalp"), dailyDate = today)).second
        assertEquals(setOf(today), game.state.value.dailyDone)
        assertTrue(first.buttons >= 15)
        assertEquals(2, second.buttons)
    }

    private fun project(task: StitchTask, id: Long = 0, finishedAt: Long? = null, dailyDate: LocalDate? = null) =
        Project(id, task, listOf(Stitch(1, ThreadColor.Rose)), cloth = 0, updatedAt = 0, finishedAt = finishedAt, dailyDate = dailyDate)
}
