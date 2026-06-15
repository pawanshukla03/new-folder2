package com.receiptscanner.domain.model

sealed class ScanUiState {
    data object Idle : ScanUiState()
    data class Processing(val message: String, val progress: Float?) : ScanUiState()
    data class Ready(val receipts: List<ExtractedReceipt>) : ScanUiState()
    data class Error(val message: String, val recoverable: Boolean = true) : ScanUiState()
}
