package com.hoopsie.app.ui.journey

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoopsie.app.R
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.ui.components.ConfirmDialog
import com.hoopsie.app.ui.components.DraftDialog
import com.hoopsie.app.ui.components.HoopsieIcons
import com.hoopsie.app.ui.components.LockedLevelDialog
import com.hoopsie.app.ui.components.PatternImage
import com.hoopsie.app.ui.components.SecretImage
import com.hoopsie.app.ui.components.SectionTitle
import com.hoopsie.app.ui.components.ThreadProgress
import com.hoopsie.app.ui.components.currentLanguage
import com.hoopsie.app.ui.components.label
import com.hoopsie.app.ui.components.taskName
import com.hoopsie.app.ui.components.wordWidth
import com.hoopsie.app.ui.navigation.StitchRoute
import com.hoopsie.app.ui.theme.Cloth

@Composable
fun JourneyScreen(onStitch: (StitchRoute) -> Unit, viewModel: JourneyViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    JourneyContent(state, onStitch, viewModel::buy, viewModel::setEverythingOpen)
}

@Composable
fun JourneyContent(
    state: JourneyUiState,
    onStitch: (StitchRoute) -> Unit,
    onBuy: (LevelItem) -> Unit,
    onEverythingOpen: (Boolean) -> Unit,
) {
    // Level numbers rather than levels, so an open question survives turning the screen.
    var locked by rememberSaveable { mutableIntStateOf(0) }
    var drafted by rememberSaveable { mutableIntStateOf(0) }
    val level = { number: Int -> state.chapters.firstNotNullOfOrNull { chapter -> chapter.levels.find { it.level.number == number } } }
    var askOpenAll by rememberSaveable { mutableStateOf(false) }
    val language = currentLanguage()

    LazyVerticalGrid(
        columns = LevelColumns,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Header(state, onToggleAll = { if (state.everythingOpen) onEverythingOpen(false) else askOpenAll = true })
        }
        state.chapters.forEach { item ->
            item(key = item.chapter.id, span = { GridItemSpan(maxLineSpan) }) { ChapterHeader(item, item.chapter.name(language)) }
            items(item.levels, key = { it.level.number }) { entry ->
                LevelBadge(entry) {
                    when {
                        entry.status == LevelStatus.Locked -> locked = entry.level.number
                        entry.draftId != 0L -> drafted = entry.level.number
                        else -> onStitch(StitchRoute.of(entry.level.task))
                    }
                }
            }
        }
    }

    level(locked)?.let { item ->
        LockedLevelDialog(item.level.number, item.price, state.buttons, onBuy = { onBuy(item) }, onDismiss = { locked = 0 })
    }
    level(drafted)?.let { item ->
        DraftDialog(
            name = taskName(item.pattern, item.level.task.mode),
            onContinue = { onStitch(StitchRoute.of(item.level.task, item.draftId)) },
            onNew = { onStitch(StitchRoute.of(item.level.task)) },
            onDismiss = { drafted = 0 },
        )
    }
    if (askOpenAll) {
        ConfirmDialog(
            title = stringResource(R.string.open_everything_question),
            text = stringResource(R.string.open_everything_text),
            confirm = stringResource(R.string.open_everything),
            onConfirm = {
                onEverythingOpen(true)
                askOpenAll = false
            },
            dismiss = stringResource(R.string.close),
            onDismiss = { askOpenAll = false },
        )
    }
}

/** Eight or four in a row, so a chapter fills whole rows. Fewer when the text is so large that names would break. */
private val LevelColumns = object : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        // The longest word in a name has eleven letters.
        val smallest = max(70.dp, wordWidth(11, 11.sp) + 8.dp).roundToPx()
        val count = listOf(8, 4, 3).firstOrNull { (availableSize - spacing * (it - 1)) / it >= smallest } ?: 2
        val cell = (availableSize - spacing * (count - 1)) / count
        return List(count) { cell }
    }
}

@Composable
private fun Header(state: JourneyUiState, onToggleAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.tab_journey), subtitle = stringResource(R.string.journey_sub))
        ThreadProgress(if (state.total == 0) 0f else state.done.toFloat() / state.total)
        Text(
            stringResource(R.string.levels_done, state.done, state.total) + ", " + stringResource(R.string.buttons_count, state.buttons),
            style = MaterialTheme.typography.bodyMedium,
        )
        FilterChip(
            selected = state.everythingOpen,
            onClick = onToggleAll,
            label = { Text(stringResource(if (state.everythingOpen) R.string.everything_open else R.string.open_everything)) },
        )
    }
}

@Composable
private fun ChapterHeader(item: ChapterItem, name: String) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surface).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.reward_cloth), style = MaterialTheme.typography.bodySmall)
        }
        val reward = Cloth[item.chapter.rewardCloth]
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(reward.check ?: reward.base)
                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
        )
        Text("${item.done} / ${item.levels.size}", style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun LevelBadge(item: LevelItem, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val isLocked = item.status == LevelStatus.Locked
    val hidden = item.level.task.mode == StitchMode.Secret && item.status != LevelStatus.Done
    Column(
        Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            // The running stitch that ties the levels together.
            .drawBehind {
                val y = 40.dp.toPx()
                drawLine(scheme.primary, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f)))
            }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            val ring = if (item.status == LevelStatus.Next) scheme.primary else scheme.outlineVariant
            val picture = Modifier.size(72.dp).border(4.dp, ring, CircleShape).padding(3.dp).clip(CircleShape).background(scheme.surface)
                .alpha(if (isLocked) 0.45f else 1f)
            if (hidden) SecretImage(item.pattern.cloth, picture) else PatternImage(item.pattern, picture, margin = 5f)
            if (isLocked) Icon(HoopsieIcons.Lock, contentDescription = stringResource(R.string.locked), tint = scheme.primary)
            if (item.status == LevelStatus.Done) {
                Icon(
                    HoopsieIcons.Check,
                    contentDescription = stringResource(R.string.done),
                    tint = scheme.onPrimary,
                    modifier = Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape).background(scheme.primary).padding(3.dp),
                )
            }
        }
        Text("${item.level.number}", style = MaterialTheme.typography.titleSmall, color = scheme.primary)
        Text(
            taskName(item.pattern, item.level.task.mode, hidden),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val mode = item.level.task.mode
        if (mode != StitchMode.Classic && mode != StitchMode.Secret) {
            Text(stringResource(mode.label()!!), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}
