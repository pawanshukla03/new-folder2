package com.receiptscanner.util

import com.receiptscanner.domain.model.ExtractedReceipt
import java.util.Locale

/**
 * Flags likely duplicate receipts using normalized key fields (on-device heuristic).
 */
object DuplicateDetector {
    fun markDuplicates(receipts: List<ExtractedReceipt>): List<ExtractedReceipt> {
        val seen = mutableSetOf<String>()
        return receipts.map { r ->
            val key = buildKey(r)
            val dup = key.isNotBlank() && !seen.add(key)
            if (key.isBlank()) r else r.copy(isDuplicate = dup)
        }
    }

    private fun buildKey(r: ExtractedReceipt): String {
        val amt = normalizeAmount(r.amount)
        val date = normalizeDate(r.date)
        val txn = r.transactionId?.trim()?.uppercase(Locale.US).orEmpty()
        return listOf(txn, amt, date).joinToString("|")
    }

    private fun normalizeAmount(amount: String?): String =
        amount?.replace(Regex("[^0-9.]"), "")?.trim().orEmpty()

    private fun normalizeDate(date: String?): String =
        date?.replace(Regex("\\s+"), " ")?.trim()?.uppercase(Locale.US).orEmpty()
}
