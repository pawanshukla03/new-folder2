package com.receiptscanner.data.ocr

import android.content.Context
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * On-device OCR using ML Kit Latin recognizer (bundled model, offline after install).
 */
class OcrService(
    private val appContext: Context,
) : AutoCloseable {
    private val recognizer =
        TextRecognition.getClient(TextRecognizerOptions.Builder().build())

    suspend fun recognizeFile(imagePath: String): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            val image = InputImage.fromFilePath(appContext, imagePath)
            recognizer.process(image).await().text
        }
    }

    override fun close() {
        recognizer.close()
    }
}
