package com.hoopsie.app.data.game

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.model.GameState
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreGameRepository @Inject constructor(private val store: DataStore<Preferences>) : GameRepository {
    override val state: Flow<GameState> = store.data.map { prefs ->
        GameState(
            buttons = prefs[BUTTONS] ?: 0,
            boughtLevels = prefs[BOUGHT].orEmpty().mapNotNull(String::toIntOrNull).toSet(),
            everythingOpen = prefs[ALL_OPEN] ?: false,
            dailyDone = prefs[DAILY].orEmpty().map(LocalDate::parse).toSet(),
            favourites = prefs[FAVOURITES].orEmpty(),
        )
    }

    override suspend fun addButtons(amount: Int) {
        store.edit { it[BUTTONS] = (it[BUTTONS] ?: 0) + amount }
    }

    override suspend fun buyLevel(number: Int, price: Int): Boolean {
        var bought = false
        store.edit {
            val buttons = it[BUTTONS] ?: 0
            bought = buttons >= price
            if (bought) {
                it[BUTTONS] = buttons - price
                it[BOUGHT] = it[BOUGHT].orEmpty() + number.toString()
            }
        }
        return bought
    }

    override suspend fun setEverythingOpen(open: Boolean) {
        store.edit { it[ALL_OPEN] = open }
    }

    override suspend fun markDailyDone(date: LocalDate) {
        store.edit { it[DAILY] = it[DAILY].orEmpty() + date.toString() }
    }

    override suspend fun toggleFavourite(patternId: String) {
        store.edit {
            val now = it[FAVOURITES].orEmpty()
            it[FAVOURITES] = if (patternId in now) now - patternId else now + patternId
        }
    }

    private companion object {
        val BUTTONS = intPreferencesKey("buttons")
        val BOUGHT = stringSetPreferencesKey("bought_levels")
        val ALL_OPEN = booleanPreferencesKey("everything_open")
        val DAILY = stringSetPreferencesKey("daily_done")
        val FAVOURITES = stringSetPreferencesKey("favourites")
    }
}
