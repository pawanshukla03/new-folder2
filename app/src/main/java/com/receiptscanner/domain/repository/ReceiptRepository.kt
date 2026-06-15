package com.receiptscanner.domain.repository

import android.net.Uri
import com.receiptscanner.domain.model.ExtractedReceipt
import com.receiptscanner.domain.model.ReceiptHistoryRecord
import com.receiptscanner.domain.model.ScanSource
import kotlinx.coroutines.flow.Flow

/**
 * Facade for OCR ingestion, parsing, and local persistence (Room).
 */
interface ReceiptRepository {
    val history: Flow<List<ReceiptHistoryRecord>>

    suspend fun processPdf(
        uri: Uri,
        onProgress: suspend (message: String, fraction: Float?) -> Unit,
    ): Result<List<ExtractedReceipt>>

    suspend fun processGalleryImages(
        uris: List<Uri>,
        onProgress: suspend (message: String, fraction: Float?) -> Unit,
    ): Result<List<ExtractedReceipt>>

    suspend fun processCameraImages(
        paths: List<String>,
        onProgress: suspend (message: String, fraction: Float?) -> Unit,
    ): Result<List<ExtractedReceipt>>

    suspend fun persistConfirmed(
        scanGroupId: String,
        source: ScanSource,
        receipts: List<ExtractedReceipt>,
    )
}
