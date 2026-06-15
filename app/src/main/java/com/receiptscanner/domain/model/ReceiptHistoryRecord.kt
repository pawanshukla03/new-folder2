package com.receiptscanner.domain.model

/**
 * Persisted scan row (mirrors Room entity for UI consumption).
 */
data class ReceiptHistoryRecord(
    val id: String,
    val scanGroupId: String,
    val source: ScanSource,
    val pageIndex: Int,
    val imagePath: String,
    val transactionId: String?,
    val amount: String?,
    val date: String?,
    val confidence: Float,
    val createdAt: Long,
)
