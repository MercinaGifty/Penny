package com.expensetracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY createdAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE lastFour = :lastFour AND lastFour != ''")
    suspend fun findByLastFour(lastFour: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE cardType = 'UPI'")
    suspend fun findUpiAccounts(): List<CardEntity>

    @Insert
    suspend fun insert(card: CardEntity): Long

    @Update
    suspend fun update(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteById(id: Long)
}
