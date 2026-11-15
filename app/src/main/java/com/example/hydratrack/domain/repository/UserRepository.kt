package com.example.hydratrack.domain.repository

import com.example.hydratrack.domain.model.UserEntity

interface UserRepository {

    suspend fun insertUser(user: UserEntity)

    suspend fun getUserByEmail(email: String): UserEntity?

    suspend fun getUserById(id: Int): UserEntity?

    suspend fun updateUser(user: UserEntity)

    suspend fun deleteUser(id: Int)
}

