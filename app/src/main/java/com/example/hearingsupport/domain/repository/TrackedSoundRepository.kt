package com.example.hearingsupport.domain.repository

import kotlinx.coroutines.flow.Flow

interface TrackedSoundRepository {
    fun observe(userId: Long): Flow<List<TrackedSoundItem>>
    suspend fun getEnabled(userId: Long): List<TrackedSoundItem>
    suspend fun save(userId: Long, item: TrackedSoundItem): Long
}
