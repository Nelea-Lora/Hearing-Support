package com.example.hearingsupport.domain.repository

import kotlinx.coroutines.flow.Flow

interface SituationRepository {
    fun observe(userId: Long): Flow<List<SituationModel>>
    suspend fun add(userId: Long, title: String): Long
    suspend fun setEnabled(id: Long, enabled: Boolean)
    suspend fun setVolume(id: Long, volume: Float)
    suspend fun delete(id: Long)
}