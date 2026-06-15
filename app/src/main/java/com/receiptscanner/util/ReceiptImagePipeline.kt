package com.receiptscanner.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copies / decodes source imagery into normalized JPEGs suitable for OCR (size cap + mild enhancement).
 */
object ReceiptImagePipeline {

    suspend fun prepareFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val tmp = File(context.cacheDir, "tmp_import/${UUID.randomUUID()}.bin")
        tmp.parentFile?.mkdirs()
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open input stream"))
            prepareFromFile(context, tmp.absolutePath)
        } finally {
            tmp.delete()
        }
    }

    suspend fun prepareFromFile(context: Context, path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = ImagePreprocessor.decodeSampled(path, 1600)
                ?: error("Unable to decode file")
            var working = decoded
            val trimmed = ImagePreprocessor.trimBrightMargins(working)
            if (trimmed !== working) {
                working.recycle()
                working = trimmed
            }
            val enhanced = ImagePreprocessor.enhanceContrast(working)
            if (enhanced !== working) {
                working.recycle()
            }
            writeToOcrCache(context, enhanced)
        }
    }

    private fun writeToOcrCache(context: Context, bitmap: android.graphics.Bitmap): String {
        val dir = File(context.cacheDir, "ocr_pages").apply { mkdirs() }
        val out = File(dir, "${UUID.randomUUID()}.jpg")
        ImagePreprocessor.writeJpegToFile(bitmap, out)
        bitmap.recycle()
        return out.absolutePath
    }
}
