package com.hoopsie.app.ui.chart

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.hoopsie.app.domain.ChartStore
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.BLANK_PATTERN_ID
import com.hoopsie.app.domain.model.ChartAccess
import com.hoopsie.app.ui.navigation.ChartRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ChartMessage { Saved, Failed }

data class ChartUiState(
    val fileName: String = "",
    val pages: List<ImageBitmap> = emptyList(),
    val message: ChartMessage? = null,
    /** The project is gone or empty, so there is nothing to show. */
    val missing: Boolean = false,
    /** Names the design in [access]. */
    val design: String = "",
    val access: ChartAccess = ChartAccess(),
    val patternCount: Int = 0,
) {
    val ready: Boolean get() = pages.isNotEmpty()
    val owned: Boolean get() = access.owns(design)
    val canExport: Boolean get() = access.canExport(design)
}

private class Chart(val design: String, val sheets: ChartSheets)

@HiltViewModel
class ChartViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val projects: ProjectRepository,
    private val patterns: PatternRepository,
    private val files: ChartFiles,
    private val store: ChartStore,
) : ViewModel() {
    private val state = MutableStateFlow(ChartUiState())
    val uiState: StateFlow<ChartUiState> = state.asStateFlow()

    /** Awaited by [onSave]: Android may have closed the app while the player was choosing a folder. */
    private val chart = CompletableDeferred<Chart?>()

    init {
        viewModelScope.launch { load(savedState.toRoute<ChartRoute>()) }
        viewModelScope.launch { store.access.collect { access -> state.update { it.copy(access = access) } } }
    }

    private suspend fun load(route: ChartRoute) {
        val catalog = patterns.catalog()
        val project = if (route.projectId != 0L) projects.get(route.projectId) else null
        val pattern = when {
            project != null -> catalog.patternFor(project.task)
            route.projectId == 0L && route.patternId != BLANK_PATTERN_ID -> catalog.pattern(route.patternId)
            else -> null
        }
        val sheets = pattern?.let { if (project != null) files.sheets(project, it) else files.sheets(it) }
        if (pattern == null || sheets == null) {
            chart.complete(null)
            state.update { it.copy(missing = true) }
            return
        }
        val design = project?.let(ChartAccess::designOf) ?: pattern.id
        chart.complete(Chart(design, sheets))
        val pages = withContext(Dispatchers.Default) { sheets.preview().map { it.asImageBitmap() } }
        // The access is read first, so the buttons never change under a finger.
        val access = store.access.first()
        state.update {
            it.copy(
                fileName = ChartFiles.fileName(files.title(pattern)),
                pages = pages,
                design = design,
                access = access,
                patternCount = catalog.patterns.size,
            )
        }
    }

    fun onSave(to: Uri) {
        viewModelScope.launch {
            val saved = export { if (files.save(it, to)) to else null } != null
            state.update { it.copy(message = if (saved) ChartMessage.Saved else ChartMessage.Failed) }
        }
    }

    fun onShare(send: (Uri) -> Unit) {
        viewModelScope.launch {
            val uri = export { files.shareable(it, state.value.fileName) }
            state.update { it.copy(message = if (uri == null) ChartMessage.Failed else null) }
            if (uri != null) send(uri)
        }
    }

    fun onUnlock() {
        viewModelScope.launch { store.unlock() }
    }

    /** The free chart is only spent once the file is really there. */
    private suspend fun export(write: suspend (ChartSheets) -> Uri?): Uri? {
        val ready = chart.await() ?: return null
        if (!store.access.first().canExport(ready.design)) return null
        return write(ready.sheets)?.also { store.useFree(ready.design) }
    }
}
