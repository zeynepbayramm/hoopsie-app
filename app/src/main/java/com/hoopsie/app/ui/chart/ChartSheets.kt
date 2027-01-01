package com.hoopsie.app.ui.chart

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withScale
import com.hoopsie.app.R
import com.hoopsie.app.domain.model.FabricChart
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.domain.model.floss
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The two A4 pages of a chart: a shopping list, and the grid to stitch from. The same drawing goes to the
 * screen and to the PDF, where text and lines stay sharp at any size. [picture] is the finished piece, square.
 */
class ChartSheets(private val context: Context, private val title: String, private val chart: FabricChart, private val picture: Bitmap) {
    private val mono = font(R.font.dm_mono_regular)
    private val monoMedium = font(R.font.dm_mono_medium)
    private val script = font(R.font.pinyon_script)
    private val locale = context.resources.configuration.locales[0]
    private val pages = listOf(::shoppingList, ::grid)

    fun writePdf(out: OutputStream) {
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, draw ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, index + 1).create())
                page.canvas.withScale(A4_WIDTH / WIDTH, A4_HEIGHT / HEIGHT) { draw(this) }
                document.finishPage(page)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    fun preview(width: Int = 1_100): List<Bitmap> = pages.map { draw ->
        createBitmap(width, (width * HEIGHT / WIDTH).toInt()).also { bitmap ->
            bitmap.eraseColor(Color.WHITE)
            Canvas(bitmap).withScale(bitmap.width / WIDTH, bitmap.height / HEIGHT) { draw(this) }
        }
    }

    private fun shoppingList(canvas: Canvas) {
        canvas.title(150f, 250f)
        canvas.drawBitmap(picture, null, RectF(MARGIN, 340f, MARGIN + PICTURE, 340f + PICTURE), Paint(Paint.FILTER_BITMAP_FLAG))
        facts(canvas)

        var y = 1_360f
        val right = WIDTH - MARGIN
        canvas.drawText(text(R.string.chart_threads), MARGIN, y, paint(script, 92f, BURGUNDY))
        val head = paint(mono, 28f, CINNAMON, Paint.Align.RIGHT)
        canvas.drawText(text(R.string.chart_stitches), right - 190, y, head)
        canvas.drawText(text(R.string.chart_skeins), right, y, head)
        y += 36
        for (need in chart.threads) {
            canvas.drawLine(MARGIN, y, right, y, stroke(RULE, 2f))
            val side = ROW - 20
            val base = y + ROW / 2 + 12
            val sample = RectF(MARGIN, y + 10, MARGIN + side * 1.7f, y + 10 + side)
            canvas.drawRect(sample, fill(need.thread.argb.toInt()))
            canvas.drawRect(sample, stroke(EDGE, 2f))
            val key = RectF(sample.right + 16, sample.top, sample.right + 16 + side, sample.bottom)
            canvas.drawRect(key, stroke(EDGE, 2f))
            canvas.symbol(need.thread, key.left, key.top, side)
            canvas.drawText("DMC ${need.thread.floss.number}", MARGIN + 230, base, paint(monoMedium, 36f, PLUM))
            canvas.drawText(need.thread.floss.name, MARGIN + 450, base, paint(mono, 34f, PLUM))
            val number = paint(mono, 34f, PLUM, Paint.Align.RIGHT)
            canvas.drawText(need.stitches.toString(), right - 190, base, number)
            canvas.drawText(need.skeins.toString(), right, base, number)
            y += ROW
        }
        canvas.paragraph(text(R.string.chart_near), y + 56)
        canvas.footer(1)
    }

    private fun facts(canvas: Canvas) {
        val x = MARGIN + PICTURE + 70
        var y = 390f
        fun fact(label: Int, vararg lines: String) {
            canvas.drawText(text(label), x, y, paint(mono, 30f, CINNAMON))
            canvas.drawText(lines[0], x, y + 50, paint(monoMedium, 38f, PLUM))
            lines.getOrNull(1)?.let { canvas.drawText(it, x, y + 94, paint(mono, 32f, PLUM)) }
            y += if (lines.size > 1) 170 else 126
        }
        fact(R.string.chart_size, centimetres(chart.width, chart.height), inches(chart.width, chart.height))
        fact(R.string.chart_fabric, text(R.string.chart_aida), context.getString(R.string.chart_squares, chart.width, chart.height))
        val cut = FabricChart.SPARE_STITCHES
        fact(R.string.chart_cut, centimetres(chart.width + cut, chart.height + cut), inches(chart.width + cut, chart.height + cut))
        fact(R.string.chart_thread, text(R.string.chart_strands))
        fact(R.string.chart_needle, text(R.string.chart_needle_size))
    }

    private fun grid(canvas: Canvas) {
        canvas.title(92f, 200f)
        val textEnd = canvas.paragraph(text(R.string.chart_how), 285f)
        // Whole numbers keep the squares even.
        val cell = floor(min(min((WIDTH - 2 * MARGIN - 60) / chart.width, (HEIGHT - textEnd - 250) / chart.height), 92f))
        val left = (WIDTH - cell * chart.width) / 2 + 14
        val top = textEnd + 70
        for (square in chart.squares) {
            val x = left + square.x * cell
            val y = top + square.y * cell
            val tint = ColorUtils.blendARGB(square.thread.argb.toInt(), Color.WHITE, if (square.thread == ThreadColor.Cream) 0.1f else 0.45f)
            canvas.drawRect(x, y, x + cell, y + cell, fill(tint))
            canvas.symbol(square.thread, x, y, cell)
        }
        val right = left + chart.width * cell
        val bottom = top + chart.height * cell
        // Thin lines first, so the bold ones stay whole.
        for (bold in listOf(false, true)) {
            val line = if (bold) stroke(PLUM, 3.5f) else stroke(THIN, 1.2f)
            for (i in 0..chart.width) if (isBold(i, chart.width) == bold) canvas.drawLine(left + i * cell, top, left + i * cell, bottom, line)
            for (i in 0..chart.height) if (isBold(i, chart.height) == bold) canvas.drawLine(left, top + i * cell, right, top + i * cell, line)
        }
        for (i in 10..chart.width step 10) canvas.drawText("$i", left + i * cell, top - 12, paint(mono, 24f, CINNAMON, Paint.Align.CENTER))
        for (i in 10..chart.height step 10) canvas.drawText("$i", left - 12, top + i * cell + 8, paint(mono, 24f, CINNAMON, Paint.Align.RIGHT))

        val middleX = (left + right) / 2
        val middleY = (top + bottom) / 2
        canvas.drawPath(polygon(middleX - 16 to top - 62, middleX + 16 to top - 62, middleX to top - 36), fill(BURGUNDY))
        canvas.drawPath(polygon(left - 76 to middleY - 16, left - 76 to middleY + 16, left - 50 to middleY), fill(BURGUNDY))
        canvas.footer(2)
    }

    private fun isBold(line: Int, last: Int) = line % 10 == 0 || line == last

    /** Every thread has its own sign, so the chart also works in black and white. */
    private fun Canvas.symbol(thread: ThreadColor, left: Float, top: Float, size: Float) {
        val x = left + size / 2
        val y = top + size / 2
        val r = size * 0.27f
        val solid = fill(INK)
        val line = stroke(INK, max(1f, size * 0.09f))
        fun shape(vararg points: Pair<Float, Float>) = polygon(*points.map { (dx, dy) -> x + dx * r to y + dy * r }.toTypedArray())
        when (thread) {
            ThreadColor.Burgundy -> {
                drawLine(x - r, y - r, x + r, y + r, line)
                drawLine(x + r, y - r, x - r, y + r, line)
            }
            ThreadColor.Apricot -> {
                drawLine(x - r, y, x + r, y, line)
                drawLine(x, y - r, x, y + r, line)
            }
            ThreadColor.Rose -> drawCircle(x, y, r, solid)
            ThreadColor.Blush -> drawCircle(x, y, r, line)
            ThreadColor.Cream -> drawCircle(x, y, r * 0.4f, solid)
            ThreadColor.Plum -> drawRect(x - r, y - r, x + r, y + r, solid)
            ThreadColor.Olive -> drawRect(x - r, y - r, x + r, y + r, line)
            ThreadColor.Sage -> drawPath(shape(0f to -1f, 1f to 0.9f, -1f to 0.9f), solid)
            ThreadColor.Cinnamon -> drawPath(shape(-1f to -0.9f, 1f to -0.9f, 0f to 1f), line)
            ThreadColor.Lilac -> drawPath(shape(0f to -1.2f, 1.2f to 0f, 0f to 1.2f, -1.2f to 0f), solid)
            ThreadColor.Sky -> drawPath(shape(0f to -1.2f, 1.2f to 0f, 0f to 1.2f, -1.2f to 0f), line)
            ThreadColor.Honey -> {
                val star = Array(10) { i ->
                    val reach = if (i % 2 == 0) 1.25f else 0.5f
                    val angle = i * PI / 5 - PI / 2
                    reach * cos(angle).toFloat() to reach * sin(angle).toFloat()
                }
                drawPath(shape(*star), solid)
            }
        }
    }

    private fun Canvas.title(size: Float, y: Float) {
        val paint = paint(script, size, BURGUNDY)
        val room = (WIDTH - 2 * MARGIN) / paint.measureText(title)
        if (room < 1) paint.textSize = size * room
        drawText(title, MARGIN, y, paint)
    }

    private fun Canvas.footer(page: Int) {
        drawText(text(R.string.app_name), MARGIN, HEIGHT - 80, paint(mono, 30f, CINNAMON))
        drawText("$page / ${pages.size}", WIDTH - MARGIN, HEIGHT - 80, paint(mono, 30f, CINNAMON, Paint.Align.RIGHT))
    }

    /** Writes [text] over as many lines as it needs, and returns where the next line would be. */
    private fun Canvas.paragraph(text: String, top: Float): Float {
        val paint = paint(mono, 28f, CINNAMON)
        var y = top
        var line = ""
        for (word in text.split(' ')) {
            val longer = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(longer) > WIDTH - 2 * MARGIN) {
                drawText(line, MARGIN, y, paint)
                y += 42
                line = word
            } else {
                line = longer
            }
        }
        drawText(line, MARGIN, y, paint)
        return y + 42
    }

    private fun centimetres(width: Int, height: Int) =
        "%.1f × %.1f cm".format(locale, FabricChart.centimetres(width), FabricChart.centimetres(height))

    private fun inches(width: Int, height: Int) = "%.1f × %.1f in".format(locale, FabricChart.inches(width), FabricChart.inches(height))

    private fun text(id: Int) = context.getString(id)

    private fun font(id: Int): Typeface = checkNotNull(ResourcesCompat.getFont(context, id))

    private fun paint(font: Typeface, size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT) = fill(color).apply {
        typeface = font
        textSize = size
        textAlign = align
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun polygon(vararg points: Pair<Float, Float>) = Path().apply {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
        close()
    }

    private companion object {
        /** A4 in PDF points. */
        const val A4_WIDTH = 595
        const val A4_HEIGHT = 842

        /** The pages are laid out in these units and then scaled. */
        const val WIDTH = 1_819f
        const val HEIGHT = 2_573f
        const val MARGIN = 130f
        const val PICTURE = 880f
        const val ROW = 66f

        const val BURGUNDY = 0xFF9B1230.toInt()
        const val PLUM = 0xFF54212B.toInt()
        const val CINNAMON = 0xFF85503F.toInt()
        const val INK = 0xFF22090F.toInt()
        const val RULE = 0xFFE7C9C9.toInt()
        const val THIN = 0xFFC9AEB2.toInt()
        const val EDGE = 0x6654212B
    }
}
