package com.hoopsie.app.domain

import com.hoopsie.app.domain.model.Catalog
import com.hoopsie.app.domain.model.ChartAccess
import com.hoopsie.app.domain.model.GameState
import com.hoopsie.app.domain.model.Project
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface PatternRepository {
    suspend fun catalog(): Catalog
}

interface ProjectRepository {
    val projects: Flow<List<Project>>
    suspend fun get(id: Long): Project?

    /** Inserts or updates, and returns the id. */
    suspend fun save(project: Project): Long
    suspend fun setNote(id: Long, note: String)
    suspend fun delete(id: Long)
}

interface GameRepository {
    val state: Flow<GameState>
    suspend fun addButtons(amount: Int)

    /** Returns false when there are not enough buttons. */
    suspend fun buyLevel(number: Int, price: Int): Boolean
    suspend fun setEverythingOpen(open: Boolean)
    suspend fun markDailyDone(date: LocalDate)
    suspend fun toggleFavourite(patternId: String)
}

/** Who may save which fabric chart. */
interface ChartStore {
    val access: Flow<ChartAccess>

    /** Spends the free chart on this design. Does nothing when it is already spent, or not needed. */
    suspend fun useFree(design: String)

    /** Opens the charts of every design. */
    suspend fun unlock()
}
