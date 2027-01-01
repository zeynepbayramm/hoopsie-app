package com.hoopsie.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hoopsie.app.domain.model.BLANK_PATTERN_ID
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.realCatalog
import com.hoopsie.app.ui.chart.ChartFiles
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Pictures of the pages land in build/charts. */
@RunWith(AndroidJUnit4::class)
class ChartFilesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val files = ChartFiles(context, Dispatchers.Unconfined)
    private val folder = File("build/charts").apply { mkdirs() }

    @Test
    fun `a finished pattern becomes a PDF of two pages`() = make(realCatalog.patterns.first { it.nameEn == "Heart" }.id, "heart-en")

    @Test
    fun `the biggest pattern fits the page`() =
        make(realCatalog.patterns.maxBy { it.width * it.height }.id, "biggest-en")

    @Test
    fun `the pattern with the most threads fits the page`() = make(realCatalog.patterns.maxBy { it.threads.size }.id, "threads-en")

    @Test
    @Config(qualifiers = "tr-rTR")
    fun `a chart in Turkish`() = make(realCatalog.patterns.maxBy { it.nameTr.length }.id, "longest-tr")

    @Test
    fun `an empty cloth has no chart`() = runTest {
        val task = StitchTask(BLANK_PATTERN_ID, StitchMode.Classic)
        assertNull(files.sheets(Project(task = task, stitches = emptyList(), cloth = 0, updatedAt = 0), realCatalog.patternFor(task)))
    }

    @Test
    fun `a place that cannot be written says so`() = runTest {
        val sheets = files.sheets(project(realCatalog.patterns.first().id), realCatalog.patterns.first())!!
        assertEquals(false, files.save(sheets, Uri.fromFile(File("/no/such/folder/chart.pdf"))))
    }

    @Test
    fun `file names are plain`() {
        assertEquals("cilek-isi-chart.pdf", ChartFiles.fileName("Çilek Işı"))
        assertEquals("goose-in-a-hat-chart.pdf", ChartFiles.fileName("Goose in a hat"))
    }

    private fun project(patternId: String): Project {
        val pattern = realCatalog.pattern(patternId)
        val stitches = pattern.stitchCells.map { Stitch(it, pattern.cells[it]!!) }
        return Project(task = StitchTask(patternId, StitchMode.Classic), stitches = stitches, cloth = pattern.cloth, updatedAt = 0, finishedAt = 1)
    }

    private fun make(patternId: String, name: String) = runTest {
        val sheets = files.sheets(project(patternId), realCatalog.pattern(patternId))!!
        val pdf = File(folder, "$name.pdf").absoluteFile
        assertTrue(files.save(sheets, Uri.fromFile(pdf)))
        assertEquals("PDF with 2 pages", pdf.readText())
        sheets.preview().forEachIndexed { i, page ->
            File(folder, "$name-${i + 1}.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
