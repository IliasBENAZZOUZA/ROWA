
package com.example.hydratrack.di

import com.example.hydratrack.data.repository.GoalRepositoryImpl
import com.example.hydratrack.data.repository.UserRepositoryImpl
import com.example.hydratrack.data.repository.WaterIntakeRepositoryImpl
import com.example.hydratrack.domain.repository.GoalRepository
import com.example.hydratrack.domain.repository.UserRepository
import com.example.hydratrack.domain.repository.WaterIntakeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindWaterIntakeRepository(
        implementation: WaterIntakeRepositoryImpl
    ): WaterIntakeRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        implementation: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindGoalRepository(
        implementation: GoalRepositoryImpl
    ): GoalRepository
}
