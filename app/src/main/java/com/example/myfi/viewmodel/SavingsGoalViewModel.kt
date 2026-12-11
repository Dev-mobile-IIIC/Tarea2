package com.example.myfi.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myfi.domain.model.GoalPriority
import com.example.myfi.domain.model.SavingsGoal
import com.example.myfi.domain.repository.DataRepository
import com.example.myfi.util.IdGenerator
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SavingsGoalViewModel(private val repository: DataRepository) : ViewModel() {
    val savingsGoals: StateFlow<List<SavingsGoal>> = repository.observeSavingsGoals()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun getSavingsGoals(): List<SavingsGoal> = repository.getSavingsGoals()
    suspend fun getSavingsGoalById(goalId: String): SavingsGoal? = repository.getSavingsGoalById(goalId)

    fun getPriorityGoal(goals: List<SavingsGoal> = savingsGoals.value): SavingsGoal? = goals
        .filter { it.progress < 1f }
        .sortedWith(compareByDescending<SavingsGoal> { it.priority.ordinal }.thenBy { it.targetDate })
        .firstOrNull()

    fun getTotalSaved(goals: List<SavingsGoal> = savingsGoals.value): Double =
        goals.sumOf { it.currentAmount }

    fun getTotalTarget(goals: List<SavingsGoal> = savingsGoals.value): Double =
        goals.sumOf { it.targetAmount }

    suspend fun addSavingsGoal(goal: SavingsGoal) = repository.addSavingsGoal(goal)

    suspend fun createSavingsGoal(
        name: String,
        targetAmount: Double,
        targetDate: LocalDate?,
        priority: GoalPriority,
        considerEssentialExpenses: Boolean
    ): SavingsGoal {
        val goal = SavingsGoal(
            IdGenerator.newId(),
            name.trim(),
            targetAmount,
            targetDate = targetDate,
            priority = priority,
            considerEssentialExpenses = considerEssentialExpenses
        )
        require(goal.name.isNotBlank() && goal.targetAmount > 0.0)
        repository.addSavingsGoal(goal)
        return goal
    }

    suspend fun updateSavingsGoal(goal: SavingsGoal) = repository.updateSavingsGoal(goal)
    suspend fun deleteSavingsGoal(goalId: String) = repository.deleteSavingsGoal(goalId)
}
