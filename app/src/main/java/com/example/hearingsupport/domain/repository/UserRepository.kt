package com.example.hearingsupport.domain.repository

interface UserRepository {
    suspend fun register(email: String, username: String, password: String): Long
    suspend fun login(email: String, password: String): Long
    suspend fun getUser(id: Long): User?
    suspend fun updateProfile(id: Long, username: String, email: String)
    suspend fun existsByEmail(email: String): Boolean
}