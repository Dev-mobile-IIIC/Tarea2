package com.example.myfi.data.local

import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.domain.model.SavingsGoal
import com.example.myfi.domain.model.Transaction
import com.example.myfi.domain.repository.PersistentDataRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomDataRepository(private val database: AppDatabase) : PersistentDataRepository {
    private val categories get() = database.categoryDao()
    private val transactions get() = database.transactionDao()
    private val savingsGoals get() = database.savingsGoalDao()

    override fun observeCategories(): Flow<List<Category>> =
        categories.observeAll().map { rows -> rows.map(CategoryEntity::toDomain) }

    override suspend fun getCategories(): List<Category> =
        categories.getAll().map(CategoryEntity::toDomain)

    override suspend fun getCategoryById(categoryId: String): Category? =
        categories.getById(categoryId)?.toDomain()

    override suspend fun addCategory(category: Category) {
        require(!category.isDefault) { "Custom categories cannot be marked as default." }
        categories.insert(category.toEntity())
    }

    override suspend fun updateCategory(category: Category) {
        val existing = categories.getById(category.id) ?: return
        if (!existing.isDefault && !category.isDefault) categories.update(category.toEntity())
    }

    override suspend fun deleteCategory(categoryId: String) {
        val category = categories.getById(categoryId) ?: return
        if (!category.isDefault && transactions.countByCategory(categoryId) == 0) {
            categories.deleteById(categoryId)
        }
    }

    override suspend fun getCategoryUsageCount(categoryId: String): Int =
        transactions.countByCategory(categoryId)

    override fun observeTransactions(): Flow<List<Transaction>> =
        transactions.observeAll().map { rows -> rows.map(TransactionEntity::toDomain) }

    override suspend fun getTransactionById(transactionId: String): Transaction? =
        transactions.getById(transactionId)?.toDomain()

    override suspend fun getTransactions(
        startDate: LocalDate?,
        endDate: LocalDate?,
        type: CategoryType?,
        categoryId: String?
    ): List<Transaction> = transactions.getFiltered(
        startDate = startDate,
        endDate = endDate,
        type = type?.name,
        categoryId = categoryId
    ).map(TransactionEntity::toDomain)

    override suspend fun addTransaction(transaction: Transaction) {
        require(transaction.amount > 0.0)
        require(categories.countById(transaction.categoryId) > 0)
        transactions.insert(transaction.toEntity())
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        require(transaction.amount > 0.0)
        require(categories.countById(transaction.categoryId) > 0)
        transactions.update(transaction.toEntity())
    }

    override suspend fun deleteTransaction(transactionId: String) {
        transactions.deleteById(transactionId)
    }

    override suspend fun getIncomeTotal(startDate: LocalDate?, endDate: LocalDate?): Double =
        transactions.getTotal(CategoryType.INCOME.name, startDate, endDate)

    override suspend fun getExpenseTotal(startDate: LocalDate?, endDate: LocalDate?): Double =
        transactions.getTotal(CategoryType.EXPENSE.name, startDate, endDate)

    override fun observeSavingsGoals(): Flow<List<SavingsGoal>> =
        savingsGoals.observeAll().map { rows -> rows.map(SavingsGoalEntity::toDomain) }

    override suspend fun getSavingsGoals(): List<SavingsGoal> =
        savingsGoals.getAll().map(SavingsGoalEntity::toDomain)

    override suspend fun getSavingsGoalById(goalId: String): SavingsGoal? =
        savingsGoals.getById(goalId)?.toDomain()

    override suspend fun addSavingsGoal(goal: SavingsGoal) {
        require(goal.targetAmount > 0.0)
        savingsGoals.insert(goal.toEntity())
    }

    override suspend fun updateSavingsGoal(goal: SavingsGoal) {
        require(goal.targetAmount > 0.0)
        savingsGoals.update(goal.toEntity())
    }

    override suspend fun deleteSavingsGoal(goalId: String) {
        savingsGoals.deleteById(goalId)
    }
}
