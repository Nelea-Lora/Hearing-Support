package com.example.hearingsupport.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "hearing_thresholds",
    indices = [Index("testId")]
)
data class HearingThresholdEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val testId: Long,
    val frequencyHz: Int,
    val lowerGain: Float,
    val upperGain: Float
)