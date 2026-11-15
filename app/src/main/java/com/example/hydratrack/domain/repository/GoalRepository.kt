package com.example.hydratrack.domain.repository

import com.example.hydratrack.domain.model.GoalEntity
import kotlinx.coroutines.flow.Flow

interface GoalRepository {
    suspend fun insertGoal(goal: GoalEntity)

    fun getGoalsByUserId(userId: Int): Flow<List<GoalEntity>>

    suspend fun getGoalById(id: Int): GoalEntity?

    suspend fun updateGoal(goal: GoalEntity)

    suspend fun deleteGoal(id: Int)
}