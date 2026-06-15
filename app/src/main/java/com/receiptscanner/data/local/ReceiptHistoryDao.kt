package com.receiptscanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReceiptHistoryDao {
    @Query("SELECT * FROM receipt_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReceiptHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ReceiptHistoryEntity>)

    @Query("DELETE FROM receipt_history WHERE scanGroupId = :scanGroupId")
    suspend fun deleteGroup(scanGroupId: String)

    @Query("DELETE FROM receipt_history")
    suspend fun clearAll()
}
