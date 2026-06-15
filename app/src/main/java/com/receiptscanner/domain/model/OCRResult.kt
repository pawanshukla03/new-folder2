package com.receiptscanner.domain.model

/**
 * Raw ML Kit output for a page before parsing into receipts.
 */
data class OCRResult(
    val pageIndex: Int,
    val imagePath: String,
    val fullText: String,
    val textBlocks: List<String>,
)
