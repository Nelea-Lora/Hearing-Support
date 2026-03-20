package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.KeywordDao
import com.example.hearingsupport.data.local.db.KeywordEntity
import com.example.hearingsupport.domain.repository.KeywordItem
import com.example.hearingsupport.domain.repository.KeywordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LocalKeywordRepository @Inject constructor(
    private val dao: KeywordDao
) : KeywordRepository {

    override fun observe(userId: Long): Flow<List<KeywordItem>> =
        dao.observeByUser(userId).map { list -> list.map { it.toDomain() } }

    override suspend fun getEnabled(userId: Long): List<KeywordItem> =
        dao.getEnabledByUser(userId).map { it.toDomain() }

    override suspend fun save(userId: Long, item: KeywordItem): Long {
        val now = System.currentTimeMillis()
        val e = item.toEntity(
            userId = userId,
            createdAt = if (item.createdAt == 0L) now else item.createdAt,
            updatedAt = now
        )
        return dao.upsert(e)
    }

    override suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    private fun KeywordEntity.toDomain(): KeywordItem {
        return KeywordItem(
            id = id,
            userId = userId,
            phrase = phrase,
            enabled = enabled,
            sensitivity = sensitivity,
            gainDb = gainDb,
            boostDurationMs = boostDurationMs,
            notifyMode = notifyMode,
            notifyVibrate = notifyVibrate,
            notifySoundUri = notifySoundUri,
            createdAt = createdAt,
            situationId = situationId,
            updatedAt = updatedAt
        )
    }

    private fun KeywordItem.toEntity(userId: Long, createdAt: Long, updatedAt: Long): KeywordEntity {
        return KeywordEntity(
            id = id,
            userId = userId,
            phrase = phrase,
            enabled = enabled,
            sensitivity = sensitivity,
            gainDb = gainDb,
            boostDurationMs = boostDurationMs,
            notifyMode = notifyMode,
            notifyVibrate = notifyVibrate,
            notifySoundUri = notifySoundUri,
            createdAt = createdAt,
            situationId = situationId,
            updatedAt = updatedAt
        )
    }
}