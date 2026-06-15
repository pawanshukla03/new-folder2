package com.receiptscanner.data.repository

import android.content.Context
import android.net.Uri
import com.receiptscanner.data.local.ReceiptHistoryDao
import com.receiptscanner.data.local.ReceiptHistoryEntity
import com.receiptscanner.data.ocr.OcrService
import com.receiptscanner.data.parser.ReceiptTextParser
import com.receiptscanner.data.pdf.PdfPageExtractor
import com.receiptscanner.domain.model.ExtractedReceipt
import com.receiptscanner.domain.model.ReceiptHistoryRecord
import com.receiptscanner.domain.model.ScanSource
import com.receiptscanner.domain.repository.ReceiptRepository
import com.receiptscanner.util.DuplicateDetector
import com.receiptscanner.util.ReceiptImagePipeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class DefaultReceiptRepository(
    private val appContext: Context,
    private val ocrService: OcrService,
    private val pdfPageExtractor: PdfPageExtractor,
    private val historyDao: ReceiptHistoryDao,
) : ReceiptRepository {

    override val history: Flow<List<ReceiptHistoryRecord>> =
        historyDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun processPdf(
        uri: Uri,
        onProgress: suspend (message: String, fraction: Float?) -> Unit,
    ): Result<List<ExtractedReceipt>> =
        withContext(Dispatchers.IO) {
            onProgress("Rendering PDF…", null)
            val pages = pdfPageExtractor.renderPagesToFiles(uri) { cur, tot ->
                onProgress("Rendering page $cur of $tot", cur.toFloat() / tot.toFloat())
            }.getOrElse { return@withContext Result.failure(it) }
            ocrPages(pages, onProgress)
        }

    override suspend fun processGalleryImages(
        uris: List<Uri>,
        onProgress: suspend (message: String, fraction: Float?) -> Unit,
    ): Result<List<ExtractedReceipt>> =
        withContext(Dispatchers.IO) {
            if (uris.isEmpty()) return@withContext Result.success(emptyList())
            val prepared = mutableListOf<Pair<Int, String>>()
            uris.forEachIndexed { index, uri ->
                onProgress("Preparing image ${index + 1} of ${uris.size}", (index + 1f) / uris.size)
                val path = ReceiptImagePipeline.prepareFromUri(appContext, uri).getOrElse {
                    return@withContext Result.failure(it)
                }
                prepared += index to path
            }
            ocrPages(prepared, onProgress)
        }

    override suspend fun processCameraImages(
        paths: List<String>,
        onProgress: suspend (message: String, fraction: Float?) -> Unit,
    ): Result<List<ExtractedReceipt>> =
        withContext(Dispatchers.IO) {
            if (paths.isEmpty()) return@withContext Result.success(emptyList())
            val prepared = mutableListOf<Pair<Int, String>>()
            paths.forEachIndexed { index, rawPath ->
                onProgress("Preparing capture ${index + 1} of ${paths.size}", (index + 1f) / paths.size)
                val path = ReceiptImagePipeline.prepareFromFile(appContext, rawPath).getOrElse {
                    return@withContext Result.failure(it)
                }
                if (rawPath != path) {
                    File(rawPath).delete()
                }
                prepared += index to path
            }
            ocrPages(prepared, onProgress)
        }

    override suspend fun persistConfirmed(
        scanGroupId: String,
        source: ScanSource,
        receipts: List<ExtractedReceipt>,
    ) {
        val entities = receipts.map { r ->
            ReceiptHistoryEntity(
                id = r.id,
                scanGroupId = scanGroupId,
                source = source.name,
                pageIndex = r.pageIndex,
                imagePath = r.previewImagePath,
                transactionId = r.transactionId,
                amount = r.amount,
                date = r.date,
                confidence = r.confidence,
                createdAt = System.currentTimeMillis(),
            )
        }
        historyDao.insertAll(entities)
    }

    private suspend fun ocrPages(
        pages: List<Pair<Int, String>>,
        onProgress: suspend (message: String, fraction: Float?) -> Unit,
    ): Result<List<ExtractedReceipt>> {
        val receipts = mutableListOf<ExtractedReceipt>()
        pages.forEachIndexed { step, (pageIndex, renderedPath) ->
            onProgress(
                "OCR ${step + 1} of ${pages.size}",
                (step + 1f) / pages.size,
            )
            val pipelinePath = ReceiptImagePipeline.prepareFromFile(appContext, renderedPath).getOrElse {
                return Result.failure(it)
            }
            if (pipelinePath != renderedPath) {
                File(renderedPath).delete()
            }
            val text = ocrService.recognizeFile(pipelinePath).getOrElse {
                return Result.failure(it)
            }
            if (text.isBlank()) {
                receipts += emptyReceiptPlaceholder(pageIndex, pipelinePath)
            } else {
                val parsed = ReceiptTextParser.parsePage(pageIndex, pipelinePath, text)
                if (parsed.isEmpty()) {
                    receipts += emptyReceiptPlaceholder(pageIndex, pipelinePath)
                } else {
                    receipts += parsed
                }
            }
        }
        val marked = DuplicateDetector.markDuplicates(receipts)
        return Result.success(marked)
    }

    private fun emptyReceiptPlaceholder(pageIndex: Int, path: String): ExtractedReceipt =
        ExtractedReceipt(
            id = UUID.randomUUID().toString(),
            pageIndex = pageIndex,
            segmentIndex = 0,
            previewImagePath = path,
            transactionId = null,
            amount = null,
            date = null,
            rawTextSnippet = "No readable text detected on this page.",
            confidence = 0f,
        )

    private fun ReceiptHistoryEntity.toDomain(): ReceiptHistoryRecord =
        ReceiptHistoryRecord(
            id = id,
            scanGroupId = scanGroupId,
            source = ScanSource.valueOf(source),
            pageIndex = pageIndex,
            imagePath = imagePath,
            transactionId = transactionId,
            amount = amount,
            date = date,
            confidence = confidence,
            createdAt = createdAt,
        )
}
