package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.datastore.SafeListeningStore
import com.example.hearingsupport.domain.repository.SafeListeningLevel
import com.example.hearingsupport.domain.repository.SafeListeningRepository
import com.example.hearingsupport.domain.repository.SafeListeningStats
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DataStoreSafeListeningRepository @Inject constructor(
    private val store: SafeListeningStore
) : SafeListeningRepository {
    override val stats: Flow<SafeListeningStats> = store.stats

    override suspend fun recordListening(
        level: SafeListeningLevel?,
        seconds: Long,
        estimatedDbA: Float
    ) {
        store.recordListening(level, seconds, estimatedDbA)
    }
}
