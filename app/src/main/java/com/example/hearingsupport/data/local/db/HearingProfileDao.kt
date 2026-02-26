package com.example.hearingsupport.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface HearingProfileDao {

    @Query("DELETE FROM user_hearing_profile WHERE userId = :userId")
    suspend fun clearForUser(userId: Long)

    @Insert
    suspend fun insertAll(items: List<UserHearingProfileEntity>)

    @Query("SELECT * FROM user_hearing_profile WHERE userId = :userId")
    suspend fun getProfile(userId: Long): List<UserHearingProfileEntity>
}