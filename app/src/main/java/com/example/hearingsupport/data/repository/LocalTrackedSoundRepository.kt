package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.TrackedSoundDao
import com.example.hearingsupport.data.local.db.TrackedSoundEntity
import com.example.hearingsupport.domain.repository.TrackedSoundItem
import com.example.hearingsupport.domain.repository.TrackedSoundRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LocalTrackedSoundRepository @Inject constructor(
    private val dao: TrackedSoundDao
) : TrackedSoundRepository {

    override fun observe(userId: Long): Flow<List<TrackedSoundItem>> =
        dao.observeByUser(userId).map { list -> list.map { it.toDomain() } }

    override suspend fun getEnabled(userId: Long): List<TrackedSoundItem> =
        dao.getEnabledByUser(userId).map { it.toDomain() }

    override suspend fun save(userId: Long, item: TrackedSoundItem): Long {
        val existing = dao.getByUserAndLabel(userId, item.soundLabel)
        val entity = item.toEntity(
            id = existing?.id ?: item.id,
            userId = userId
        )
        return dao.upsert(entity)
    }

    private fun TrackedSoundEntity.toDomain(): TrackedSoundItem {
        return TrackedSoundItem(
            id = id,
            userId = userId,
            soundLabel = soundLabel,
            isEnabled = isEnabled,
            notifyMode = notifyMode,
            gainDb = gainDb
        )
    }

    private fun TrackedSoundItem.toEntity(id: Long, userId: Long): TrackedSoundEntity {
        return TrackedSoundEntity(
            id = id,
            userId = userId,
            soundLabel = soundLabel,
            isEnabled = isEnabled,
            notifyMode = notifyMode,
            gainDb = gainDb
        )
    }
}
