package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.SituationDao
import com.example.hearingsupport.data.local.db.SituationEntity
import com.example.hearingsupport.domain.repository.SituationModel
import com.example.hearingsupport.domain.repository.SituationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LocalSituationRepository @Inject constructor(
    private val dao: SituationDao
) : SituationRepository {

    override fun observe(userId: Long): Flow<List<SituationModel>> {
        return dao.observeByUser(userId).map { list ->
            list.map {
                SituationModel(
                    id = it.id,
                    userId = it.userId,
                    title = it.title,
                    volume = it.volume,
                    enabled = it.enabled,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            }
        }
    }

    override fun observeActive(userId: Long): Flow<SituationModel?> {
        return dao.observeActive(userId).map { item ->
            item?.let {
                SituationModel(
                    id = it.id,
                    userId = it.userId,
                    title = it.title,
                    volume = it.volume,
                    enabled = it.enabled,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            }
        }
    }

    override suspend fun add(userId: Long, title: String): Long {
        val now = System.currentTimeMillis()
        return dao.insert(
            SituationEntity(
                userId = userId,
                title = title.trim(),
                volume = 1f,
                enabled = false,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun setEnabledExclusive(userId: Long, id: Long, enabled: Boolean) {
        dao.setEnabledExclusive(
            userId = userId,
            id = id,
            enabled = enabled,
            updatedAt = System.currentTimeMillis()
        )
    }

    override suspend fun setVolume(id: Long, volume: Float) {
        dao.setVolume(
            id = id,
            volume = volume.coerceIn(0f, 2f),
            updatedAt = System.currentTimeMillis()
        )
    }

    override suspend fun delete(id: Long) {
        dao.delete(id)
    }
}