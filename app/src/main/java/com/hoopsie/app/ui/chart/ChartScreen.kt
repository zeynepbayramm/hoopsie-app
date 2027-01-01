package com.hoopsie.app.ui.chart

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoopsie.app.R
import com.hoopsie.app.domain.model.Sale
import com.hoopsie.app.ui.components.ConfirmDialog
import com.hoopsie.app.ui.components.HoopsieIcons
import com.hoopsie.app.ui.components.SectionTitle

private const val PDF = "application/pdf"

@Composable
fun ChartScreen(onBack: () -> Unit, viewModel: ChartViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Android's own file picker, so the app needs no storage permission.
    val picker = rememberLauncherForActivityResult(CreateDocument(PDF)) { uri -> if (uri != null) viewModel.onSave(uri) }
    LaunchedEffect(state.missing) { if (state.missing) onBack() }
    ChartContent(
        state = state,
        onBack = onBack,
        onSave = { picker.launch(state.fileName) },
        onShare = { viewModel.onShare(context::sharePdf) },
        onUnlock = viewModel::onUnlock,
    )
}

@Composable
fun ChartContent(state: ChartUiState, onBack: () -> Unit, onSave: () -> Unit, onShare: () -> Unit, onUnlock: () -> Unit) {
    var unlocking by rememberSaveable { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(320.dp),
            modifier = Modifier.safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { Header(state, onBack, onSave, onShare, onUnlock = { unlocking = true }) }
            itemsIndexed(state.pages) { index, page ->
                if (index > 0 && !state.owned) return@itemsIndexed HiddenPage()
                Surface(shadowElevation = 4.dp) {
                    Image(
                        page,
                        contentDescription = stringResource(R.string.chart_page, index + 1),
                        modifier = Modifier.fillMaxWidth().aspectRatio(page.width.toFloat() / page.height),
                    )
                }
            }
        }
    }
    if (unlocking && !state.access.unlocked) UnlockDialog(state.access.sale, state.patternCount, onUnlock, onDismiss = { unlocking = false })
}

/** Stands in for the grid until the chart belongs to the player. */
@Composable
private fun HiddenPage() {
    Surface(shadowElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(HoopsieIcons.Chart, contentDescription = null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.chart_grid_hidden), textAlign = TextAlign.Center)
        }
    }
}

/** What buying gives. There is no price here until the store can tell the real one. */
@Composable
private fun UnlockDialog(sale: Sale, patternCount: Int, onUnlock: () -> Unit, onDismiss: () -> Unit) {
    val isTest = sale == Sale.Test
    ConfirmDialog(
        title = stringResource(R.string.unlock_title),
        text = stringResource(R.string.unlock_text, patternCount),
        confirm = stringResource(if (isTest) R.string.unlock_test_button else R.string.unlock_soon_button),
        confirmEnabled = isTest,
        onConfirm = onUnlock,
        dismiss = stringResource(R.string.close),
        onDismiss = onDismiss,
        extra = {
            Text(stringResource(if (isTest) R.string.unlock_test else R.string.unlock_soon), style = MaterialTheme.typography.bodySmall)
        },
    )
}

@Composable
private fun Header(state: ChartUiState, onBack: () -> Unit, onSave: () -> Unit, onShare: () -> Unit, onUnlock: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(HoopsieIcons.Back, contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.primary)
            }
            SectionTitle(stringResource(R.string.chart_title), Modifier.weight(1f), subtitle = stringResource(R.string.chart_sub))
        }
        FlowRow(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            when {
                !state.ready -> if (!state.missing) CircularProgressIndicator()
                state.canExport -> {
                    Button(onClick = onSave) { Text(stringResource(R.string.save_pdf)) }
                    OutlinedButton(onClick = onShare) { Text(stringResource(R.string.share)) }
                }
                else -> Button(onClick = onUnlock) { Text(stringResource(R.string.unlock)) }
            }
        }
        if (state.ready) {
            Text(
                stringResource(
                    when {
                        state.owned -> R.string.chart_yours
                        state.canExport -> R.string.chart_free
                        else -> R.string.chart_used
                    },
                ),
                Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        state.message?.let {
            Text(
                stringResource(if (it == ChartMessage.Saved) R.string.pdf_saved else R.string.pdf_failed),
                Modifier.padding(start = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun Context.sharePdf(uri: Uri) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = PDF
        putExtra(Intent.EXTRA_STREAM, uri)
        // The clip carries the read permission to the app that is chosen.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        startActivity(Intent.createChooser(send, null))
    } catch (_: ActivityNotFoundException) {
        // No app on this device can take a file. Saving still works.
    }
}
