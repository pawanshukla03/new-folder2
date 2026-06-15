package com.receiptscanner

import android.app.Application
import com.receiptscanner.data.local.AppDatabase
import com.receiptscanner.data.ocr.OcrService
import com.receiptscanner.data.pdf.PdfPageExtractor
import com.receiptscanner.data.repository.DefaultReceiptRepository
import com.receiptscanner.domain.repository.ReceiptRepository

/**
 * Application scope wiring for Room + OCR + repository (manual composition root).
 */
class ReceiptScannerApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.build(this) }

    val ocrService: OcrService by lazy { OcrService(this) }

    val repository: ReceiptRepository by lazy {
        DefaultReceiptRepository(
            appContext = this,
            ocrService = ocrService,
            pdfPageExtractor = PdfPageExtractor(this),
            historyDao = database.receiptHistoryDao(),
        )
    }

    override fun onTerminate() {
        runCatching { ocrService.close() }
        super.onTerminate()
    }
}
