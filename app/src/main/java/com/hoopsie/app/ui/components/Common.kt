package com.hoopsie.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.hoopsie.app.R
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.ui.theme.HoopsieColors

@Composable
fun currentLanguage(): String = LocalConfiguration.current.locales[0].language

@Composable
fun Pattern.localName(): String = if (isBlank) stringResource(R.string.own_design) else name(currentLanguage())

@Composable
fun taskName(pattern: Pattern, mode: StitchMode, hidden: Boolean = mode == StitchMode.Secret): String =
    if (hidden) stringResource(R.string.mode_secret) else pattern.localName()

@StringRes
fun StitchMode.label(): Int? = when (this) {
    StitchMode.Classic -> null
    StitchMode.Secret -> R.string.mode_secret
    StitchMode.OtherHalf -> R.string.mode_other_half
    StitchMode.OopsHunt -> R.string.mode_oops
}

@StringRes
fun ThreadColor.label(): Int = when (this) {
    ThreadColor.Burgundy -> R.string.thread_burgundy
    ThreadColor.Rose -> R.string.thread_rose
    ThreadColor.Blush -> R.string.thread_blush
    ThreadColor.Cinnamon -> R.string.thread_cinnamon
    ThreadColor.Cream -> R.string.thread_cream
    ThreadColor.Sage -> R.string.thread_sage
    ThreadColor.Olive -> R.string.thread_olive
    ThreadColor.Honey -> R.string.thread_honey
    ThreadColor.Plum -> R.string.thread_plum
    ThreadColor.Lilac -> R.string.thread_lilac
    ThreadColor.Apricot -> R.string.thread_apricot
    ThreadColor.Sky -> R.string.thread_sky
}

/** The width of a word in DM Mono, where every letter takes 0.65 of the font size with a little room to spare. */
fun Density.wordWidth(letters: Int, fontSize: TextUnit): Dp = fontSize.toDp() * (0.65f * letters)

/** The pink gingham of the brand. */
fun Modifier.gingham(square: Float = 14f): Modifier = background(HoopsieColors.Cream).drawBehind {
    val side = square.dp.toPx()
    val tint = Color(0x47D4687F)
    var at = 0f
    while (at < size.width) {
        drawRect(tint, Offset(at, 0f), Size(side, size.height))
        at += 2 * side
    }
    at = 0f
    while (at < size.height) {
        drawRect(tint, Offset(0f, at), Size(size.width, side))
        at += 2 * side
    }
}

@Composable
fun ThreadProgress(progress: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.padding(bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** A question with one clear action and a way out. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismiss: String = stringResource(R.string.cancel),
    onDismissButton: () -> Unit = onDismiss,
    confirmEnabled: Boolean = true,
    extra: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text)
                extra()
            }
        },
        confirmButton = { Button(onClick = onConfirm, enabled = confirmEnabled) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismissButton) { Text(dismiss) } },
    )
}

/** Says how a locked level opens, and offers to open it right away. */
@Composable
fun LockedLevelDialog(number: Int, price: Int, buttons: Int, onBuy: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.level_locked, number),
        text = stringResource(R.string.level_price, price, buttons),
        confirm = stringResource(R.string.open_for, price),
        confirmEnabled = buttons >= price,
        onConfirm = {
            onBuy()
            onDismiss()
        },
        dismiss = stringResource(R.string.close),
        onDismiss = onDismiss,
    )
}

/** Asked when a pattern already has a draft. Starting a new one leaves the draft as it is. */
@Composable
fun DraftDialog(name: String, onContinue: () -> Unit, onNew: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.draft_question),
        text = stringResource(R.string.draft_text, name),
        confirm = stringResource(R.string.continue_),
        onConfirm = {
            onDismiss()
            onContinue()
        },
        dismiss = stringResource(R.string.start_new),
        onDismissButton = {
            onDismiss()
            onNew()
        },
        onDismiss = onDismiss,
    )
}
