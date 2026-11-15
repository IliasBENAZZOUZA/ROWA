package com.example.hydratrack.data.repository

import com.example.hydratrack.data.local.GoalDao
import com.example.hydratrack.domain.model.GoalEntity
import com.example.hydratrack.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GoalRepositoryImpl @Inject constructor(
    private val goalDao: GoalDao
) : GoalRepository {

    override suspend fun insertGoal(goal: GoalEntity) {
        goalDao.insertGoal(goal)
    }

    override fun getGoalsByUserId(userId: Int): Flow<List<GoalEntity>> {
        return goalDao.getGoalsByUserId(userId)
    }

    override suspend fun getGoalById(id: Int): GoalEntity? {
        return goalDao.getGoalById(id)
    }

    override suspend fun updateGoal(goal: GoalEntity) {
        goalDao.updateGoal(goal)
    }

    override suspend fun deleteGoal(id: Int) {
        goalDao.deleteGoal(id)
    }
}
