package com.receiptscanner.domain.model

import android.net.Uri

/**
 * One logical page or image fed into OCR (PDF page index or gallery/camera image).
 */
data class ReceiptPage(
    val pageIndex: Int,
    /** On-disk path to a downscaled JPEG used for OCR + preview (Coil file://). */
    val imagePath: String,
    val originalUri: Uri? = null,
)
