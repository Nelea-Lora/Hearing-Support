package com.example.hearingsupport.data.local.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywordDao {
    @Query("select * from keywords where userId = :userId order by createdAt desc")
    fun observeByUser(userId: Long): Flow<List<KeywordEntity>>

    @Query("select * from keywords where userId = :userId and enabled = 1 order by phrase asc")
    suspend fun getEnabledByUser(userId: Long): List<KeywordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: KeywordEntity): Long

    @Update
    suspend fun update(item: KeywordEntity)

    @Delete
    suspend fun delete(item: KeywordEntity)

    @Query("delete from keywords where id = :id")
    suspend fun deleteById(id: Long)
}