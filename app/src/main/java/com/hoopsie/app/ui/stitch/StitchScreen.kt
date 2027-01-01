package com.hoopsie.app.ui.stitch

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoopsie.app.R
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.ui.components.ConfirmDialog
import com.hoopsie.app.ui.components.HoopsieIcons
import com.hoopsie.app.ui.components.ThreadProgress
import com.hoopsie.app.ui.components.label
import com.hoopsie.app.ui.components.taskName
import com.hoopsie.app.ui.components.wordWidth

/** Everything the stitching screen can ask for, so the content can be previewed and tested without a ViewModel. */
class StitchActions(
    val onStitch: (List<GridPoint>) -> Unit = {},
    val onStrokeEnd: () -> Unit = {},
    val onThread: (ThreadColor) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onClear: () -> Unit = {},
    val onNeedle: () -> Unit = {},
    val onMirror: () -> Unit = {},
    val onUnpick: () -> Unit = {},
    val onCloth: (Int) -> Unit = {},
    val onFinish: () -> Unit = {},
    val onRewardSeen: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onJournal: () -> Unit = {},
    val onChart: () -> Unit = {},
)

@Composable
fun StitchScreen(onBack: () -> Unit, onJournal: () -> Unit, onChart: (Long) -> Unit, viewModel: StitchViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        StitchActions(
            onStitch = viewModel::onStitch,
            onStrokeEnd = viewModel::onStrokeEnd,
            onThread = viewModel::onThread,
            onUndo = viewModel::onUndo,
            onClear = viewModel::onClear,
            onNeedle = viewModel::onNeedle,
            onMirror = viewModel::onMirror,
            onUnpick = viewModel::onUnpick,
            onCloth = viewModel::onCloth,
            onFinish = viewModel::onFinishOwnDesign,
            onRewardSeen = viewModel::onRewardSeen,
            onBack = onBack,
            onJournal = onJournal,
            onChart = { viewModel.onChart(onChart) },
        )
    }
    when (val current = state) {
        StitchUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is StitchUiState.Ready -> StitchContent(current, actions)
    }
}

@Composable
fun StitchContent(state: StitchUiState.Ready, actions: StitchActions) {
    val viewport = rememberClothViewport(state.pattern)
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    val cloth: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier) {
            StitchCanvas(state, viewport, actions.onStitch, actions.onStrokeEnd, Modifier.fillMaxSize())
            if (state.board.ownStitches == 0) Hint(state.board.mode, state.board.isFree, Modifier.align(Alignment.TopCenter))
        }
    }
    val tools: @Composable (Boolean) -> Unit = { beside ->
        if (!state.isFinished) {
            if (state.board.mode != StitchMode.OopsHunt) ThreadBox(state, actions.onThread, rows = if (beside) 2 else 1)
            ToolBar(state, actions, onClear = { confirmClear = true }, onFit = viewport::fit)
        } else {
            Button(onClick = actions.onChart, modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                Text(stringResource(R.string.real_fabric))
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        if (maxHeight < 480.dp && maxWidth > maxHeight) {
            // A phone on its side: everything moves next to the cloth, which then gets the full height.
            Row(Modifier.fillMaxSize().safeDrawingPadding()) {
                cloth(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.width(296.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    TopBar(state, actions, stacked = true)
                    tools(true)
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(state, actions)
                cloth(Modifier.weight(1f).fillMaxWidth())
                tools(false)
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.clear_question),
            text = stringResource(R.string.clear_text, state.board.ownStitches),
            confirm = stringResource(R.string.clear_all),
            onConfirm = {
                confirmClear = false
                actions.onClear()
            },
            onDismiss = { confirmClear = false },
        )
    }
    state.reward?.let { reward ->
        val cloth = if (reward.newCloth != null) " " + stringResource(R.string.finished_cloth) else ""
        ConfirmDialog(
            title = stringResource(R.string.finished_title, state.title()),
            text = stringResource(R.string.finished_text, reward.buttons) + cloth,
            confirm = stringResource(R.string.see_journal),
            onConfirm = {
                actions.onRewardSeen()
                actions.onJournal()
            },
            dismiss = stringResource(R.string.stay),
            onDismiss = actions.onRewardSeen,
            extra = {
                OutlinedButton(
                    onClick = {
                        actions.onRewardSeen()
                        actions.onChart()
                    },
                ) { Text(stringResource(R.string.real_fabric)) }
            },
        )
    }
}

@Composable
private fun StitchUiState.Ready.title() = taskName(pattern, board.mode, hideName)

@Composable
private fun TopBar(state: StitchUiState.Ready, actions: StitchActions, stacked: Boolean = false) {
    val status: @Composable () -> Unit = {
        Text(
            when {
                state.board.isFree -> stringResource(R.string.stitch_count, state.board.ownStitches)
                state.board.mode == StitchMode.OopsHunt -> stringResource(R.string.oops_left, state.board.left)
                else -> stringResource(R.string.percent_done, (state.board.progress * 100).toInt())
            },
            style = MaterialTheme.typography.bodySmall,
        )
    }
    val ownDesignActions: @Composable () -> Unit = {
        if (state.board.isFree && !state.isFinished) {
            IconButton(onClick = actions.onChart, enabled = state.board.ownStitches > 0) {
                Icon(HoopsieIcons.Chart, contentDescription = stringResource(R.string.real_fabric))
            }
            TextButton(onClick = actions.onFinish, enabled = state.board.ownStitches > 0) { Text(stringResource(R.string.finish)) }
        }
    }
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = actions.onBack) { Icon(HoopsieIcons.Back, contentDescription = stringResource(R.string.back)) }
        Column(Modifier.weight(1f)) {
            Text(
                state.title(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!state.board.isFree) ThreadProgress(state.board.progress, Modifier.widthIn(max = 320.dp))
            if (stacked != state.board.isFree) status()
        }
        if (!stacked && !state.board.isFree) status()
        if (!stacked) ownDesignActions()
    }
    // Beside the cloth there is no width for a name and two buttons in one row.
    if (stacked && state.board.isFree) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { status() }
            ownDesignActions()
        }
    }
}

@Composable
private fun Hint(mode: StitchMode, isFree: Boolean, modifier: Modifier) {
    val text = when {
        isFree -> R.string.hint_blank
        mode == StitchMode.Secret -> R.string.hint_secret
        mode == StitchMode.OtherHalf -> R.string.hint_other_half
        mode == StitchMode.OopsHunt -> R.string.hint_oops
        else -> R.string.hint_classic
    }
    Surface(modifier.padding(12.dp), shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primary) {
        Text(stringResource(text), Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ThreadBox(state: StitchUiState.Ready, onThread: (ThreadColor) -> Unit, rows: Int) {
    // A chip is two lines of text with some air, so the box grows along with the font size.
    val chipHeight = with(LocalDensity.current) { 14.sp.toDp() * 1.5f + 11.sp.toDp() * 1.3f } + 18.dp
    LazyHorizontalStaggeredGrid(
        rows = StaggeredGridCells.Fixed(rows),
        modifier = Modifier.fillMaxWidth().height(chipHeight * rows + 8.dp * (rows + 1)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalItemSpacing = 8.dp,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.threads, key = { it.thread }) { choice ->
            ThreadChip(choice, selected = choice.thread == state.thread && !state.unpicking, onClick = { onThread(choice.thread) })
        }
    }
}

@Composable
private fun ThreadChip(choice: ThreadChoice, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (selected) scheme.primaryContainer else scheme.surfaceContainer)
            .border(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .alpha(if (choice.left == 0) 0.5f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(Color(choice.thread.argb)).border(1.dp, scheme.onSurface.copy(alpha = 0.25f), CircleShape))
        Column {
            Text(stringResource(choice.thread.label()), style = MaterialTheme.typography.labelLarge)
            choice.left?.let {
                Text(
                    if (it == 0) stringResource(R.string.done) else stringResource(R.string.threads_left, it),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

private class ToolItem(
    val icon: ImageVector,
    @param:StringRes val label: Int,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val selected: Boolean = false,
)

private fun StitchUiState.Ready.tools(actions: StitchActions, onClear: () -> Unit, onFit: () -> Unit): List<ToolItem> = buildList {
    add(ToolItem(HoopsieIcons.Undo, R.string.undo, actions.onUndo, enabled = canUndo))
    if (board.mode != StitchMode.OopsHunt) {
        val label = when (needle) {
            Needle.Fine -> R.string.needle_fine
            Needle.Medium -> R.string.needle_medium
            Needle.Thick -> R.string.needle_thick
        }
        add(ToolItem(HoopsieIcons.Needle, label, actions.onNeedle))
    }
    if (board.isFree) {
        add(ToolItem(HoopsieIcons.Unpick, R.string.unpick, actions.onUnpick, selected = unpicking))
        add(ToolItem(HoopsieIcons.Mirror, R.string.mirror, actions.onMirror, selected = mirror))
    }
    add(ToolItem(HoopsieIcons.Cloth, R.string.cloth, { actions.onCloth(cloths.after(cloth)) }))
    add(ToolItem(HoopsieIcons.Fit, R.string.fit, onFit))
    add(ToolItem(HoopsieIcons.Trash, R.string.clear_all, onClear, enabled = board.ownStitches > 0))
}

/** Every tool is always on the screen: they share the width, and take a second row when the text is large. */
@Composable
private fun ToolBar(state: StitchUiState.Ready, actions: StitchActions, onClear: () -> Unit, onFit: () -> Unit) {
    val items = state.tools(actions, onClear, onFit)
    BoxWithConstraints(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        // The longest word on a tool has seven letters.
        val smallest = with(LocalDensity.current) { wordWidth(7, 11.sp) }.coerceAtLeast(48.dp) + 4.dp
        val fitting = (maxWidth / smallest).toInt().coerceIn(1, items.size)
        val rowCount = (items.size + fitting - 1) / fitting
        val perRow = (items.size + rowCount - 1) / rowCount
        Column(Modifier.widthIn(max = 88.dp * perRow)) {
            items.chunked(perRow).forEach { row ->
                Row {
                    row.forEach { Tool(it, Modifier.weight(1f)) }
                    repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun List<Int>.after(value: Int): Int = this[(indexOf(value) + 1) % size]

@Composable
private fun Tool(item: ToolItem, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(if (item.selected) scheme.primaryContainer else Color.Transparent)
            .clickable(enabled = item.enabled, role = Role.Button, onClick = item.onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .alpha(if (item.enabled) 1f else 0.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(item.icon, contentDescription = null, tint = scheme.primary)
        Text(stringResource(item.label), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
    }
}
