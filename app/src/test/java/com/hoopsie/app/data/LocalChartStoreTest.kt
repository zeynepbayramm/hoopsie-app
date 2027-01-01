package com.hoopsie.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.hoopsie.app.data.store.LocalChartStore
import com.hoopsie.app.domain.model.ChartAccess
import com.hoopsie.app.domain.model.Sale
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalChartStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `only the first design is free`() = runTest {
        val store = LocalChartStore(data(), Sale.ComingSoon)
        store.useFree("heart")
        store.useFree("daisy")
        assertEquals(ChartAccess(freeDesign = "heart"), store.access.first())
    }

    @Test
    fun `without a shop nothing can be unlocked`() = runTest {
        val data = data()
        LocalChartStore(data, Sale.ComingSoon).unlock()
        assertFalse(LocalChartStore(data, Sale.Test).access.first().unlocked)
    }

    @Test
    fun `what a test build unlocked does not count in the store`() = runTest {
        val data = data()
        LocalChartStore(data, Sale.Test).unlock()
        assertTrue(LocalChartStore(data, Sale.Test).access.first().unlocked)
        assertFalse(LocalChartStore(data, Sale.ComingSoon).access.first().unlocked)
    }

    private fun data() = PreferenceDataStoreFactory.create { File(folder.root, "test.preferences_pb") }
}
