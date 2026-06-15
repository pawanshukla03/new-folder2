package com.receiptscanner.data.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReceiptTextParserTest {

    @Test
    fun `parses common medical receipt patterns`() {
        val text = """
            ACME MEDICAL CENTER
            Txn ID: TX-998877
            Date: 03/14/2026
            Total: USD 125.40
            Thank you
        """.trimIndent()

        val results = ReceiptTextParser.parsePage(0, "/tmp/preview.jpg", text)
        assertEquals(1, results.size)
        val r = results.first()
        assertEquals("TX-998877", r.transactionId)
        assertEquals("125.40", r.amount)
        assertEquals("03/14/2026", r.date)
        assertNotNull(r.confidence)
    }

    @Test
    fun `extracts ISO date and dollar amount`() {
        val text = """
            Ref No ABC123456
            Payment Date 2026-05-01
            Grand Total: $45.00
        """.trimIndent()

        val r = ReceiptTextParser.parsePage(0, "/tmp/preview.jpg", text).first()
        assertEquals("ABC123456", r.transactionId)
        assertEquals("45.00", r.amount)
        assertEquals("2026-05-01", r.date)
    }

    @Test
    fun `parses bundled sample strings`() {
        val a = ReceiptTextParser.parsePage(0, "/tmp/a.jpg", SampleReceiptStrings.medicalStyleA).first()
        assertEquals("TRX-554433", a.transactionId)
        assertEquals("89.99", a.amount)
        assertEquals("2026-04-18", a.date)

        val b = ReceiptTextParser.parsePage(0, "/tmp/b.jpg", SampleReceiptStrings.medicalStyleB).first()
        assertEquals("AUTH778899", b.transactionId)
        assertEquals("12.50", b.amount)
        assertEquals("05/02/2026", b.date)
    }
}
