package com.example.hearingsupport.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackedSoundDao {
    @Query("select * from tracked_sounds where userId = :userId order by soundLabel asc")
    fun observeByUser(userId: Long): Flow<List<TrackedSoundEntity>>

    @Query("select * from tracked_sounds where userId = :userId and isEnabled = 1 order by soundLabel asc")
    suspend fun getEnabledByUser(userId: Long): List<TrackedSoundEntity>

    @Query("select * from tracked_sounds where userId = :userId and soundLabel = :soundLabel limit 1")
    suspend fun getByUserAndLabel(userId: Long, soundLabel: String): TrackedSoundEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TrackedSoundEntity): Long
}
