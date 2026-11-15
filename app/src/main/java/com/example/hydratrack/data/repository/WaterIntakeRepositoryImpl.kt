package com.example.hydratrack.data.repository

import com.example.hydratrack.data.local.WaterIntakeDao
import com.example.hydratrack.domain.model.WaterIntakeEntity
import com.example.hydratrack.domain.repository.WaterIntakeRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class WaterIntakeRepositoryImpl @Inject constructor(
    private val waterIntakeDao: WaterIntakeDao
) : WaterIntakeRepository {

    override suspend fun insertWaterIntake(intake: WaterIntakeEntity) {
        waterIntakeDao.insertWaterIntake(intake)
    }

    override fun getAllWaterIntakes(): Flow<List<WaterIntakeEntity>> {
        return waterIntakeDao.getAllWaterIntakes()
    }

    override suspend fun deleteWaterIntake(id: Int) {
        waterIntakeDao.deleteWaterIntake(id)
    }

    override suspend fun deleteAllWaterIntakes() {
        waterIntakeDao.deleteAllWaterIntakes()
    }
}
