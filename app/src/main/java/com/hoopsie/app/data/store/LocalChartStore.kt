package com.hoopsie.app.data.store

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hoopsie.app.domain.ChartStore
import com.hoopsie.app.domain.model.ChartAccess
import com.hoopsie.app.domain.model.Sale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Keeps the free chart on the device. Google Play Billing takes over [unlock] once the app is in the store. */
class LocalChartStore @Inject constructor(private val store: DataStore<Preferences>, private val sale: Sale) : ChartStore {
    override val access: Flow<ChartAccess> = store.data.map { prefs ->
        // What was unlocked for testing means nothing in a build for the store.
        ChartAccess(unlocked = sale == Sale.Test && prefs[UNLOCKED] ?: false, freeDesign = prefs[FREE_DESIGN], sale = sale)
    }

    override suspend fun useFree(design: String) {
        store.edit { if (it[UNLOCKED] != true && it[FREE_DESIGN] == null) it[FREE_DESIGN] = design }
    }

    override suspend fun unlock() {
        if (sale == Sale.Test) store.edit { it[UNLOCKED] = true }
    }

    private companion object {
        val FREE_DESIGN = stringPreferencesKey("free_chart")
        val UNLOCKED = booleanPreferencesKey("test_charts_unlocked")
    }
}
