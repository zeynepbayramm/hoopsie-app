package com.hoopsie.app.ui.chart

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.hoopsie.app.R
import com.hoopsie.app.di.IoDispatcher
import com.hoopsie.app.domain.model.FabricChart
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.ui.components.projectBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Makes the chart of a project or a whole pattern, and writes it where the player wants it. */
class ChartFiles @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val io: CoroutineDispatcher,
) {
    /** Null when there is nothing on the cloth. */
    suspend fun sheets(project: Project, pattern: Pattern): ChartSheets? = withContext(io) {
        FabricChart.of(project.stitches, pattern.width)?.let { chart ->
            ChartSheets(context, title(pattern), chart, projectBitmap(project, pattern, PICTURE).asAndroidBitmap())
        }
    }

    suspend fun sheets(pattern: Pattern): ChartSheets? {
        val stitches = pattern.stitchCells.mapNotNull { cell -> pattern.cells[cell]?.let { Stitch(cell, it) } }
        return sheets(Project(task = StitchTask(pattern.id, StitchMode.Classic), stitches = stitches, cloth = pattern.cloth, updatedAt = 0), pattern)
    }

    suspend fun save(sheets: ChartSheets, to: Uri): Boolean = withContext(io) {
        try {
            val out = context.contentResolver.openOutputStream(to, "wt") ?: return@withContext false
            out.use(sheets::writePdf)
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /** A copy in the cache that another app may read. Only the newest one is kept. */
    suspend fun shareable(sheets: ChartSheets, name: String): Uri? = withContext(io) {
        try {
            val folder = File(context.cacheDir, "charts").apply {
                deleteRecursively()
                mkdirs()
            }
            val file = File(folder, name).apply { outputStream().use(sheets::writePdf) }
            FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        } catch (_: IOException) {
            null
        }
    }

    fun title(pattern: Pattern): String =
        if (pattern.isBlank) context.getString(R.string.own_design) else pattern.name(context.resources.configuration.locales[0].language)

    companion object {
        private const val PICTURE = 880

        /** "Çilek" becomes "cilek-chart.pdf", which every phone and computer accepts. */
        fun fileName(title: String): String {
            val plain = Normalizer.normalize(title.replace('ı', 'i'), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
            return plain.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-").trim('-') + "-chart.pdf"
        }
    }
}
