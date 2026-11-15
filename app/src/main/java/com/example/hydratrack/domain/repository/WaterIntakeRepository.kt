
package com.example.hydratrack.domain.repository

import com.example.hydratrack.domain.model.WaterIntakeEntity
import kotlinx.coroutines.flow.Flow

interface WaterIntakeRepository {

    suspend fun insertWaterIntake(intake: WaterIntakeEntity)

    fun getAllWaterIntakes(): Flow<List<WaterIntakeEntity>>

    suspend fun deleteWaterIntake(id: Int)

    suspend fun deleteAllWaterIntakes()
}
