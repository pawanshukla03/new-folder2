package com.receiptscanner.ui.results

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.receiptscanner.ReceiptScannerApplication
import com.receiptscanner.domain.model.ExtractedReceipt
import com.receiptscanner.domain.model.ScanUiState
import com.receiptscanner.ui.AppViewModelFactory
import com.receiptscanner.ui.navigation.Routes
import com.receiptscanner.ui.viewmodel.ReceiptScanViewModel
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * Review / edit parsed receipts, persist to Room, and export CSV (offline file share).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    navController: NavController,
    snackbarHostState: SnackbarHostState,
) {
    val context = LocalContext.current
    val app = context.applicationContext as ReceiptScannerApplication
    val scanVm: ReceiptScanViewModel = viewModel(factory = AppViewModelFactory(app))
    val scope = rememberCoroutineScope()
    val state by scanVm.uiState.collectAsState()

    when (val s = state) {
        is ScanUiState.Ready -> {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text("Extracted receipts") },
                        navigationIcon = {
                            IconButton(onClick = {
                                scanVm.resetSession()
                                navController.popBackStack(Routes.Home, inclusive = false)
                            }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val uri = scanVm.exportCurrentResults().getOrElse { e ->
                                            snackbarHostState.showSnackbar(e.message ?: "Export failed")
                                            return@launch
                                        }
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(send, "Share CSV"))
                                        }.onFailure {
                                            snackbarHostState.showSnackbar("No app available to share CSV")
                                        }
                                    }
                                },
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Export CSV")
                            }
                            IconButton(
                                onClick = {
                                    scanVm.confirmSave()
                                    scope.launch { snackbarHostState.showSnackbar("Saved to history") }
                                    navController.popBackStack(Routes.Home, inclusive = false)
                                },
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = "Confirm save")
                            }
                        },
                    )
                },
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(s.receipts, key = { it.id }) { item ->
                        ReceiptCard(
                            receipt = item,
                            onChange = { scanVm.updateReceipt(it) },
                        )
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun ReceiptCard(
    receipt: ExtractedReceipt,
    onChange: (ExtractedReceipt) -> Unit,
) {
    var txn by remember(receipt.id) { mutableStateOf(receipt.transactionId.orEmpty()) }
    var amount by remember(receipt.id) { mutableStateOf(receipt.amount.orEmpty()) }
    var date by remember(receipt.id) { mutableStateOf(receipt.date.orEmpty()) }

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = File(receipt.previewImagePath),
                contentDescription = "Receipt preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(96.dp, 140.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Confidence ${(receipt.confidence * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (receipt.isDuplicate) {
                        AssistChip(
                            onClick = { },
                            enabled = false,
                            label = { Text("Possible duplicate") },
                        )
                    }
                }
                Text(
                    text = "Page ${receipt.pageIndex + 1} · Segment ${receipt.segmentIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = txn,
                    onValueChange = {
                        txn = it
                        onChange(receipt.copy(transactionId = it.ifBlank { null }))
                    },
                    label = { Text("Transaction ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        onChange(receipt.copy(amount = it.ifBlank { null }))
                    },
                    label = { Text("Amount") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = {
                        date = it
                        onChange(receipt.copy(date = it.ifBlank { null }))
                    },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { receipt.confidence.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = receipt.rawTextSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}
