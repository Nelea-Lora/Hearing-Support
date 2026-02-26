package com.example.hearingsupport.domain.repository

import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    val currentUserId: Flow<Long?>
    suspend fun setCurrentUserId(id: Long?)
}