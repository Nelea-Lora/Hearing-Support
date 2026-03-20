package com.example.hearingsupport.domain.repository

import kotlinx.coroutines.flow.Flow

interface SituationRepository {
    fun observe(userId: Long): Flow<List<SituationModel>>
    fun observeActive(userId: Long): Flow<SituationModel?>
    suspend fun add(userId: Long, title: String): Long
    suspend fun setEnabledExclusive(userId: Long, id: Long, enabled: Boolean)
    suspend fun setVolume(id: Long, volume: Float)
    suspend fun delete(id: Long)
}