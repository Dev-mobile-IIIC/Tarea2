package com.example.myfi.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.domain.model.Transaction
import com.example.myfi.domain.repository.DataRepository
import com.example.myfi.util.IdGenerator
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class TransactionViewModel(private val repository: DataRepository) : ViewModel() {
    val transactions: StateFlow<List<Transaction>> = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun getTransactionById(transactionId: String): Transaction? =
        repository.getTransactionById(transactionId)

    suspend fun getTransactions(
        start: LocalDate? = null,
        end: LocalDate? = null,
        type: CategoryType? = null,
        categoryId: String? = null
    ): List<Transaction> = repository.getTransactions(start, end, type, categoryId)

    suspend fun getIncomeTotal(start: LocalDate? = null, end: LocalDate? = null): Double =
        repository.getIncomeTotal(start, end)

    suspend fun getExpenseTotal(start: LocalDate? = null, end: LocalDate? = null): Double =
        repository.getExpenseTotal(start, end)

    suspend fun addTransaction(transaction: Transaction) = repository.addTransaction(transaction)
    suspend fun updateTransaction(transaction: Transaction) = repository.updateTransaction(transaction)
    suspend fun deleteTransaction(transactionId: String) = repository.deleteTransaction(transactionId)

    suspend fun createTransaction(
        amount: Double,
        categoryId: String,
        date: LocalDate,
        note: String?,
        receiptUri: String?,
        latitude: Double?,
        longitude: Double?,
        locationName: String?,
        locationAddress: String?
    ): Transaction {
        require(amount > 0.0 && repository.getCategoryById(categoryId) != null)
        val transaction = Transaction(
            IdGenerator.newId(),
            amount,
            categoryId,
            date,
            note?.takeIf { it.isNotBlank() },
            receiptUri,
            latitude,
            longitude,
            locationName,
            locationAddress
        )
        repository.addTransaction(transaction)
        return transaction
    }
}
