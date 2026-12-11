package com.example.myfi.domain.repository

import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.domain.model.SavingsGoal
import com.example.myfi.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PersistentDataRepository {
    fun observeCategories(): Flow<List<Category>>
    suspend fun getCategories(): List<Category>
    suspend fun getCategoryById(categoryId: String): Category?
    suspend fun addCategory(category: Category)
    suspend fun updateCategory(category: Category)
    suspend fun deleteCategory(categoryId: String)
    suspend fun getCategoryUsageCount(categoryId: String): Int

    fun observeTransactions(): Flow<List<Transaction>>
    suspend fun getTransactionById(transactionId: String): Transaction?
    suspend fun getTransactions(
        startDate: LocalDate? = null,
        endDate: LocalDate? = null,
        type: CategoryType? = null,
        categoryId: String? = null
    ): List<Transaction>
    suspend fun addTransaction(transaction: Transaction)
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transactionId: String)
    suspend fun getIncomeTotal(startDate: LocalDate? = null, endDate: LocalDate? = null): Double
    suspend fun getExpenseTotal(startDate: LocalDate? = null, endDate: LocalDate? = null): Double

    fun observeSavingsGoals(): Flow<List<SavingsGoal>>
    suspend fun getSavingsGoals(): List<SavingsGoal>
    suspend fun getSavingsGoalById(goalId: String): SavingsGoal?
    suspend fun addSavingsGoal(goal: SavingsGoal)
    suspend fun updateSavingsGoal(goal: SavingsGoal)
    suspend fun deleteSavingsGoal(goalId: String)
}
