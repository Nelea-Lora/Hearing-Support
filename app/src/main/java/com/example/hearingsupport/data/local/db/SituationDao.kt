package com.example.hearingsupport.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SituationDao {
    @Query("SELECT * FROM situations WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeByUser(userId: Long): Flow<List<SituationEntity>>

    @Insert
    suspend fun insert(item: SituationEntity): Long

    @Query("UPDATE situations SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE situations SET volume = :volume, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setVolume(id: Long, volume: Float, updatedAt: Long)

    @Query("DELETE FROM situations WHERE id = :id")
    suspend fun delete(id: Long)
}