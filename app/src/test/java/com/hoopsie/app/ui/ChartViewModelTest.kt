package com.hoopsie.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hoopsie.app.FakeChartStore
import com.hoopsie.app.FakePatternRepository
import com.hoopsie.app.FakeProjectRepository
import com.hoopsie.app.domain.model.BLANK_PATTERN_ID
import com.hoopsie.app.domain.model.ChartAccess
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.ui.chart.ChartFiles
import com.hoopsie.app.ui.chart.ChartMessage
import com.hoopsie.app.ui.chart.ChartViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ChartViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val own = Project(7, StitchTask(BLANK_PATTERN_ID, StitchMode.Classic), listOf(Stitch(3, ThreadColor.Sky)), cloth = 0, updatedAt = 0)
    private val pdf = File(context.cacheDir, "chart.pdf")
    private var store = FakeChartStore()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the first chart is free, and stays with its design`() {
        val heart = open(patternId = "kalp")
        assertTrue(heart.uiState.value.canExport)
        assertFalse(heart.uiState.value.owned)

        heart.onSave(Uri.fromFile(pdf))

        assertEquals(ChartMessage.Saved, heart.uiState.value.message)
        assertTrue(heart.uiState.value.owned)
        assertFalse(open(projectId = own.id).uiState.value.canExport)
    }

    @Test
    fun `a failed save does not spend the free chart`() {
        val heart = open(patternId = "kalp")
        heart.onSave(Uri.fromFile(File("/no/such/folder/chart.pdf")))

        assertEquals(ChartMessage.Failed, heart.uiState.value.message)
        assertTrue(store.access.value.isFreeLeft)
    }

    @Test
    fun `a locked chart cannot be saved`() {
        store = FakeChartStore(ChartAccess(freeDesign = "another design"))
        val mine = open(projectId = own.id)
        mine.onSave(Uri.fromFile(pdf))

        assertEquals(ChartMessage.Failed, mine.uiState.value.message)
        assertFalse(pdf.exists())
    }

    @Test
    fun `unlocking opens every design`() {
        store = FakeChartStore(ChartAccess(freeDesign = "another design"))
        val mine = open(projectId = own.id)
        mine.onUnlock()

        assertTrue(mine.uiState.value.owned)
        assertTrue(open(patternId = "kalp").uiState.value.owned)
    }

    @Test
    fun `a project that is gone has no chart`() {
        val viewModel = ChartViewModel(SavedStateHandle(mapOf("projectId" to 99L)), FakeProjectRepository(), FakePatternRepository(), files(), store)
        assertTrue(viewModel.uiState.value.missing)
    }

    private fun files() = ChartFiles(context, Dispatchers.Unconfined)

    private fun open(projectId: Long = 0, patternId: String = BLANK_PATTERN_ID): ChartViewModel {
        val route = SavedStateHandle(mapOf("projectId" to projectId, "patternId" to patternId))
        val viewModel = ChartViewModel(route, FakeProjectRepository(listOf(own)), FakePatternRepository(), files(), store)
        runBlocking { viewModel.uiState.first { it.ready } }
        return viewModel
    }
}
