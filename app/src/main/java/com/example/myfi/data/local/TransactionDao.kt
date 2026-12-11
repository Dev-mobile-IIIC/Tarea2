package com.example.myfi.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    suspend fun getById(transactionId: String): TransactionEntity?

    @Query(
        """SELECT t.* FROM transactions AS t
            INNER JOIN categories AS c ON c.id = t.categoryId
            WHERE (:startDate IS NULL OR t.date >= :startDate)
              AND (:endDate IS NULL OR t.date <= :endDate)
              AND (:type IS NULL OR c.type = :type)
              AND (:categoryId IS NULL OR t.categoryId = :categoryId)
            ORDER BY t.date DESC"""
    )
    suspend fun getFiltered(
        startDate: LocalDate?,
        endDate: LocalDate?,
        type: String?,
        categoryId: String?
    ): List<TransactionEntity>

    @Query(
        """SELECT COALESCE(SUM(t.amount), 0.0) FROM transactions AS t
            INNER JOIN categories AS c ON c.id = t.categoryId
            WHERE c.type = :type
              AND (:startDate IS NULL OR t.date >= :startDate)
              AND (:endDate IS NULL OR t.date <= :endDate)"""
    )
    suspend fun getTotal(type: String, startDate: LocalDate?, endDate: LocalDate?): Double

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteById(transactionId: String)
}
