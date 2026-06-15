package com.receiptscanner.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.receiptscanner.util.ImagePreprocessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * Renders each PDF page to a downscaled JPEG on disk for OCR.
 */
class PdfPageExtractor(private val context: Context) {

    suspend fun renderPagesToFiles(
        pdfUri: Uri,
        onProgress: suspend (current: Int, total: Int) -> Unit,
    ): Result<List<Pair<Int, String>>> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val pfd: ParcelFileDescriptor =
                resolver.openFileDescriptor(pdfUri, "r")
                    ?: error("Unable to open PDF (missing permission or corrupted file)")
            val renderer = PdfRenderer(pfd)
            try {
                val pageCount = renderer.pageCount
                if (pageCount <= 0) error("PDF has no pages")
                val out = mutableListOf<Pair<Int, String>>()
                for (i in 0 until pageCount) {
                    onProgress(i + 1, pageCount)
                    val page = renderer.openPage(i)
                    try {
                        val maxEdge = max(page.width, page.height)
                        val scale = min(2.0, 1600.0 / maxEdge)
                        val w = max(1, (page.width * scale).toInt())
                        val h = max(1, (page.height * scale).toInt())
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        try {
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val dir = File(context.cacheDir, "ocr_pages").apply { mkdirs() }
                            val file = File(dir, "pdf_${i}_${UUID.randomUUID()}.jpg")
                            ImagePreprocessor.writeJpegToFile(bitmap, file)
                            out += i to file.absolutePath
                        } finally {
                            bitmap.recycle()
                        }
                    } finally {
                        page.close()
                    }
                }
                out
            } finally {
                renderer.close()
            }
        }
    }
}
