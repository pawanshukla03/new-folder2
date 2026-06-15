package com.receiptscanner.util

import android.content.Context
import androidx.core.content.FileProvider
import com.receiptscanner.domain.model.ExtractedReceipt
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {
    fun export(
        context: Context,
        receipts: List<ExtractedReceipt>,
    ): Result<android.net.Uri> =
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "receipts_$stamp.csv")
            FileWriter(file).use { w ->
                w.appendLine("transaction_id,amount,date,confidence,is_duplicate,page,snippet")
                receipts.forEach { r ->
                w.appendLine(
                    listOf(
                        csv(r.transactionId),
                        csv(r.amount),
                        csv(r.date),
                        r.confidence.toString(),
                        r.isDuplicate.toString(),
                        r.pageIndex.toString(),
                        csv(r.rawTextSnippet.take(120)),
                    ).joinToString(","),
                )
                }
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
        }

    private fun csv(value: String?): String {
        val v = value?.replace("\"", "\"\"") ?: ""
        return "\"$v\""
    }
}
