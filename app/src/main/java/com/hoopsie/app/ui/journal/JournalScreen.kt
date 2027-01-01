package com.hoopsie.app.ui.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoopsie.app.R
import com.hoopsie.app.ui.components.ProjectImage
import com.hoopsie.app.ui.components.SectionTitle
import com.hoopsie.app.ui.components.gingham
import com.hoopsie.app.ui.components.localName
import com.hoopsie.app.ui.theme.HoopsieColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun JournalScreen(onOpen: (Long) -> Unit, onChart: (Long) -> Unit, viewModel: JournalViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    JournalContent(state, onOpen, onChart, viewModel::onNote)
}

@Composable
fun JournalContent(state: JournalUiState, onOpen: (Long) -> Unit, onChart: (Long) -> Unit, onNote: (Long, String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(220.dp),
        modifier = Modifier.fillMaxSize().gingham(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(shape = MaterialTheme.shapes.medium) {
                SectionTitle(
                    stringResource(R.string.journal_title),
                    Modifier.fillMaxWidth().padding(16.dp),
                    subtitle = if (state.entries.isEmpty() && !state.loading) stringResource(R.string.journal_empty) else null,
                )
            }
        }
        items(state.entries, key = { it.project.id }) { Polaroid(it, onOpen, onChart, onNote) }
    }
}

@Composable
private fun Polaroid(entry: JournalEntry, onOpen: (Long) -> Unit, onChart: (Long) -> Unit, onNote: (Long, String) -> Unit) {
    val project = entry.project
    // The field keeps its own text, so typing never waits for the database.
    var note by rememberSaveable(project.id) { mutableStateOf(project.note) }
    Box(contentAlignment = Alignment.TopCenter) {
        Surface(shadowElevation = 4.dp, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProjectImage(
                    project,
                    entry.pattern,
                    Modifier.fillMaxWidth().aspectRatio(1f).clickable { onOpen(project.id) },
                    description = entry.pattern.localName(),
                )
                Text(
                    entry.pattern.localName(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                project.finishedAt?.let { Text(formatDate(it), style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it.take(JournalViewModel.MAX_NOTE)
                        onNote(project.id, note)
                    },
                    placeholder = { Text(stringResource(R.string.journal_note), style = MaterialTheme.typography.bodySmall) },
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
                )
                OutlinedButton(onClick = { onChart(project.id) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.real_fabric)) }
            }
        }
        // A strip of washi tape.
        Box(Modifier.offset(y = (-10).dp).rotate(-3f).size(84.dp, 22.dp).background(HoopsieColors.Powder.copy(alpha = 0.85f)))
    }
}

private fun formatDate(millis: Long): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
