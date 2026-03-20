package com.example.hearingsupport.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SituationDao {
    @Query("SELECT * FROM situations WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeByUser(userId: Long): Flow<List<SituationEntity>>

    @Query("SELECT * FROM situations WHERE userId = :userId AND enabled = 1 LIMIT 1")
    fun observeActive(userId: Long): Flow<SituationEntity?>

    @Insert
    suspend fun insert(item: SituationEntity): Long

    @Query("UPDATE situations SET enabled = 0, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun disableAllForUser(userId: Long, updatedAt: Long)

    @Query("UPDATE situations SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE situations SET volume = :volume, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setVolume(id: Long, volume: Float, updatedAt: Long)

    @Query("DELETE FROM situations WHERE id = :id")
    suspend fun delete(id: Long)

    @Transaction
    suspend fun setEnabledExclusive(userId: Long, id: Long, enabled: Boolean, updatedAt: Long) {
        disableAllForUser(userId, updatedAt)
        if (enabled) {
            setEnabled(id, true, updatedAt)
        }
    }
}