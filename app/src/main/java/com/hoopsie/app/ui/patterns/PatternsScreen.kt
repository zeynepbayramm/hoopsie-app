package com.hoopsie.app.ui.patterns

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoopsie.app.R
import com.hoopsie.app.ui.components.DraftDialog
import com.hoopsie.app.ui.components.HoopsieIcons
import com.hoopsie.app.ui.components.LockedLevelDialog
import com.hoopsie.app.ui.components.PatternImage
import com.hoopsie.app.ui.components.SecretImage
import com.hoopsie.app.ui.components.SectionTitle
import com.hoopsie.app.ui.components.currentLanguage
import com.hoopsie.app.ui.components.taskName
import com.hoopsie.app.ui.components.wordWidth
import com.hoopsie.app.ui.navigation.StitchRoute

@Composable
fun PatternsScreen(onStitch: (StitchRoute) -> Unit, onChart: (String) -> Unit, viewModel: PatternsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PatternsContent(state, onStitch, onChart, viewModel::buy, viewModel::onFilter, viewModel::onFavourite)
}

@Composable
fun PatternsContent(
    state: PatternsUiState,
    onStitch: (StitchRoute) -> Unit,
    onChart: (String) -> Unit,
    onBuy: (PatternItem) -> Unit,
    onFilter: (PatternFilter) -> Unit,
    onFavourite: (String) -> Unit,
) {
    // Ids rather than items, so an open question survives turning the screen.
    var locked by rememberSaveable { mutableStateOf<String?>(null) }
    var drafted by rememberSaveable { mutableStateOf<String?>(null) }
    // The longest word in a name has eleven letters.
    val smallestCard = with(LocalDensity.current) { wordWidth(11, 14.sp) } + 24.dp

    Column(Modifier.fillMaxSize()) {
        SectionTitle(
            stringResource(R.string.tab_patterns),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            subtitle = stringResource(R.string.patterns_sub),
        )
        Filters(state, onFilter)
        if (state.patterns.isEmpty() && !state.loading) {
            Text(stringResource(R.string.no_saved), Modifier.padding(16.dp))
        }
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(max(156.dp, smallestCard)),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp,
        ) {
            items(state.patterns, key = { it.pattern.id }) { item ->
                PatternCard(
                    item = item,
                    onClick = {
                        when {
                            !item.isOpen -> locked = item.pattern.id
                            item.draftId != 0L -> drafted = item.pattern.id
                            else -> onStitch(StitchRoute.of(item.task))
                        }
                    },
                    onChart = { onChart(item.pattern.id) },
                    onFavourite = { onFavourite(item.pattern.id) },
                )
            }
        }
    }

    state.patterns.find { it.pattern.id == locked }?.let { item ->
        LockedLevelDialog(item.levelNumber, item.price, state.buttons, onBuy = { onBuy(item) }, onDismiss = { locked = null })
    }
    state.patterns.find { it.pattern.id == drafted }?.let { item ->
        DraftDialog(
            name = taskName(item.pattern, item.task.mode),
            onContinue = { onStitch(StitchRoute.of(item.task, item.draftId)) },
            onNew = { onStitch(StitchRoute.of(item.task)) },
            onDismiss = { drafted = null },
        )
    }
}

@Composable
private fun Filters(state: PatternsUiState, onFilter: (PatternFilter) -> Unit) {
    val language = currentLanguage()
    val filters = listOf(
        PatternFilter.All to stringResource(R.string.filter_all),
        PatternFilter.Favourites to stringResource(R.string.filter_saved),
    ) + state.chapters.map { PatternFilter.InChapter(it.id) to it.name(language) }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(filters) { (filter, label) ->
            FilterChip(selected = filter == state.filter, onClick = { onFilter(filter) }, label = { Text(label) })
        }
    }
}

/** Cards follow the shape of the pattern, which gives the board its uneven, pinned look. */
@Composable
private fun PatternCard(item: PatternItem, onClick: () -> Unit, onChart: () -> Unit, onFavourite: () -> Unit) {
    val pattern = item.pattern
    val name = taskName(pattern, item.task.mode)
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Box {
            // A secret card is square, because the shape of the pattern would give it away.
            val ratio = if (item.isSecret) 1f else (pattern.width.toFloat() / pattern.height).coerceIn(0.7f, 1.4f)
            val picture = Modifier.fillMaxWidth().aspectRatio(ratio).alpha(if (item.isOpen) 1f else 0.45f)
            if (item.isSecret) SecretImage(pattern.cloth, picture) else PatternImage(pattern, picture)
            val round = Modifier.padding(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
            val badge = Modifier.align(Alignment.TopEnd).then(round)
            // The chart of a secret pattern would tell the secret.
            if (!item.isSecret) {
                IconButton(onClick = onChart, modifier = Modifier.align(Alignment.TopStart).then(round)) {
                    Icon(HoopsieIcons.Chart, contentDescription = stringResource(R.string.chart_for, name), tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (item.isOpen) {
                IconToggleButton(checked = item.isFavourite, onCheckedChange = { onFavourite() }, modifier = badge) {
                    Icon(
                        if (item.isFavourite) HoopsieIcons.HeartFilled else HoopsieIcons.Heart,
                        contentDescription = stringResource(R.string.save_pattern, name),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Icon(
                    HoopsieIcons.Lock,
                    contentDescription = stringResource(R.string.locked),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = badge.padding(8.dp),
                )
            }
        }
        Column(Modifier.padding(12.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(
                if (item.isOpen) stringResource(R.string.stitch_count, pattern.stitchCells.size) else stringResource(R.string.level_number, item.levelNumber),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
