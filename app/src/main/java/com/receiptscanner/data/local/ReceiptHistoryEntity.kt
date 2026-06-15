package com.receiptscanner.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "receipt_history")
data class ReceiptHistoryEntity(
    @PrimaryKey val id: String,
    val scanGroupId: String,
    val source: String,
    val pageIndex: Int,
    val imagePath: String,
    val transactionId: String?,
    val amount: String?,
    val date: String?,
    val confidence: Float,
    val createdAt: Long,
)
