package com.receiptscanner.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Bitmap lifecycle helpers: downscale for memory, optional contrast boost before OCR.
 */
object ImagePreprocessor {
    private const val MaxEdgePx = 1600
    private const val JpegQuality = 82

    fun decodeSampled(path: String, maxEdge: Int = MaxEdgePx): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxEdge) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    /**
     * Mild contrast enhancement to help OCR on faint thermal prints.
     */
    fun enhanceContrast(source: Bitmap): Bitmap {
        val bmp = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix().apply {
            set(
                floatArrayOf(
                    1.15f, 0f, 0f, 0f, -10f,
                    0f, 1.15f, 0f, 0f, -10f,
                    0f, 0f, 1.15f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        }
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
        Canvas(bmp).drawBitmap(source, 0f, 0f, paint)
        return bmp
    }

    fun writeJpegToFile(bitmap: Bitmap, outFile: File, quality: Int = JpegQuality) {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
        }
    }

    /**
     * Lightweight auto-crop: trims uniform bright borders (common on receipt photos).
     */
    fun trimBrightMargins(bitmap: Bitmap, threshold: Int = 245): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        fun isBright(x: Int, y: Int): Boolean {
            val c = pixels[y * w + x]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            return r > threshold && g > threshold && b > threshold
        }
        var top = 0
        while (top < h && (0 until w).all { isBright(it, top) }) top++
        var bottom = h - 1
        while (bottom > top && (0 until w).all { isBright(it, bottom) }) bottom--
        var left = 0
        while (left < w && (top..bottom).all { isBright(left, it) }) left++
        var right = w - 1
        while (right > left && (top..bottom).all { isBright(right, it) }) right--
        val pad = min(24, min(w, h) / 20)
        val l = max(0, left - pad)
        val t = max(0, top - pad)
        val r = min(w, right + pad + 1)
        val btm = min(h, bottom + pad + 1)
        if (r - l < w * 0.4 || btm - t < h * 0.4) return bitmap // too aggressive; keep original
        return try {
            Bitmap.createBitmap(bitmap, l, t, r - l, btm - t)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun max(a: Int, b: Int) = if (a > b) a else b
}
