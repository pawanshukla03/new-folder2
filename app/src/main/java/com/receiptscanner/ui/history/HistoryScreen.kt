package com.receiptscanner.ui.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.receiptscanner.ReceiptScannerApplication
import com.receiptscanner.domain.model.ReceiptHistoryRecord
import com.receiptscanner.ui.AppViewModelFactory
import com.receiptscanner.ui.viewmodel.HistoryViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Offline scan history backed by Room.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ReceiptScannerApplication
    val vm: HistoryViewModel = viewModel(factory = AppViewModelFactory(app))
    val items by vm.history.collectAsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Saved scans") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            items(items, key = { it.id }) { row ->
                HistoryRow(row)
            }
        }
    }
}

@Composable
private fun HistoryRow(row: ReceiptHistoryRecord) {
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    Row(
        modifier = Modifier.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = File(row.imagePath),
            contentDescription = null,
            modifier = Modifier.size(64.dp, 90.dp),
            contentScale = ContentScale.Crop,
        )
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(sdf.format(Date(row.createdAt)), style = MaterialTheme.typography.labelSmall)
            Text("Txn: ${row.transactionId ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text("Amt: ${row.amount ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text("Date: ${row.date ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Confidence ${(row.confidence * 100f).roundToInt()}% · ${row.source}",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
