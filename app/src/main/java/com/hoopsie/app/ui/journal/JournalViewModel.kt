package com.hoopsie.app.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.ui.WhileSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JournalUiState(val loading: Boolean = true, val entries: List<JournalEntry> = emptyList())

data class JournalEntry(val project: Project, val pattern: Pattern)

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val patterns: PatternRepository,
    private val projects: ProjectRepository,
) : ViewModel() {
    val uiState: StateFlow<JournalUiState> = projects.projects.map { all ->
        val catalog = patterns.catalog()
        JournalUiState(
            loading = false,
            entries = all.filter { it.isFinished }
                .sortedByDescending { it.finishedAt }
                .map { JournalEntry(it, catalog.patternFor(it.task)) },
        )
    }.stateIn(viewModelScope, WhileSubscribed, JournalUiState())

    fun onNote(id: Long, note: String) {
        viewModelScope.launch { projects.setNote(id, note.take(MAX_NOTE)) }
    }

    companion object {
        const val MAX_NOTE = 80
    }
}
