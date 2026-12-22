package com.expensetracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = :type")
    fun observeTotalByType(type: String): Flow<Double?>

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        SELECT COUNT(*) FROM transactions
        WHERE sourceApp = :sourceApp
          AND type = :type
          AND amount = :amount
          AND merchant = :merchant
          AND timestampMillis BETWEEN :windowStart AND :windowEnd
        """
    )
    suspend fun countRecentDuplicate(
        sourceApp: String,
        type: String,
        amount: Double,
        merchant: String,
        windowStart: Long,
        windowEnd: Long
    ): Int

    @Query("UPDATE transactions SET cardId = NULL WHERE cardId = :cardId")
    suspend fun clearCardReference(cardId: Long)

    @Query(
        """
        UPDATE transactions
        SET rawText = ''
        WHERE sourceApp NOT LIKE 'manual%'
          AND rawText != ''
        """
    )
    suspend fun scrubStoredNotificationRawText(): Int
}
