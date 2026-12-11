package com.example.myfi.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.domain.repository.DataRepository
import com.example.myfi.util.IdGenerator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class CategoryViewModel(private val repository: DataRepository) : ViewModel() {
    val categories: StateFlow<List<Category>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun getCategories(): List<Category> = repository.getCategories()
    suspend fun getCategories(type: CategoryType): List<Category> =
        repository.getCategories().filter { it.type == type }
    suspend fun getCategoryById(categoryId: String): Category? = repository.getCategoryById(categoryId)
    suspend fun getUsageCount(categoryId: String): Int = repository.getCategoryUsageCount(categoryId)

    suspend fun addCategory(name: String, type: CategoryType): Category {
        val category = Category(IdGenerator.newId(), name.trim(), type, false)
        require(category.name.isNotBlank())
        repository.addCategory(category)
        return category
    }

    suspend fun addCategory(category: Category) = repository.addCategory(category)
    suspend fun updateCategory(category: Category) = repository.updateCategory(category)
    suspend fun deleteCategory(categoryId: String) = repository.deleteCategory(categoryId)
}
