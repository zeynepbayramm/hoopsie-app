package com.hoopsie.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.ui.components.StitchPainter.cloth
import com.hoopsie.app.ui.components.StitchPainter.stitch
import com.hoopsie.app.ui.theme.Cloth
import kotlin.math.min

/** The part of the cloth to show, in squares. */
private data class Crop(val x: Int, val y: Int, val width: Int, val height: Int)

/** A finished pattern, or with [placed] the state of a project. Rendered once into a bitmap, so lists scroll smoothly. */
@Composable
fun PatternImage(
    pattern: Pattern,
    modifier: Modifier = Modifier,
    placed: Map<Int, ThreadColor>? = null,
    cloth: Int = pattern.cloth,
    showChart: Boolean = false,
    margin: Float = 2f,
    description: String? = null,
) {
    Box(
        modifier
            .semantics {
                if (description != null) {
                    contentDescription = description
                    role = Role.Image
                }
            }
            .drawWithCache {
                val image = StitchPainter.bitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)) {
                    project(pattern, placed, Cloth[cloth], showChart, margin)
                }
                onDrawBehind { drawImage(image) }
            },
    )
}

@Composable
fun ProjectImage(project: Project, pattern: Pattern, modifier: Modifier = Modifier, description: String? = null) {
    PatternImage(
        pattern = pattern,
        modifier = modifier,
        placed = project.stitches.associate { it.cell to it.thread },
        cloth = project.cloth,
        showChart = !project.isFinished && project.task.mode == StitchMode.Classic,
        description = description,
    )
}

/** The same picture as [ProjectImage], for use outside the screen. */
fun projectBitmap(project: Project, pattern: Pattern, side: Int): ImageBitmap = StitchPainter.bitmap(side) {
    project(pattern, project.stitches.associate { it.cell to it.thread }, Cloth[project.cloth], showChart = false, margin = 2f)
}

/** Cloth with a question mark, for a pattern that is still a surprise. */
@Composable
fun SecretImage(cloth: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.clipToBounds().drawWithCache { onDrawBehind { cloth(Cloth[cloth], Offset.Zero, size.minDimension / 24) } },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "?",
            style = MaterialTheme.typography.displaySmall,
            color = if (Cloth[cloth].isDark) Color(0xFFFDF5EC) else MaterialTheme.colorScheme.primary,
        )
    }
}

private fun DrawScope.project(pattern: Pattern, placed: Map<Int, ThreadColor>?, cloth: Cloth, showChart: Boolean, margin: Float) {
    val crop = if (pattern.isBlank) placed.orEmpty().keys.bounds(pattern.width) else Crop(0, 0, pattern.width, pattern.height)
    val cell = min(size.width / (crop.width + 2 * margin), size.height / (crop.height + 2 * margin))
    val origin = Offset(
        (size.width - crop.width * cell) / 2 - crop.x * cell,
        (size.height - crop.height * cell) / 2 - crop.y * cell,
    )
    cloth(cloth, origin, cell)
    for (index in pattern.cells.indices) {
        val thread = if (placed == null) pattern.cells[index] else placed[index]
        val x = origin.x + index % pattern.width * cell
        val y = origin.y + index / pattern.width * cell
        if (thread != null) {
            stitch(thread, x, y, cell)
        } else if (showChart) {
            pattern.cells[index]?.let { drawRect(Color(it.argb).copy(alpha = 0.3f), Offset(x, y), Size(cell * 0.94f, cell * 0.94f)) }
        }
    }
}

/** Own designs are small on a big cloth, so the picture zooms in on them. */
private fun Set<Int>.bounds(width: Int): Crop {
    if (isEmpty()) return Crop(0, 0, 12, 12)
    val left = minOf { it % width }
    val top = minOf { it / width }
    return Crop(left, top, maxOf { it % width } - left + 1, maxOf { it / width } - top + 1)
}
