package com.receiptscanner.data.parser

/**
 * Sample OCR-like strings for unit tests and manual QA scenarios.
 */
object SampleReceiptStrings {
    val medicalStyleA = """
        CITY HOSPITAL OUTPATIENT
        Transaction #: TRX-554433
        Service Date: 2026-04-18
        Amount Due USD 89.99
        Thank you for your visit
    """.trimIndent()

    val medicalStyleB = """
        Pharmacy Receipt
        Auth Code: AUTH778899
        05/02/2026
        Total $12.50
    """.trimIndent()
}
