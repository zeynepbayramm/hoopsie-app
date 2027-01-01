package com.hoopsie.app.ui.stitch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.toSize
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.ui.components.StitchPainter.cloth
import com.hoopsie.app.ui.components.StitchPainter.stitch
import com.hoopsie.app.ui.theme.Cloth
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

const val STITCH_CANVAS_TAG = "stitchCanvas"

/** What a zoomed-in player is looking at: the size of a square in pixels, and the spot in the middle, in squares. */
data class ClothFocus(val cell: Float, val x: Float, val y: Float)

/** Where the cloth is on the screen. [cell] is the size of one square in pixels. */
@Stable
class ClothViewport(private val columns: Int, private val rows: Int, private var restored: ClothFocus? = null) {
    var cell by mutableFloatStateOf(0f)
        private set
    var origin by mutableStateOf(Offset.Zero)
        private set
    private var view = Size.Zero

    private val fitCell get() = min(view.width / (columns + 2), view.height / (rows + 2))
    private val maxCell get() = max(fitCell, view.minDimension / MIN_VISIBLE_SQUARES)

    fun resize(size: Size) {
        if (size == view) return
        val kept = focus
        view = size
        restored = null
        fit()
        if (kept != null) show(kept)
    }

    /** Null while the whole cloth is in view: then it is simply fitted again after a rotation. */
    val focus: ClothFocus?
        get() = when {
            view == Size.Zero -> restored
            cell <= fitCell * 1.01f -> null
            else -> ClothFocus(cell, (view.width / 2 - origin.x) / cell, (view.height / 2 - origin.y) / cell)
        }

    private fun show(focus: ClothFocus) {
        cell = focus.cell.coerceIn(fitCell, maxCell)
        origin = Offset(view.width / 2 - focus.x * cell, view.height / 2 - focus.y * cell)
    }

    fun fit() {
        cell = fitCell
        origin = Offset((view.width - columns * cell) / 2, (view.height - rows * cell) / 2)
    }

    fun transform(centroid: Offset, pan: Offset, zoom: Float) {
        val next = (cell * zoom).coerceIn(fitCell, maxCell)
        val moved = centroid - (centroid - origin) * (next / cell) + pan
        cell = next
        // The middle of the screen always stays on the cloth, so it can't get lost.
        origin = Offset(
            moved.x.coerceIn(view.width / 2 - columns * cell, view.width / 2),
            moved.y.coerceIn(view.height / 2 - rows * cell, view.height / 2),
        )
    }

    fun squareAt(position: Offset): GridPoint {
        val local = (position - origin) / cell
        return GridPoint(floor(local.x).toInt(), floor(local.y).toInt())
    }

    private companion object {
        const val MIN_VISIBLE_SQUARES = 8f
    }
}

/** Keeps the zoom and the place on the cloth when the screen is turned. */
@Composable
fun rememberClothViewport(pattern: Pattern): ClothViewport {
    val saver = Saver<ClothViewport, List<Float>>(
        save = { viewport -> viewport.focus?.let { listOf(it.cell, it.x, it.y) }.orEmpty() },
        restore = { saved ->
            ClothViewport(pattern.width, pattern.height, if (saved.size == 3) ClothFocus(saved[0], saved[1], saved[2]) else null)
        },
    )
    return rememberSaveable(pattern.id, saver = saver) { ClothViewport(pattern.width, pattern.height) }
}

/** One finger stitches, two fingers move and zoom the cloth. */
@Composable
fun StitchCanvas(
    state: StitchUiState.Ready,
    viewport: ClothViewport,
    onStitch: (List<GridPoint>) -> Unit,
    onStrokeEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnStitch by rememberUpdatedState(onStitch)
    val currentOnStrokeEnd by rememberUpdatedState(onStrokeEnd)
    Canvas(
        modifier
            .testTag(STITCH_CANVAS_TAG)
            .clipToBounds()
            .onSizeChanged { viewport.resize(it.toSize()) }
            .pointerInput(viewport) { stitchGestures(viewport, { currentOnStitch(it) }, { currentOnStrokeEnd() }) },
    ) {
        if (viewport.cell > 0f) drawBoard(state, viewport)
    }
}

private suspend fun PointerInputScope.stitchGestures(
    viewport: ClothViewport,
    onStitch: (List<GridPoint>) -> Unit,
    onStrokeEnd: () -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    down.consume()
    var last = down.position
    var stitching = false
    var moving = false
    try {
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size >= 2) {
                // Once a second finger has joined, the rest of the gesture only moves the cloth.
                moving = true
                viewport.transform(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
            } else if (!moving) {
                val position = (pressed.firstOrNull() ?: event.changes.first()).position
                val isUp = pressed.isEmpty()
                // Wait for a real movement or the end of a tap, in case a second finger is about to follow.
                if (stitching || isUp || (position - down.position).getDistance() > viewConfiguration.touchSlop / 2) {
                    onStitch(viewport.squaresBetween(last, position))
                    stitching = true
                    last = position
                }
            }
            event.changes.forEach { if (it.positionChanged()) it.consume() }
            if (pressed.isEmpty()) break
        }
    } finally {
        // Also when the gesture is cut off, for example by turning the screen, so no stitch is left unsaved.
        if (stitching) onStrokeEnd()
    }
}

/** A fast finger skips squares between two events, so the line in between is filled in. */
private fun ClothViewport.squaresBetween(from: Offset, to: Offset): List<GridPoint> {
    val steps = ceil((to - from).getDistance() / (cell / 2)).toInt().coerceAtLeast(1)
    return (0..steps).map { squareAt(from + (to - from) * (it / steps.toFloat())) }.distinct()
}

private fun DrawScope.drawBoard(state: StitchUiState.Ready, viewport: ClothViewport) {
    val board = state.board
    val pattern = board.pattern
    val cell = viewport.cell
    val origin = viewport.origin
    val cloth = Cloth[state.cloth]
    val guide = if (cloth.isDark) Color(0x99FDF5EC) else Color(0x809B1230)

    cloth(cloth, origin, cell)
    if (board.isFree) drawRect(guide, origin, Size(pattern.width * cell, pattern.height * cell), style = dashed(cell))
    if (state.mirror || (board.mode == StitchMode.OtherHalf && !board.isComplete)) {
        val x = origin.x + pattern.width * cell / 2
        drawLine(guide, Offset(x, origin.y - cell), Offset(x, origin.y + (pattern.height + 1) * cell), cell * 0.1f, pathEffect = dash(cell))
    }

    // Only the squares on the screen are drawn, which keeps zoomed-in work smooth.
    val columns = visible(-origin.x, size.width, cell, pattern.width)
    val rows = visible(-origin.y, size.height, cell, pattern.height)
    for (row in rows) for (column in columns) {
        val index = row * pattern.width + column
        val x = origin.x + column * cell
        val y = origin.y + row * cell
        val done = board.placed[index]
        if (done != null) stitch(done, x, y, cell) else drawTodo(state, index, x, y, cell)
    }
}

private fun DrawScope.drawTodo(state: StitchUiState.Ready, index: Int, x: Float, y: Float, cell: Float) {
    val board = state.board
    val thread = board.pattern.cells[index] ?: return
    val selected = thread == state.thread
    when (board.mode) {
        StitchMode.OopsHunt -> return stitch(board.mistakes[index] ?: thread, x, y, cell)
        StitchMode.OtherHalf -> return
        StitchMode.Secret -> if (!selected) return
        StitchMode.Classic -> Unit
    }
    val color = Color(thread.argb)
    drawRect(color.copy(alpha = if (selected) 0.55f else 0.24f), Offset(x + 1, y + 1), Size(cell - 1, cell - 1))
    if (selected) {
        val mark = if (color.luminance() > 0.45f) Color(0x9954212B) else Color(0xCCFFF6F1)
        val near = cell * 0.34f
        val far = cell * 0.66f
        drawLine(mark, Offset(x + near, y + near), Offset(x + far, y + far), cell * 0.05f)
        drawLine(mark, Offset(x + far, y + near), Offset(x + near, y + far), cell * 0.05f)
    }
}

private fun visible(start: Float, length: Float, cell: Float, count: Int): IntRange =
    max(0, floor(start / cell).toInt() - 1)..min(count - 1, ceil((start + length) / cell).toInt())

private fun dash(cell: Float) = PathEffect.dashPathEffect(floatArrayOf(cell * 0.6f, cell * 0.4f))

private fun dashed(cell: Float) = Stroke(width = cell * 0.08f, pathEffect = dash(cell))
