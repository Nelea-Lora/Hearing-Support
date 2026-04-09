package com.example.hearingsupport.domain.call

interface UsersDirectoryRepository {
    suspend fun upsertUser(
        userId: String,
        name: String,
        email: String
    )

    suspend fun findUserByEmail(email: String): AppUserDirectory?
    suspend fun findUserById(userId: String): AppUserDirectory?
}