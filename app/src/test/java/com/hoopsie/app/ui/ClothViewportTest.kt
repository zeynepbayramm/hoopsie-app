package com.hoopsie.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.hoopsie.app.ui.stitch.ClothViewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ClothViewportTest {
    private val portrait = Size(800f, 1400f)
    private val landscape = Size(1100f, 700f)

    @Test
    fun `a cloth in full view is fitted again after turning the screen`() {
        val viewport = ClothViewport(20, 20).apply { resize(portrait) }
        assertNull(viewport.focus)
        viewport.resize(landscape)
        assertEquals(700f / 22, viewport.cell, 0.01f)
    }

    @Test
    fun `zoom and place survive turning the screen`() {
        val before = ClothViewport(20, 20).apply {
            resize(portrait)
            transform(Offset(300f, 500f), Offset(40f, -60f), 2f)
        }
        val focus = before.focus
        assertNotNull(focus)
        val middle = before.squareAt(Offset(400f, 700f))

        val after = ClothViewport(20, 20, focus).apply { resize(landscape) }
        assertEquals(middle, after.squareAt(Offset(550f, 350f)))
        assertEquals(before.cell, after.cell, 0.01f)
    }
}
