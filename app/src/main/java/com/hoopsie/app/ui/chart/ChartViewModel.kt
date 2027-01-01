package com.hoopsie.app.ui.chart

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.ui.navigation.ChartRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
) {
    val ready: Boolean get() = pages.isNotEmpty()
}

@HiltViewModel
class ChartViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val projects: ProjectRepository,
    private val patterns: PatternRepository,
    private val files: ChartFiles,
) : ViewModel() {
    private val state = MutableStateFlow(ChartUiState())
    val uiState: StateFlow<ChartUiState> = state.asStateFlow()

    /** Awaited by [onSave]: Android may have closed the app while the player was choosing a folder. */
    private val sheets = CompletableDeferred<ChartSheets?>()

    init {
        viewModelScope.launch {
            val project = projects.get(savedState.toRoute<ChartRoute>().projectId)
            val pattern = project?.let { patterns.catalog().patternFor(it.task) }
            val made = if (pattern == null) null else files.sheets(project, pattern)
            sheets.complete(made)
            if (pattern == null || made == null) {
                state.update { it.copy(missing = true) }
            } else {
                val pages = withContext(Dispatchers.Default) { made.preview().map { it.asImageBitmap() } }
                state.update { it.copy(fileName = ChartFiles.fileName(files.title(pattern)), pages = pages) }
            }
        }
    }

    fun onSave(to: Uri) {
        viewModelScope.launch {
            val saved = sheets.await()?.let { files.save(it, to) } ?: false
            state.update { it.copy(message = if (saved) ChartMessage.Saved else ChartMessage.Failed) }
        }
    }

    fun onShare(send: (Uri) -> Unit) {
        viewModelScope.launch {
            val uri = sheets.await()?.let { files.shareable(it, state.value.fileName) }
            state.update { it.copy(message = if (uri == null) ChartMessage.Failed else null) }
            if (uri != null) send(uri)
        }
    }
}
