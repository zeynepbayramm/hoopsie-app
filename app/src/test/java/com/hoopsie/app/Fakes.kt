package com.hoopsie.app

import com.hoopsie.app.data.pattern.CatalogParser
import com.hoopsie.app.domain.ChartStore
import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Catalog
import com.hoopsie.app.domain.model.ChartAccess
import com.hoopsie.app.domain.model.GameState
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.Project
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The patterns that really ship with the app. */
val realCatalog: Catalog by lazy { CatalogParser.parse(File("src/main/assets/patterns.json").readText()) }

fun patternOf(vararg rows: String, id: String = "test") = Pattern.fromRows(id, "Test", "Deneme", 0, rows.toList())

class FakePatternRepository(private val catalog: Catalog = realCatalog) : PatternRepository {
    override suspend fun catalog() = catalog
}

class FakeProjectRepository(initial: List<Project> = emptyList()) : ProjectRepository {
    override val projects = MutableStateFlow(initial)
    private var nextId = 100L

    override suspend fun get(id: Long) = projects.value.firstOrNull { it.id == id }

    override suspend fun save(project: Project): Long {
        val id = if (project.id == 0L) nextId++ else project.id
        projects.update { all -> all.filterNot { it.id == id } + project.copy(id = id) }
        return id
    }

    override suspend fun setNote(id: Long, note: String) =
        projects.update { all -> all.map { if (it.id == id) it.copy(note = note) else it } }

    override suspend fun delete(id: Long) = projects.update { all -> all.filterNot { it.id == id } }
}

class FakeGameRepository(initial: GameState = GameState()) : GameRepository {
    override val state = MutableStateFlow(initial)

    override suspend fun addButtons(amount: Int) = state.update { it.copy(buttons = it.buttons + amount) }

    override suspend fun buyLevel(number: Int, price: Int): Boolean {
        if (state.value.buttons < price) return false
        state.update { it.copy(buttons = it.buttons - price, boughtLevels = it.boughtLevels + number) }
        return true
    }

    override suspend fun setEverythingOpen(open: Boolean) = state.update { it.copy(everythingOpen = open) }

    override suspend fun markDailyDone(date: LocalDate) = state.update { it.copy(dailyDone = it.dailyDone + date) }

    override suspend fun toggleFavourite(patternId: String) =
        state.update { it.copy(favourites = if (patternId in it.favourites) it.favourites - patternId else it.favourites + patternId) }
}

class FakeChartStore(initial: ChartAccess = ChartAccess()) : ChartStore {
    override val access = MutableStateFlow(initial)

    override suspend fun useFree(design: String) = access.update { if (it.isFreeLeft) it.copy(freeDesign = design) else it }

    override suspend fun unlock() = access.update { it.copy(unlocked = true) }
}
