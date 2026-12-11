package com.example.myfi

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myfi.databinding.ActivityMainBinding
import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.domain.model.SavingsGoal
import com.example.myfi.domain.model.Transaction
import com.example.myfi.ui.AppNavigation
import com.example.myfi.ui.TransactionAdapter
import com.example.myfi.viewmodel.CategoryViewModel
import com.example.myfi.viewmodel.RepositoryViewModelFactory
import com.example.myfi.viewmodel.SavingsGoalViewModel
import com.example.myfi.viewmodel.TransactionViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val repository by lazy { (application as MyFiApplication).repository }
    private val factory by lazy { RepositoryViewModelFactory(repository) }
    private val transactionViewModel by lazy { ViewModelProvider(this, factory)[TransactionViewModel::class.java] }
    private val categoryViewModel by lazy { ViewModelProvider(this, factory)[CategoryViewModel::class.java] }
    private val goalViewModel by lazy { ViewModelProvider(this, factory)[SavingsGoalViewModel::class.java] }
    private val currency by lazy { NumberFormat.getCurrencyInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AppNavigation.bindBottomNavigation(this, binding.bottomNavigation)
        binding.tvGreeting.setText(R.string.greeting)
        binding.tvGreetingSubtitle.setText(R.string.greeting_subtitle)
        binding.tvSelectedPeriod.setText(R.string.selected_period_month)
        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(this)
        binding.rvRecentTransactions.adapter = TransactionAdapter(emptyList(), emptyMap(), { openTransaction(it.id) }, {})

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    transactionViewModel.transactions,
                    categoryViewModel.categories,
                    goalViewModel.savingsGoals
                ) { transactions, categories, goals ->
                    Triple(transactions, categories, goals)
                }.collect { (transactions, categories, goals) ->
                    render(transactions, categories, goals)
                }
            }
        }
    }

    private fun render(transactions: List<Transaction>, categories: List<Category>, goals: List<SavingsGoal>) {
        val now = LocalDate.now()
        val month = YearMonth.from(now)
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        val typeByCategory = categories.associate { it.id to it.type }
        val monthlyTransactions = transactions.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
        val income = monthlyTransactions.filter { typeByCategory[it.categoryId] == CategoryType.INCOME }.sumOf { it.amount }
        val expense = monthlyTransactions.filter { typeByCategory[it.categoryId] == CategoryType.EXPENSE }.sumOf { it.amount }

        binding.tvAvailableBalance.text = currency.format(income - expense)
        binding.tvIncomeTotal.text = currency.format(income)
        binding.tvExpenseTotal.text = currency.format(expense)

        val monthlyExpenses = transactions
            .filter { typeByCategory[it.categoryId] == CategoryType.EXPENSE }
            .groupBy { YearMonth.from(it.date) }
            .values
            .map { monthTransactions -> monthTransactions.sumOf { it.amount } }
        val averageMonthlyExpense = monthlyExpenses.average().takeIf { !it.isNaN() } ?: 0.0
        binding.tvMonthlyExpenseAmount.text = currency.format(expense)
        binding.tvMonthlyExpenseLimit.text =
            getString(R.string.monthly_expense_limit, currency.format(averageMonthlyExpense))
        binding.progressMonthlyExpenses.max = 100
        binding.progressMonthlyExpenses.progress =
            if (averageMonthlyExpense > 0.0) ((expense / averageMonthlyExpense) * 100).toInt().coerceIn(0, 100) else 0
        binding.tvRemainingBudget.setText(R.string.budget_unset)

        val priority = goalViewModel.getPriorityGoal(goals)
        binding.tvPriorityGoalName.text = priority?.name.orEmpty()
        binding.tvPriorityGoalAmounts.text = priority?.let {
            getString(R.string.goal_progress, currency.format(it.currentAmount), currency.format(it.targetAmount))
        }.orEmpty()
        binding.progressPriorityGoal.max = 100
        binding.progressPriorityGoal.progress = ((priority?.progress ?: 0f) * 100).toInt()

        val categoryMap = categories.associateBy(Category::id)
        val recent = transactions.take(5)
        (binding.rvRecentTransactions.adapter as TransactionAdapter).submitList(recent, categoryMap)
        binding.tvEmptyRecentTransactions.visibility =
            if (recent.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        binding.rvRecentTransactions.visibility =
            if (recent.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        binding.tvEmptyRecentTransactions.setText(R.string.no_transactions)
    }

    private fun openTransaction(id: String) {
        startActivity(Intent(this, TransactionFormActivity::class.java).putExtra(TransactionFormActivity.EXTRA_TRANSACTION_ID, id))
    }
}
