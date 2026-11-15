package com.example.hydratrack.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_intakes")
data class WaterIntakeEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val amountMl: Int,

    val timestamp: Long
)