package com.receiptscanner.domain.model

/**
 * Parsed receipt candidate extracted from OCR text (one page may yield multiple segments).
 */
data class ExtractedReceipt(
    val id: String,
    val pageIndex: Int,
    val segmentIndex: Int,
    val previewImagePath: String,
    val transactionId: String?,
    val amount: String?,
    val date: String?,
    val rawTextSnippet: String,
    /** 0..1 heuristic score from parser (how many fields matched + pattern strength). */
    val confidence: Float,
    val isDuplicate: Boolean = false,
)
