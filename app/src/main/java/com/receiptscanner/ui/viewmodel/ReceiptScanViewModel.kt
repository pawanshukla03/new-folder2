package com.receiptscanner.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.receiptscanner.domain.model.ExtractedReceipt
import com.receiptscanner.domain.model.ScanSource
import com.receiptscanner.domain.model.ScanUiState
import com.receiptscanner.domain.repository.ReceiptRepository
import com.receiptscanner.util.CsvExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * MVVM: orchestrates repository OCR pipeline and editable results before persistence.
 */
class ReceiptScanViewModel(
    application: Application,
    private val repository: ReceiptRepository,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private var activeScanGroupId: String? = null
    private var activeSource: ScanSource? = null

    fun processPdf(uri: Uri) {
        viewModelScope.launch {
            activeScanGroupId = UUID.randomUUID().toString()
            activeSource = ScanSource.PDF
            _uiState.value = ScanUiState.Processing("Opening PDF…", null)
            repository.processPdf(uri) { msg, frac ->
                _uiState.value = ScanUiState.Processing(msg, frac)
            }.fold(
                onSuccess = { receipts -> emitResultsOrEmpty(receipts) },
                onFailure = { e ->
                    _uiState.value = ScanUiState.Error(
                        e.message ?: "Could not process PDF (file may be corrupted).",
                        true,
                    )
                },
            )
        }
    }

    fun processGallery(uris: List<Uri>) {
        if (uris.isEmpty()) {
            _uiState.value = ScanUiState.Error("No images selected.", true)
            return
        }
        viewModelScope.launch {
            activeScanGroupId = UUID.randomUUID().toString()
            activeSource = ScanSource.GALLERY
            _uiState.value = ScanUiState.Processing("Preparing images…", null)
            repository.processGalleryImages(uris) { msg, frac ->
                _uiState.value = ScanUiState.Processing(msg, frac)
            }.fold(
                onSuccess = { receipts -> emitResultsOrEmpty(receipts) },
                onFailure = { e ->
                    _uiState.value = ScanUiState.Error(
                        e.message ?: "OCR failed. Try a clearer photo.",
                        true,
                    )
                },
            )
        }
    }

    fun processCamera(paths: List<String>) {
        if (paths.isEmpty()) {
            _uiState.value = ScanUiState.Error("No captures to process.", true)
            return
        }
        viewModelScope.launch {
            activeScanGroupId = UUID.randomUUID().toString()
            activeSource = ScanSource.CAMERA
            _uiState.value = ScanUiState.Processing("Preparing captures…", null)
            repository.processCameraImages(paths) { msg, frac ->
                _uiState.value = ScanUiState.Processing(msg, frac)
            }.fold(
                onSuccess = { receipts -> emitResultsOrEmpty(receipts) },
                onFailure = { e ->
                    _uiState.value = ScanUiState.Error(
                        e.message ?: "OCR failed on one or more captures.",
                        true,
                    )
                },
            )
        }
    }

    fun updateReceipt(updated: ExtractedReceipt) {
        val current = _uiState.value
        if (current is ScanUiState.Ready) {
            _uiState.value = ScanUiState.Ready(
                current.receipts.map { if (it.id == updated.id) updated else it },
            )
        }
    }

    fun confirmSave() {
        val current = _uiState.value
        if (current !is ScanUiState.Ready) return
        val group = activeScanGroupId ?: UUID.randomUUID().toString()
        val source = activeSource ?: ScanSource.GALLERY
        viewModelScope.launch {
            repository.persistConfirmed(group, source, current.receipts)
            resetSession()
        }
    }

    fun exportCurrentResults(): Result<Uri> {
        val current = _uiState.value
        if (current !is ScanUiState.Ready) {
            return Result.failure(IllegalStateException("Nothing to export"))
        }
        return CsvExporter.export(getApplication(), current.receipts)
    }

    fun resetSession() {
        _uiState.value = ScanUiState.Idle
        activeScanGroupId = null
        activeSource = null
    }

    private fun emitResultsOrEmpty(receipts: List<ExtractedReceipt>) {
        if (receipts.isEmpty()) {
            _uiState.value = ScanUiState.Error(
                "No text could be extracted. Try a sharper image or different lighting.",
                true,
            )
        } else {
            _uiState.value = ScanUiState.Ready(receipts)
        }
    }
}
