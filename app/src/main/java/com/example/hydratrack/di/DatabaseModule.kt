
package com.example.hydratrack.di

import android.content.Context
import androidx.room.Room
import com.example.hydratrack.data.local.GoalDao
import com.example.hydratrack.data.local.UserDao
import com.example.hydratrack.data.local.WaterDatabase
import com.example.hydratrack.data.local.WaterIntakeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideWaterDatabase(
        @ApplicationContext context: Context
    ): WaterDatabase {
        return Room.databaseBuilder(
            context,
            WaterDatabase::class.java,
            "hydratrack_database"
        )
            .addMigrations(WaterDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides
    fun provideWaterIntakeDao(
        database: WaterDatabase
    ): WaterIntakeDao {
        return database.waterIntakeDao()
    }

    @Provides
    fun provideUserDao(
        database: WaterDatabase
    ): UserDao {
        return database.userDao()
    }

    @Provides
    fun provideGoalDao(
        database: WaterDatabase
    ): GoalDao {
        return database.goalDao()
    }
}
