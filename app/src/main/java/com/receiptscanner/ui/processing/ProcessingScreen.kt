package com.receiptscanner.ui.processing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.receiptscanner.ReceiptScannerApplication
import com.receiptscanner.domain.model.ScanUiState
import com.receiptscanner.ui.AppViewModelFactory
import com.receiptscanner.ui.navigation.Routes
import com.receiptscanner.ui.viewmodel.ReceiptScanViewModel
import kotlinx.coroutines.flow.first

/**
 * Full-screen progress while PDF rendering + OCR pipeline runs on background threads.
 */
@Composable
fun ProcessingScreen(
    navController: NavController,
    onError: (String) -> Unit,
) {
    val app = LocalContext.current.applicationContext as ReceiptScannerApplication
    val scanVm: ReceiptScanViewModel = viewModel(factory = AppViewModelFactory(app))
    val state by scanVm.uiState.collectAsState()

    LaunchedEffect(Unit) {
        val terminal = scanVm.uiState.first { it is ScanUiState.Ready || it is ScanUiState.Error }
        when (terminal) {
            is ScanUiState.Ready -> {
                navController.navigate(Routes.Results) {
                    popUpTo(Routes.Processing) { inclusive = true }
                }
            }
            is ScanUiState.Error -> {
                onError(terminal.message)
                navController.popBackStack()
                scanVm.resetSession()
            }
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (val s = state) {
            is ScanUiState.Processing -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(
                        text = s.message,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    val p = s.progress
                    if (p != null) {
                        LinearProgressIndicator(
                            progress = { p },
                            modifier = Modifier
                                .padding(top = 16.dp)
                                .fillMaxWidth(0.9f),
                        )
                    }
                }
            }
            else -> {
                CircularProgressIndicator()
            }
        }
    }
}
