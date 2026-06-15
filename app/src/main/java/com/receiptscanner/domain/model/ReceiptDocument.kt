package com.receiptscanner.domain.model

/**
 * Root aggregate for a single scan session (PDF, gallery batch, or camera session).
 */
data class ReceiptDocument(
    val id: String,
    val source: ScanSource,
    val pages: List<ReceiptPage>,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

enum class ScanSource {
    PDF,
    GALLERY,
    CAMERA,
}
