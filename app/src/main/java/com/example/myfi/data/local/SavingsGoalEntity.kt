package com.example.myfi.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.myfi.domain.model.GoalPriority
import com.example.myfi.domain.model.SavingsGoal
import java.time.LocalDate

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val targetDate: LocalDate?,
    val priority: String,
    val considerEssentialExpenses: Boolean
)

fun SavingsGoalEntity.toDomain(): SavingsGoal = SavingsGoal(
    id = id,
    name = name,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    targetDate = targetDate,
    priority = GoalPriority.valueOf(priority),
    considerEssentialExpenses = considerEssentialExpenses
)

fun SavingsGoal.toEntity(): SavingsGoalEntity = SavingsGoalEntity(
    id = id,
    name = name,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    targetDate = targetDate,
    priority = priority.name,
    considerEssentialExpenses = considerEssentialExpenses
)
