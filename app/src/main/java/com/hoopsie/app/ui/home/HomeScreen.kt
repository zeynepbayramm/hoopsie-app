package com.hoopsie.app.ui.home

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoopsie.app.R
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.ui.components.ConfirmDialog
import com.hoopsie.app.ui.components.HoopsieIcons
import com.hoopsie.app.ui.components.PatternImage
import com.hoopsie.app.ui.components.ProjectImage
import com.hoopsie.app.ui.components.SecretImage
import com.hoopsie.app.ui.components.SectionTitle
import com.hoopsie.app.ui.components.ThreadProgress
import com.hoopsie.app.ui.components.gingham
import com.hoopsie.app.ui.components.label
import com.hoopsie.app.ui.components.taskName
import com.hoopsie.app.ui.navigation.StitchRoute

@Composable
fun HomeScreen(
    onStitch: (StitchRoute) -> Unit,
    onJourney: () -> Unit,
    onPatterns: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(state, onStitch, onJourney, onPatterns, viewModel::deleteDraft)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    onStitch: (StitchRoute) -> Unit,
    onJourney: () -> Unit,
    onPatterns: () -> Unit,
    onDeleteDraft: (Long) -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableLongStateOf(0) }
    val openDraft: (DraftItem) -> Unit = { onStitch(StitchRoute.of(it.project.task, it.project.id)) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (state.loading) return@Column
        Hero(state, onContinue = openDraft, onNew = { choosing = true })
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            if (state.drafts.isNotEmpty()) {
                Drafts(state.drafts, onOpen = openDraft, onNew = { choosing = true }, onDelete = { deleting = it.project.id })
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                maxItemsInEachRow = 2,
            ) {
                val card = Modifier.weight(1f).widthIn(min = 300.dp)
                state.daily?.let { DailyCard(it, card) { onStitch(it.route) } }
                JourneyCard(state.journey, card, onJourney)
            }
        }
    }

    if (choosing) {
        ConfirmDialog(
            title = stringResource(R.string.new_project),
            text = stringResource(R.string.new_project_question),
            confirm = stringResource(R.string.blank_cloth),
            onConfirm = {
                choosing = false
                onStitch(StitchRoute())
            },
            dismiss = stringResource(R.string.pick_pattern),
            onDismissButton = {
                choosing = false
                onPatterns()
            },
            onDismiss = { choosing = false },
        )
    }
    state.drafts.find { it.project.id == deleting }?.let { draft ->
        ConfirmDialog(
            title = stringResource(R.string.delete_draft_question),
            text = stringResource(R.string.delete_draft_text, draft.name()),
            confirm = stringResource(R.string.delete_draft),
            onConfirm = {
                onDeleteDraft(draft.project.id)
                deleting = 0
            },
            onDismiss = { deleting = 0 },
        )
    }
}

@Composable
private fun DraftItem.name() = taskName(pattern, project.task.mode)

@Composable
private fun DraftItem.summary() =
    if (pattern.isBlank) stringResource(R.string.stitch_count, project.ownStitches) else stringResource(R.string.percent_done, percent)

private val DraftItem.percent get() = (progress * 100).toInt().coerceAtLeast(1)

/** The gingham top of the page: the name, and the latest work in the hoop. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Hero(state: HomeUiState, onContinue: (DraftItem) -> Unit, onNew: () -> Unit) {
    val draft = state.drafts.firstOrNull()
    FlowRow(
        modifier = Modifier.fillMaxWidth().gingham().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.widthIn(max = 380.dp).clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painterResource(R.drawable.hoopsie_wordmark),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.width(220.dp),
                contentScale = ContentScale.FillWidth,
            )
            Text(
                when {
                    draft == null -> stringResource(R.string.empty_hoop)
                    draft.pattern.isBlank -> stringResource(R.string.waiting_own, draft.project.ownStitches)
                    else -> stringResource(R.string.waiting_pattern, draft.name(), draft.percent)
                },
            )
            if (draft != null && !draft.pattern.isBlank) ThreadProgress(draft.progress)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (draft != null) {
                    Button(onClick = { onContinue(draft) }) { Text(stringResource(R.string.continue_)) }
                    OutlinedButton(onClick = onNew) { Text(stringResource(R.string.new_project)) }
                } else {
                    Button(onClick = onNew) { Text(stringResource(R.string.new_project)) }
                }
            }
        }
        val hoop = Modifier.size(240.dp).border(10.dp, Color(0xFFD9A866), CircleShape).padding(8.dp).clip(CircleShape)
        if (draft != null) {
            ProjectImage(draft.project, draft.pattern, hoop.clickable { onContinue(draft) }, stringResource(R.string.continue_))
        } else {
            state.hoopPattern?.let { PatternImage(it, hoop, margin = 10f) }
        }
    }
}

@Composable
private fun Drafts(drafts: List<DraftItem>, onOpen: (DraftItem) -> Unit, onNew: () -> Unit, onDelete: (DraftItem) -> Unit) {
    Column {
        SectionTitle(stringResource(R.string.drafts), subtitle = stringResource(R.string.drafts_sub))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                Column(
                    Modifier
                        .size(width = 132.dp, height = 232.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                        .clickable(onClick = onNew),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(HoopsieIcons.Plus, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.new_project), style = MaterialTheme.typography.titleSmall)
                }
            }
            items(drafts, key = { it.project.id }) { DraftCard(it, onOpen = { onOpen(it) }, onDelete = { onDelete(it) }) }
        }
    }
}

@Composable
private fun DraftCard(draft: DraftItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(
        onClick = onOpen,
        modifier = Modifier.size(width = 176.dp, height = 232.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box {
            ProjectImage(draft.project, draft.pattern, Modifier.fillMaxWidth().height(136.dp))
            IconButton(
                onClick = onDelete,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
            ) {
                Icon(HoopsieIcons.Trash, contentDescription = stringResource(R.string.delete_draft), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(draft.name(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!draft.pattern.isBlank) ThreadProgress(draft.progress)
            Text(draft.summary(), style = MaterialTheme.typography.bodySmall)
            Text(
                DateUtils.getRelativeTimeSpanString(draft.project.updatedAt).toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DailyCard(daily: DailyItem, modifier: Modifier, onStart: () -> Unit) {
    PictureCard(
        modifier = modifier,
        picture = {
            if (daily.task.mode == StitchMode.Secret && !daily.done) {
                SecretImage(daily.pattern.cloth, it)
            } else {
                PatternImage(daily.pattern, it)
            }
        },
        title = stringResource(R.string.today),
    ) {
        val mode = daily.task.mode.label()?.takeIf { daily.task.mode != StitchMode.Secret }?.let { ", " + stringResource(it) }.orEmpty()
        Text(taskName(daily.pattern, daily.task.mode) + mode, style = MaterialTheme.typography.titleSmall)
        Text(stringResource(if (daily.done) R.string.today_done else R.string.today_bonus), style = MaterialTheme.typography.bodySmall)
        if (!daily.done) {
            Button(onClick = onStart) {
                Text(stringResource(if (daily.route.projectId != 0L) R.string.continue_ else R.string.start))
            }
        }
    }
}

@Composable
private fun JourneyCard(journey: JourneySummary, modifier: Modifier, onOpen: () -> Unit) {
    PictureCard(
        modifier = modifier,
        picture = { Image(painterResource(R.drawable.hoopsie_mark), contentDescription = null, modifier = it.padding(8.dp)) },
        title = journey.next?.let { stringResource(R.string.level_number, it.number) } ?: stringResource(R.string.tab_journey),
    ) {
        if (journey.next == null) Text(stringResource(R.string.journey_end), style = MaterialTheme.typography.titleSmall)
        ThreadProgress(if (journey.total == 0) 0f else journey.done.toFloat() / journey.total)
        Text(
            stringResource(R.string.levels_done, journey.done, journey.total) + ", " + stringResource(R.string.buttons_count, journey.buttons),
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedButton(onClick = onOpen) { Text(stringResource(R.string.tab_journey)) }
    }
}

@Composable
private fun PictureCard(
    title: String,
    picture: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            picture(Modifier.width(104.dp).aspectRatio(1f).clip(MaterialTheme.shapes.small))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                content()
            }
        }
    }
}
