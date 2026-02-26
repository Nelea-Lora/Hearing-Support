package com.example.hearingsupport.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "hearing_tests",
    indices = [Index("userId")]
)
data class HearingTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val startedAt: Long,
    val finishedAt: Long,
    val avgGain: Float?
)