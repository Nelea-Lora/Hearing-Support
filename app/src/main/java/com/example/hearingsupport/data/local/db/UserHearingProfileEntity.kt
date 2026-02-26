package com.example.hearingsupport.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_hearing_profile",
    indices = [Index("userId")]
)

data class UserHearingProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val frequencyHz: Int,
    val boostDb: Int,
    val createdAt: Long
)