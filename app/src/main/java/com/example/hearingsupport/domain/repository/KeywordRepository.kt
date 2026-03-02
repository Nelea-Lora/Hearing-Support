package com.example.hearingsupport.domain.repository

import kotlinx.coroutines.flow.Flow

interface KeywordRepository {
    fun observe(userId: Long): Flow<List<KeywordItem>>
    suspend fun getEnabled(userId: Long): List<KeywordItem>
    suspend fun save(userId: Long, item: KeywordItem): Long
    suspend fun deleteById(id: Long)
}