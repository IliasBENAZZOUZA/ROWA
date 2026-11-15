package com.example.hydratrack.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.hydratrack.domain.model.WaterIntakeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterIntakeDao {

    @Insert
    suspend fun insertWaterIntake(intake: WaterIntakeEntity)

    @Query("SELECT * FROM water_intakes ORDER BY timestamp DESC")
    fun getAllWaterIntakes(): Flow<List<WaterIntakeEntity>>

    @Query("DELETE FROM water_intakes WHERE id = :id")
    suspend fun deleteWaterIntake(id: Int)

    @Query("DELETE FROM water_intakes")
    suspend fun deleteAllWaterIntakes()
}

