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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoopsie.app.R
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
    )
}

@Composable
fun ChartContent(state: ChartUiState, onBack: () -> Unit, onSave: () -> Unit, onShare: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(320.dp),
            modifier = Modifier.safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { Header(state, onBack, onSave, onShare) }
            itemsIndexed(state.pages) { index, page ->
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
}

@Composable
private fun Header(state: ChartUiState, onBack: () -> Unit, onSave: () -> Unit, onShare: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(HoopsieIcons.Back, contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.primary)
            }
            SectionTitle(stringResource(R.string.chart_title), Modifier.weight(1f), subtitle = stringResource(R.string.chart_sub))
        }
        FlowRow(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onSave, enabled = state.ready) { Text(stringResource(R.string.save_pdf)) }
            OutlinedButton(onClick = onShare, enabled = state.ready) { Text(stringResource(R.string.share)) }
            if (!state.ready && !state.missing) CircularProgressIndicator()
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
