package com.example.myfi

import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myfi.databinding.ActivityCategoriesBinding
import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.ui.AppNavigation
import com.example.myfi.ui.CategoryAdapter
import com.example.myfi.viewmodel.CategoryViewModel
import com.example.myfi.viewmodel.RepositoryViewModelFactory
import com.example.myfi.viewmodel.TransactionViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class CategoriesActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCategoriesBinding
    private val repository by lazy { (application as MyFiApplication).repository }
    private val factory by lazy { RepositoryViewModelFactory(repository) }
    private val viewModel by lazy { ViewModelProvider(this, factory)[CategoryViewModel::class.java] }
    private val transactionViewModel by lazy { ViewModelProvider(this, factory)[TransactionViewModel::class.java] }
    private var currentUsageCounts: Map<String, Int> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AppNavigation.bindBottomNavigation(this, binding.bottomNavigation)
        binding.rvCategories.layoutManager = LinearLayoutManager(this)
        binding.rvCategories.adapter = CategoryAdapter(emptyList(), emptyMap(), ::editCategory, ::deleteCategory)
        binding.fabAddCategory.setOnClickListener { chooseCategoryType() }
        binding.tvEmptyCategories.setText(R.string.no_categories)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.categories, transactionViewModel.transactions) { categories, transactions ->
                    categories to transactions.groupingBy { it.categoryId }.eachCount()
                }.collect { (categories, usageCounts) ->
                    render(categories, usageCounts)
                }
            }
        }
    }

    private fun render(categories: List<Category>, usageCounts: Map<String, Int>) {
        val custom = categories.filterNot { it.isDefault }
        currentUsageCounts = usageCounts
        (binding.rvCategories.adapter as CategoryAdapter).submitList(custom, usageCounts)
        binding.tvEmptyCategories.visibility = if (custom.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        binding.rvCategories.visibility = if (custom.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun chooseCategoryType() {
        AlertDialog.Builder(this).setTitle(R.string.select_category_type)
            .setItems(arrayOf(getString(R.string.category_type_income), getString(R.string.category_type_expense))) { _, which ->
                showCategoryDialog(null, if (which == 0) CategoryType.INCOME else CategoryType.EXPENSE)
            }.show()
    }

    private fun editCategory(category: Category) {
        if (!category.isDefault) showCategoryDialog(category, category.type)
    }

    private fun showCategoryDialog(existing: Category?, type: CategoryType) {
        val input = EditText(this).apply {
            setSingleLine(true)
            hint = getString(R.string.category_name)
            setText(existing?.name.orEmpty())
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) R.string.add_category else R.string.edit_category)
            .setView(input)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = input.text.toString().trim()
                if (name.isBlank()) {
                    input.error = getString(R.string.required_field)
                    return@setOnClickListener
                }
                input.error = null
                lifecycleScope.launch {
                    try {
                        if (existing == null) viewModel.addCategory(name, type)
                        else viewModel.updateCategory(existing.copy(name = name))
                        dialog.dismiss()
                    } catch (_: Exception) {
                        showStorageError()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun deleteCategory(category: Category) {
        if (category.isDefault || (currentUsageCounts[category.id] ?: 0) > 0) return
        AlertDialog.Builder(this).setMessage(R.string.delete_confirmation)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    try {
                        viewModel.deleteCategory(category.id)
                    } catch (_: Exception) {
                        showStorageError()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showStorageError() {
        Toast.makeText(this, R.string.storage_operation_failed, Toast.LENGTH_LONG).show()
    }
}
