package com.hoopsie.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/** Robolectric has no PDF writer. This one draws each page on a bitmap and writes down how many there were. */
@Suppress("unused", "UNUSED_PARAMETER")
@Implements(PdfDocument::class)
class PdfDocumentShadow {
    private var finished = 0

    @Implementation
    fun startPage(info: PdfDocument.PageInfo): PdfDocument.Page {
        val canvas = Canvas(Bitmap.createBitmap(info.pageWidth, info.pageHeight, Bitmap.Config.ARGB_8888))
        val constructor = PdfDocument.Page::class.java.getDeclaredConstructor(Canvas::class.java, PdfDocument.PageInfo::class.java)
        return constructor.apply { isAccessible = true }.newInstance(canvas, info)
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        finished++
    }

    @Implementation
    fun writeTo(out: OutputStream) = out.write("PDF with $finished pages".toByteArray())

    @Implementation
    fun close() = Unit
}
