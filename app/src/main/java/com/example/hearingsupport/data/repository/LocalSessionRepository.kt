package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.datastore.SessionStore
import com.example.hearingsupport.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class LocalSessionRepository @Inject constructor(
    private val store: SessionStore
) : SessionRepository {
    override val currentUserId: Flow<Long?> = store.currentUserId
    override suspend fun setCurrentUserId(id: Long?) = store.setCurrentUserId(id)
}