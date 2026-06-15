package com.receiptscanner.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.receiptscanner.ReceiptScannerApplication
import com.receiptscanner.ui.viewmodel.HistoryViewModel
import com.receiptscanner.ui.viewmodel.ReceiptScanViewModel

/**
 * Central [ViewModelProvider.Factory] for Activity-scoped ViewModels.
 */
class AppViewModelFactory(
    private val application: ReceiptScannerApplication,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ReceiptScanViewModel::class.java) ->
                ReceiptScanViewModel(application, application.repository) as T
            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(application.repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}

@Composable
inline fun <reified T : ViewModel> appViewModel(application: ReceiptScannerApplication): T =
    viewModel(factory = AppViewModelFactory(application))
