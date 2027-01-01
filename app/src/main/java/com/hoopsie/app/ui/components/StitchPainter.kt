package com.hoopsie.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.ui.theme.Cloth
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.random.Random

/**
 * Draws cloth and stitches. A cross is several lines, and a pattern has up to 3,000 crosses, so each
 * cross and each cloth is drawn once into a small bitmap and stamped from there.
 */
object StitchPainter {
    private const val CROSS = 64
    private const val CLOTH_CELL = 32
    private const val CLOTH_CELLS = 8

    /** Threads reach a little outside their square, like on real cloth. */
    private const val OVERLAP = 0.12f

    // Charts are drawn off the main thread, at the same time as the screen.
    private val crosses = ConcurrentHashMap<ThreadColor, ImageBitmap>()
    private val cloths = ConcurrentHashMap<Cloth, ImageBitmap>()

    fun DrawScope.stitch(thread: ThreadColor, x: Float, y: Float, cell: Float) {
        val image = crosses.getOrPut(thread) { bitmap(CROSS) { cross(Color(thread.argb)) } }
        val from = IntOffset(floor(x - cell * OVERLAP).toInt(), floor(y - cell * OVERLAP).toInt())
        val size = ceil(cell * (1 + 2 * OVERLAP)).toInt()
        drawImage(image, dstOffset = from, dstSize = IntSize(size, size), filterQuality = FilterQuality.Medium)
    }

    /** Fills the whole area with cloth, lined up so that a square starts at [origin]. */
    fun DrawScope.cloth(cloth: Cloth, origin: Offset, cell: Float) {
        val image = cloths.getOrPut(cloth) { bitmap(CLOTH_CELL * CLOTH_CELLS) { weave(cloth) } }
        val tile = cell * CLOTH_CELLS
        val firstColumn = floor(-origin.x / tile).toInt()
        val firstRow = floor(-origin.y / tile).toInt()
        val lastColumn = floor((size.width - origin.x) / tile).toInt()
        val lastRow = floor((size.height - origin.y) / tile).toInt()
        for (row in firstRow..lastRow) for (column in firstColumn..lastColumn) {
            val left = floor(origin.x + column * tile).toInt()
            val top = floor(origin.y + row * tile).toInt()
            val right = floor(origin.x + (column + 1) * tile).toInt()
            val bottom = floor(origin.y + (row + 1) * tile).toInt()
            drawImage(image, dstOffset = IntOffset(left, top), dstSize = IntSize(right - left, bottom - top), filterQuality = FilterQuality.Medium)
        }
    }

    fun bitmap(width: Int, height: Int = width, draw: DrawScope.() -> Unit): ImageBitmap {
        val image = ImageBitmap(width, height)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat()), draw)
        return image
    }

    private fun DrawScope.cross(color: Color) {
        val cell = size.width / (1 + 2 * OVERLAP)
        val near = cell * (OVERLAP + 0.1f)
        val far = cell * (OVERLAP + 0.9f)
        leg(color, Offset(near, far), Offset(far, near), cell)
        leg(color, Offset(near, near), Offset(far, far), cell)
    }

    /** One diagonal thread: shadow, dark edge, colour, and small highlights that make it look twisted. */
    private fun DrawScope.leg(color: Color, from: Offset, to: Offset, cell: Float) {
        val width = cell * 0.34f
        val shade = Offset(cell * 0.03f, cell * 0.07f)
        drawLine(Color(0x47320A19), from + shade, to + shade, width, StrokeCap.Round)
        drawLine(lerp(color, Color(0xFF141414), 0.26f), from, to, width, StrokeCap.Round)
        drawLine(color, from, to, width * 0.76f, StrokeCap.Round)
        val light = lerp(color, Color.White, 0.36f)
        repeat(5) { i ->
            val middle = from + (to - from) * ((i + 0.7f) / 5.4f) + Offset(0f, -cell * 0.03f)
            val tick = Offset(cell * 0.055f, if (to.y > from.y) cell * 0.02f else -cell * 0.02f)
            drawLine(light, middle - tick, middle + tick, cell * 0.032f, StrokeCap.Round)
        }
    }

    private fun DrawScope.weave(cloth: Cloth) {
        drawRect(cloth.base)
        cloth.check?.let {
            drawRect(it.copy(alpha = 0.5f), size = Size(size.width / 2, size.height))
            drawRect(it.copy(alpha = 0.5f), size = Size(size.width, size.height / 2))
        }
        val random = Random(7)
        val thread = CLOTH_CELL / 4f
        for (row in 0 until CLOTH_CELLS * 4) for (column in 0 until CLOTH_CELLS * 4) {
            val tint = if ((row + column) % 2 == 1) {
                Color.White.copy(alpha = 0.05f + random.nextFloat() * 0.13f)
            } else {
                Color(0xFF3C1428).copy(alpha = 0.02f + random.nextFloat() * 0.07f)
            }
            drawRect(tint, Offset(column * thread, row * thread), Size(thread, thread))
        }
        val hole = lerp(cloth.base, Color(0xFF1E1E1E), 0.5f).copy(alpha = 0.55f)
        for (row in 0..CLOTH_CELLS) for (column in 0..CLOTH_CELLS) {
            drawCircle(hole, CLOTH_CELL * 0.075f, Offset(column * CLOTH_CELL.toFloat(), row * CLOTH_CELL.toFloat()))
        }
    }
}
