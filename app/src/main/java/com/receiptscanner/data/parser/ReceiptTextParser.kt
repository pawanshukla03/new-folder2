package com.receiptscanner.data.parser

import com.receiptscanner.domain.model.ExtractedReceipt
import java.util.Locale
import java.util.UUID
import kotlin.math.min

/**
 * Heuristic parser: splits OCR text into segments and applies regex / keyword rules.
 * Tuned for common medical / retail receipt phrasing; not a substitute for structured data.
 */
object ReceiptTextParser {

    private val segmentSplitRegex = Regex("""\n{3,}|(?:\n\s*[-=*_]{3,}\s*\n)""")

    private val txnLineRegexes = listOf(
        Regex("""(?i)(?:txn\.?\s*id|transaction\s*(?:id|#|no\.?)|trans\.?\s*id|ref(?:erence)?\.?\s*(?:no\.?|#)|authorization\s*code|auth\.?\s*code|receipt\s*#|invoice\s*#|order\s*#|confirmation\s*(?:#|code))\s*[:#\-]?\s*([A-Z0-9][A-Z0-9\-]{3,})"""),
        Regex("""(?i)(?:id|ref)\s*[:#]\s*([A-Z0-9]{6,})"""),
    )

    private val looseTxnRegex = Regex("""\b([A-Z]{2,}\d{6,}|\d{10,})\b""")

    private val amountRegexes = listOf(
        Regex("""(?i)(?:total|amount\s*due|grand\s*total|balance(?:\s*due)?|paid|payment|subtotal|charges)\s*[:]\s*(?:USD|CAD|EUR|INR)?\s*\$?\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d+(?:\.\d{1,2})?)"""),
        Regex("""(?i)(?:USD|CAD|EUR|INR)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d+(?:\.\d{1,2})?)"""),
        Regex("""\$\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d+(?:\.\d{1,2})?)"""),
    )

    private val dateRegexes = listOf(
        Regex("""\b(\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4})\b"""),
        Regex("""\b(\d{4}[/.-]\d{1,2}[/.-]\d{1,2})\b"""),
        Regex("""\b(\d{1,2}\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*\.?\s+\d{2,4})\b""", RegexOption.IGNORE_CASE),
    )

    fun parsePage(
        pageIndex: Int,
        imagePath: String,
        fullText: String,
    ): List<ExtractedReceipt> {
        val normalized = fullText.replace("\r\n", "\n").trim()
        if (normalized.isBlank()) return emptyList()
        val segments = normalized.split(segmentSplitRegex)
            .map { it.trim() }
            .filter { it.length >= 12 }
        val chunks = if (segments.size <= 1) listOf(normalized) else segments
        return chunks.mapIndexed { idx, chunk ->
            parseSegment(pageIndex, idx, imagePath, chunk)
        }
    }

    private fun parseSegment(
        pageIndex: Int,
        segmentIndex: Int,
        imagePath: String,
        text: String,
    ): ExtractedReceipt {
        val txn = extractTxn(text)
        val amount = extractAmount(text)
        val date = extractDate(text)
        val confidence = score(txn, amount, date, text)
        val snippet = text.lines().take(6).joinToString("\n").let { s ->
            if (s.length > 400) s.substring(0, 400) + "…" else s
        }
        return ExtractedReceipt(
            id = UUID.randomUUID().toString(),
            pageIndex = pageIndex,
            segmentIndex = segmentIndex,
            previewImagePath = imagePath,
            transactionId = txn,
            amount = amount,
            date = date,
            rawTextSnippet = snippet,
            confidence = confidence,
        )
    }

    private fun extractTxn(text: String): String? {
        for (rx in txnLineRegexes) {
            val m = rx.find(text) ?: continue
            return m.groupValues[1].trim()
        }
        val loose = looseTxnRegex.find(text) ?: return null
        return loose.groupValues[1].trim()
    }

    private fun extractAmount(text: String): String? {
        val candidates = mutableListOf<Pair<String, Double>>()
        for (rx in amountRegexes) {
            rx.findAll(text).forEach { m ->
                val raw = m.groupValues[1].replace(",", "")
                raw.toDoubleOrNull()?.let { candidates += raw to it }
            }
        }
        if (candidates.isEmpty()) return null
        // Prefer largest monetary-looking value on the receipt (often total).
        return candidates.maxByOrNull { it.second }?.first
    }

    private fun extractDate(text: String): String? {
        for (rx in dateRegexes) {
            val m = rx.find(text) ?: continue
            return m.groupValues[1].trim()
        }
        return null
    }

    private fun score(txn: String?, amount: String?, date: String?, text: String): Float {
        var score = 0f
        if (txn != null) score += 0.35f
        if (amount != null) score += 0.35f
        if (date != null) score += 0.3f
        val lower = text.lowercase(Locale.US)
        if (lower.contains("total") || lower.contains("amount")) score += 0.05f
        if (lower.contains("receipt") || lower.contains("invoice")) score += 0.03f
        return min(1f, score)
    }
}
