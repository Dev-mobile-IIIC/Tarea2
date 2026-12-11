package com.example.myfi

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myfi.databinding.ActivitySavingsGoalsBinding
import com.example.myfi.ui.AppNavigation
import com.example.myfi.ui.SavingsGoalAdapter
import com.example.myfi.viewmodel.RepositoryViewModelFactory
import com.example.myfi.viewmodel.SavingsGoalViewModel
import java.text.NumberFormat
import kotlinx.coroutines.launch

class SavingsGoalsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySavingsGoalsBinding
    private val repository by lazy { (application as MyFiApplication).repository }
    private val viewModel by lazy {
        ViewModelProvider(this, RepositoryViewModelFactory(repository))[SavingsGoalViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySavingsGoalsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AppNavigation.bindBottomNavigation(this, binding.bottomNavigation)
        binding.rvSavingsGoals.layoutManager = LinearLayoutManager(this)
        binding.rvSavingsGoals.adapter = SavingsGoalAdapter(emptyList(), { openForm(it.id) }, { confirmDelete(it.id) })
        binding.fabAddGoal.setOnClickListener { openForm(null) }
        binding.tvEmptyGoals.setText(R.string.no_goals)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.savingsGoals.collect(::render)
            }
        }
    }

    private fun render(goals: List<com.example.myfi.domain.model.SavingsGoal>) {
        binding.tvTotalSavings.text = NumberFormat.getCurrencyInstance().format(viewModel.getTotalSaved(goals))
        binding.tvSavingsTarget.text = NumberFormat.getCurrencyInstance().format(viewModel.getTotalTarget(goals))
        (binding.rvSavingsGoals.adapter as SavingsGoalAdapter).submitList(goals)
        binding.tvEmptyGoals.visibility = if (goals.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        binding.rvSavingsGoals.visibility = if (goals.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun openForm(id: String?) = startActivity(Intent(this, SavingsGoalFormActivity::class.java).apply {
        id?.let { putExtra(SavingsGoalFormActivity.EXTRA_GOAL_ID, it) }
    })

    private fun confirmDelete(id: String) {
        AlertDialog.Builder(this).setMessage(R.string.delete_confirmation)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    try {
                        viewModel.deleteSavingsGoal(id)
                    } catch (_: Exception) {
                        Toast.makeText(this@SavingsGoalsActivity, R.string.storage_operation_failed, Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
